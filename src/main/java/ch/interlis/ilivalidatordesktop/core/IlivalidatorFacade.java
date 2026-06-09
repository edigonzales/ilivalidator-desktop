package ch.interlis.ilivalidatordesktop.core;

import ch.ehi.basics.settings.Settings;
import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.MultiRuleCompiler;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;
import ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator.GroovyValidationPreparer;
import ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator.PreparedGroovyValidation;
import ch.interlis.ilivalidatordesktop.validation.groovy.worker.WorkerProcessManager;
import ch.interlis.ilivalidatordesktop.validation.groovy.worker.WorkerProtocol;
import org.interlis2.validator.Validator;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Central orchestrator for ilivalidator validation runs.
 *
 * <p>Provides a unified API for running validations either in-process
 * or via a separate worker JVM process for Groovy rule isolation.
 *
 * <h3>Execution modes</h3>
 * <ul>
 *   <li><b>In-process:</b> Used when no Groovy rules are selected, or when
 *       in-process execution is explicitly configured. Runs directly on a
 *       {@link SwingWorker} background thread.</li>
 *   <li><b>Worker process:</b> Used when Groovy rules are active and the
 *       user has enabled worker-based execution. Starts a separate JVM
 *       process for validation isolation (Phase 10).</li>
 * </ul>
 *
 * <h3>Thread safety</h3>
 * Only one validation can run at a time. Calling {@link #runValidation}
 * while another run is active throws {@link IllegalStateException}.
 * Validation runs off the Swing Event Dispatch Thread; results are delivered
 * via the {@link RunListener} callback on the EDT.
 *
 * <h3>Lifecycle</h3>
 * <pre>{@code
 * IlivalidatorFacade facade = new IlivalidatorFacade();
 * facade.runValidation(request, new RunListener() {
 *     void onStarted() { ... }
 *     void onProgress(String status) { ... }
 *     void onCompleted(ValidationRunResult result) { ... }
 *     void onError(Exception exception) { ... }
 * });
 *
 * // To abort:
 * facade.cancel();
 * }</pre>
 */
public class IlivalidatorFacade {

    /**
     * Callback interface for validation run lifecycle events.
     *
     * <p>{@link #onCompleted(ValidationRunResult)} and {@link #onError(Exception)}
     * are called on the Swing Event Dispatch Thread.
     */
    public interface RunListener {
        /** Called when the validation starts. */
        void onStarted();
        /** Called with human-readable progress updates during validation. */
        void onProgress(String status);
        /** Called on the EDT when validation completes successfully. */
        void onCompleted(ValidationRunResult result);
        /** Called on the EDT when an unrecoverable error occurs. */
        void onError(Exception exception);
    }

    private SwingWorker<ValidationRunResult, String> currentWorker;
    private WorkerProcessManager currentWorkerManager;

    /**
     * Starts a validation run on a background thread.
     *
     * <p>Automatically selects in-process or worker-based execution based on
     * whether Groovy rules are enabled and the user's execution mode preference.
     *
     * @param request  the validation request with data files, options, and rule set references
     * @param listener lifecycle callbacks (called on background thread except completed/error on EDT)
     * @throws IllegalStateException if a validation is already running
     */
    public void runValidation(ValidationRunRequest request, RunListener listener) {
        if (currentWorker != null && !currentWorker.isDone()) {
            throw new IllegalStateException("Validation already running");
        }

        boolean hasGroovyRules = request.ruleSetReferences().stream()
                .anyMatch(RuleSetReference::enabled);

        if (hasGroovyRules && !AppPreferences.isGroovyInProcess()) {
            runViaWorker(request, listener);
        } else {
            runInProcess(request, listener);
        }
    }

    /**
     * Requests cancellation of the currently running validation.
     *
     * <p>For in-process: cancels the SwingWorker (interrupts the thread).
     * For worker process: destroys the worker JVM process.
     * Safe to call when no validation is running.
     */
    public void cancel() {
        if (currentWorkerManager != null) {
            currentWorkerManager.cancel();
        }
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
        }
    }

    /**
     * Returns whether a validation is currently running.
     */
    public boolean isRunning() {
        return currentWorker != null && !currentWorker.isDone();
    }

    // --- Worker-based execution ---

    private void runViaWorker(ValidationRunRequest request, RunListener listener) {
        currentWorker = new SwingWorker<>() {

            @Override
            protected ValidationRunResult doInBackground() {
                listener.onStarted();
                publish("Starte Worker-Prozess\u2026");

                try {
                    List<String> dataFiles = request.dataFiles();
                    ValidationOptions options = request.options();
                    Settings settings = SettingsMapper.toSettings(options);

                    String requestId = java.util.UUID.randomUUID().toString();

                    int heapMb = AppPreferences.getWorkerHeapMb();
                    if (heapMb <= 0) {
                        heapMb = WorkerProcessManager.computeDefaultHeapMb();
                    }

                    WorkerProcessManager.Gc gc = WorkerProcessManager.Gc.G1GC;
                    try {
                        gc = WorkerProcessManager.Gc.valueOf(AppPreferences.getWorkerGc());
                    } catch (IllegalArgumentException ignored) {}

                    WorkerProcessManager.Builder builder = WorkerProcessManager.builder()
                            .requestId(requestId)
                            .heapMb(heapMb)
                            .gc(gc)
                            .timeoutSeconds(600);

                    for (String file : dataFiles) {
                        builder.addDataFile(file);
                    }

                    for (RuleSetReference ref : request.ruleSetReferences()) {
                        if (ref.enabled() && Files.isRegularFile(ref.path())) {
                            builder.addRuleFile(ref.path().toString(), true);
                        }
                    }

                    java.util.Map<String, String> settingsMap = buildSettingsMap(options);

                    builder.addSetting("org.interlis2.validator.modelNames",
                            options.modelNames != null ? String.join(";", options.modelNames) : "");
                    builder.addSetting("org.interlis2.validator.ilidirs",
                            options.modelDirectories != null ? String.join(";", options.modelDirectories) : "");

                    // Add all settings via builder
                    for (var entry : settingsMap.entrySet()) {
                        builder.addSetting(entry.getKey(), entry.getValue());
                    }

                    currentWorkerManager = builder.build();

                    List<WorkerProtocol.RuleFileSpec> ruleSpecs = new ArrayList<>();
                    for (RuleSetReference ref : request.ruleSetReferences()) {
                        if (ref.enabled() && Files.isRegularFile(ref.path())) {
                            ruleSpecs.add(new WorkerProtocol.RuleFileSpec(ref.path().toString(), true));
                        }
                    }

                    WorkerProtocol.RequestPayload correctedPayload = new WorkerProtocol.RequestPayload(
                            dataFiles, ruleSpecs, settingsMap, 600);

                    WorkerProtocol.ValidateRequest workerRequest = new WorkerProtocol.ValidateRequest(
                            requestId, correctedPayload);

                    CompletableFuture<ValidationRunResult> future = currentWorkerManager.runAsync(
                            workerRequest,
                            (stage, message) -> publish("[" + stage + "] " + message));

                    return future.get();

                } catch (WorkerProcessManager.WorkerException e) {
                    Instant now = Instant.now();
                    return new ValidationRunResult(false, now, now, Duration.ZERO,
                            List.of(), e.getMessage(),
                            Map.of("status", "WORKER_FAILED", "error", e.getMessage()),
                            List.of());
                } catch (Exception e) {
                    if (isCancelled()) {
                        Instant now = Instant.now();
                        return new ValidationRunResult(false, now, now, Duration.ZERO,
                                List.of(), "Abgebrochen",
                                Map.of("status", "CANCELLED"),
                                List.of());
                    }
                    throw new RuntimeException(e);
                }
            }

            @Override
            protected void process(List<String> chunks) {
                if (!chunks.isEmpty()) {
                    listener.onProgress(chunks.get(chunks.size() - 1));
                }
            }

            @Override
            protected void done() {
                try {
                    ValidationRunResult result = get();
                    listener.onCompleted(result);
                } catch (Exception e) {
                    if (isCancelled()) {
                        Instant now = Instant.now();
                        listener.onCompleted(new ValidationRunResult(false, now, now, Duration.ZERO,
                                List.of(), "Abgebrochen",
                                Map.of("status", "CANCELLED"),
                                List.of()));
                    } else {
                        listener.onError(e);
                    }
                } finally {
                    currentWorkerManager = null;
                }
            }
        };

        currentWorker.execute();
    }

    // --- In-process execution ---

    private void runInProcess(ValidationRunRequest request, RunListener listener) {
        currentWorker = new SwingWorker<>() {

            private final LogCaptureListener logListener = new LogCaptureListener();

            @Override
            protected ValidationRunResult doInBackground() {
                Instant started = Instant.now();
                listener.onStarted();

                logListener.register();
                PreparedGroovyValidation preparedGroovy = null;
                List<RuleCompilationResult.Diagnostic> groovyDiags = List.of();
                try {
                    publish("Validierung gestartet\u2026");

                    List<String> dataFiles = request.dataFiles();
                    ValidationOptions options = request.options();
                    Settings settings = SettingsMapper.toSettings(options);

                    List<Path> enabledRuleFiles = request.ruleSetReferences().stream()
                        .filter(RuleSetReference::enabled)
                        .map(RuleSetReference::path)
                        .collect(Collectors.toList());

                    if (!enabledRuleFiles.isEmpty()) {
                        var prepResult = prepareGroovyValidation(enabledRuleFiles, options, dataFiles, settings);
                        groovyDiags = prepResult.diagnostics();
                        preparedGroovy = prepResult.prepared();
                    }

                    String[] filesArray = dataFiles.toArray(new String[0]);
                    boolean ok = Validator.runValidation(filesArray, settings);

                    Instant finished = Instant.now();
                    Duration duration = Duration.between(started, finished);

                    return new ValidationRunResult(
                        ok,
                        started,
                        finished,
                        duration,
                        logListener.getMessages(),
                        logListener.getRawLog(),
                        buildMetadata(dataFiles, ok, duration),
                        groovyDiags
                    );
                } finally {
                    if (preparedGroovy != null) {
                        try { preparedGroovy.close(); } catch (Exception ignored) {}
                    }
                    logListener.unregister();
                }
            }

            @Override
            protected void process(List<String> chunks) {
                if (!chunks.isEmpty()) {
                    listener.onProgress(chunks.get(chunks.size() - 1));
                }
            }

            @Override
            protected void done() {
                try {
                    ValidationRunResult result = get();
                    listener.onCompleted(result);
                } catch (Exception e) {
                    listener.onError(e);
                }
            }
        };

        currentWorker.execute();
    }

    /**
     * Internal result type bundling prepared validation with its diagnostics.
     */
    private record PrepResult(
        PreparedGroovyValidation prepared,
        List<RuleCompilationResult.Diagnostic> diagnostics
    ) {}

    /**
     * Compiles Groovy rule files, generates the INTERLIS model, and contributes
     * settings for the validation run.
     *
     * @throws FacadeException if compilation fails
     */
    private static PrepResult prepareGroovyValidation(
        List<Path> ruleFiles,
        ValidationOptions options,
        List<String> dataFiles,
        Settings settings) {

        MultiRuleCompiler compiler = new MultiRuleCompiler();
        MultiRuleCompiler.MultiCompilationResult compilation = compiler.compile(ruleFiles);

        if (compilation.hasErrors() || !compilation.hasAnyRules()) {
            throw new FacadeException("Regelkompilierung fehlgeschlagen", compilation.allDiagnostics());
        }

        List<Path> modelDirs = resolveModelDirectories(options, dataFiles);

        PreparedGroovyValidation prepared = GroovyValidationPreparer.prepare(
            compilation.mergedRuleSet(), modelDirs);

        GroovyValidationPreparer.contributeToSettings(settings, prepared);

        return new PrepResult(prepared, compilation.allDiagnostics());
    }

    /**
     * Exception thrown when rule compilation or preparation fails.
     *
     * <p>Contains the compilation diagnostics that can be displayed to the user.
     */
    public static class FacadeException extends RuntimeException {
        private final List<RuleCompilationResult.Diagnostic> diagnostics;

        public FacadeException(String message, List<RuleCompilationResult.Diagnostic> diagnostics) {
            super(message);
            this.diagnostics = diagnostics != null ? List.copyOf(diagnostics) : List.of();
        }

        /**
         * The compilation diagnostics causing this failure.
         */
        public List<RuleCompilationResult.Diagnostic> diagnostics() {
            return diagnostics;
        }
    }

    private static List<Path> resolveModelDirectories(ValidationOptions options, List<String> dataFiles) {
        List<Path> modelDirs = new ArrayList<>();
        if (options.modelDirectories != null) {
            for (String dir : options.modelDirectories) {
                Path p = Path.of(dir);
                if (Files.isDirectory(p)) {
                    modelDirs.add(p);
                }
            }
        }
        if (!dataFiles.isEmpty()) {
            Path firstFileParent = Path.of(dataFiles.get(0)).getParent();
            if (firstFileParent != null && Files.isDirectory(firstFileParent)) {
                modelDirs.add(firstFileParent);
            }
        }
        return modelDirs;
    }

    private static HashMap<String, String> buildSettingsMap(ValidationOptions options) {
        Settings settings = SettingsMapper.toSettings(options);
        HashMap<String, String> map = new HashMap<>();
        for (String key : settings.getValues()) {
            String value = settings.getValue(key);
            if (value != null && !value.isBlank()) {
                map.put(key, value);
            }
        }
        return map;
    }

    private static HashMap<String, String> buildMetadata(List<String> files, boolean ok, Duration duration) {
        HashMap<String, String> meta = new HashMap<>();
        meta.put("files", String.join("; ", files));
        meta.put("result", ok ? "OK" : "FAILED");
        meta.put("duration", String.format("%.1f s", duration.toMillis() / 1000.0));
        return meta;
    }
}
