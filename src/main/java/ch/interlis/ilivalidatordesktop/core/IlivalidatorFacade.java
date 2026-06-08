package ch.interlis.ilivalidatordesktop.core;

import ch.ehi.basics.settings.Settings;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GroovyRuleCompiler;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator.GroovyValidationPreparer;
import ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator.PreparedGroovyValidation;
import org.interlis2.validator.Validator;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Facade that executes validation in a background thread using SwingWorker.
 */
public class IlivalidatorFacade {

    /**
     * Listener for validation run lifecycle events.
     */
    public interface RunListener {
        void onStarted();
        void onProgress(String status);
        void onCompleted(ValidationRunResult result);
        void onError(Exception exception);
    }

    private SwingWorker<ValidationRunResult, String> currentWorker;

    /**
     * Starts a validation run.
     */
    public void runValidation(ValidationRunRequest request, RunListener listener) {
        if (currentWorker != null && !currentWorker.isDone()) {
            throw new IllegalStateException("Validation already running");
        }

        currentWorker = new SwingWorker<>() {

            private final LogCaptureListener logListener = new LogCaptureListener();

            @Override
            protected ValidationRunResult doInBackground() {
                Instant started = Instant.now();
                listener.onStarted();

                logListener.register();
                PreparedGroovyValidation preparedGroovy = null;
                try {
                    publish("Validierung gestartet\u2026");

                    List<String> dataFiles = request.dataFiles();
                    ValidationOptions options = request.options();
                    Settings settings = SettingsMapper.toSettings(options);

                    if (request.ruleFile() != null) {
                        preparedGroovy = prepareGroovyValidation(request, options, settings);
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
                        buildMetadata(dataFiles, ok, duration)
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

    private static PreparedGroovyValidation prepareGroovyValidation(
        ValidationRunRequest request,
        ValidationOptions options,
        Settings settings) {

        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(request.ruleFile());

        if (!compilation.success()) {
            String errorMsg = compilation.diagnostics().stream()
                .map(d -> d.toString())
                .collect(Collectors.joining("\n"));
            compiler.close();
            throw new RuntimeException("Regelkompilierung fehlgeschlagen:\n" + errorMsg);
        }

        List<Path> modelDirs = resolveModelDirectories(options, request.dataFiles());

        PreparedGroovyValidation prepared = GroovyValidationPreparer.prepare(
            compilation.ruleSet().orElseThrow(), modelDirs);

        GroovyValidationPreparer.contributeToSettings(settings, prepared);

        return prepared;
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

    private static HashMap<String, String> buildMetadata(List<String> files, boolean ok, Duration duration) {
        HashMap<String, String> meta = new HashMap<>();
        meta.put("files", String.join("; ", files));
        meta.put("result", ok ? "OK" : "FAILED");
        meta.put("duration", String.format("%.1f s", duration.toMillis() / 1000.0));
        return meta;
    }
}
