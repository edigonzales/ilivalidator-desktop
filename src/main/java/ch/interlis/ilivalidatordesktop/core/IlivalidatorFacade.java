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

public class IlivalidatorFacade {

    public interface RunListener {
        void onStarted();
        void onProgress(String status);
        void onCompleted(ValidationRunResult result);
        void onError(Exception exception);
    }

    private SwingWorker<ValidationRunResult, String> currentWorker;
    private WorkerProcessManager currentWorkerManager;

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

    public void cancel() {
        if (currentWorkerManager != null) {
            currentWorkerManager.cancel();
        }
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
        }
    }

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

    private record PrepResult(
        PreparedGroovyValidation prepared,
        List<RuleCompilationResult.Diagnostic> diagnostics
    ) {}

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

    public static class FacadeException extends RuntimeException {
        private final List<RuleCompilationResult.Diagnostic> diagnostics;

        public FacadeException(String message, List<RuleCompilationResult.Diagnostic> diagnostics) {
            super(message);
            this.diagnostics = diagnostics != null ? List.copyOf(diagnostics) : List.of();
        }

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
