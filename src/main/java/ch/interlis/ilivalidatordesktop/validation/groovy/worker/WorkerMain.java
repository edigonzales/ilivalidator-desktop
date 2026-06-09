package ch.interlis.ilivalidatordesktop.validation.groovy.worker;

import ch.ehi.basics.settings.Settings;
import ch.interlis.ilivalidatordesktop.core.LogCaptureListener;
import ch.interlis.ilivalidatordesktop.core.SettingsMapper;
import ch.interlis.ilivalidatordesktop.core.ValidationOptions;
import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.MultiRuleCompiler;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;
import ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator.GroovyValidationPreparer;
import ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator.PreparedGroovyValidation;
import org.interlis2.validator.Validator;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Entry point for the worker JVM process.
 *
 * <p>Reads a {@link WorkerProtocol.ValidateRequest} from stdin, performs
 * validation (including Groovy rule compilation and model generation),
 * and writes progress events and a final result as JSON to stdout.
 *
 * <h3>Communication</h3>
 * <ul>
 *   <li><b>stdin:</b> reads a single JSON line containing a ValidateRequest</li>
 *   <li><b>stdout:</b> writes progress events (optional) and a result or error message</li>
 *   <li><b>stderr:</b> reserved for JVM diagnostics (not part of the protocol)</li>
 *   <li><b>exit code:</b> 0 on success, 1 on startup error, 2 on protocol version mismatch</li>
 * </ul>
 *
 * <h3>Startup</h3>
 * Started by {@link WorkerProcessManager} with:
 * <pre>
 * java -cp <classpath> ... ch.interlis.ilivalidatordesktop.validation.groovy.worker.WorkerMain
 * </pre>
 *
 * <p>The worker runs headless ({@code -Djava.awt.headless=true}) and uses only
 * the classpath inherited from the parent desktop JVM.
 */
public final class WorkerMain {

    private WorkerMain() {}

    /**
     * Worker entry point. Reads request from stdin, runs validation, writes result to stdout.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        PrintWriter stdout = new PrintWriter(new OutputStreamWriter(System.out, StandardCharsets.UTF_8), true);
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

        try {
            String requestLine = stdin.readLine();
            if (requestLine == null || requestLine.isBlank()) {
                sendError(stdout, "unknown", "No request received", "stdin was empty", "startup");
                System.exit(1);
                return;
            }

            WorkerProtocol.ValidateRequest request = WorkerProtocol.deserializeRequest(requestLine);

            if (!WorkerProtocol.PROTOCOL_VERSION.equals(request.protocolVersion())) {
                sendError(stdout, request.requestId(),
                        "Protocol version mismatch",
                        "Worker: " + WorkerProtocol.PROTOCOL_VERSION + ", Request: " + request.protocolVersion(),
                        "startup");
                System.exit(2);
                return;
            }

            WorkerProtocol.RequestPayload payload = request.payload();
            ValidationRunResult result = executeValidation(
                    stdout, request.requestId(), payload);

            String resultJson = WorkerProtocol.serializeResult(result);
            stdout.println(resultJson);
            stdout.flush();

            System.exit(0);

        } catch (Exception e) {
            sendError(stdout, "unknown", "Worker startup failed: " + e.getMessage(),
                    stackTraceToString(e), "startup");
            System.exit(1);
        }
    }

    private static ValidationRunResult executeValidation(
            PrintWriter stdout, String requestId, WorkerProtocol.RequestPayload payload) {

        Instant started = Instant.now();
        emitProgress(stdout, requestId, "started", "Worker-Prozess gestartet");

        LogCaptureListener logListener = new LogCaptureListener();
        logListener.register();
        PreparedGroovyValidation preparedGroovy = null;
        List<RuleCompilationResult.Diagnostic> groovyDiags = List.of();

        try {
            List<String> dataFiles = payload.dataFiles();

            ValidationOptions options = buildOptions(payload.settings());
            Settings settings = SettingsMapper.toSettings(options);

            List<Path> enabledRuleFiles = payload.ruleFiles().stream()
                    .filter(WorkerProtocol.RuleFileSpec::enabled)
                    .map(r -> Path.of(r.path()))
                    .filter(Files::isRegularFile)
                    .collect(Collectors.toList());

            if (!enabledRuleFiles.isEmpty()) {
                emitProgress(stdout, requestId, "compiling_groovy",
                        "Kompiliere " + enabledRuleFiles.size() + " Regeldateien");

                MultiRuleCompiler compiler = new MultiRuleCompiler();
                MultiRuleCompiler.MultiCompilationResult compilation = compiler.compile(enabledRuleFiles);

                if (compilation.hasErrors() || !compilation.hasAnyRules()) {
                    Instant finished = Instant.now();
                    groovyDiags = compilation.allDiagnostics();
                    return new ValidationRunResult(false, started, finished,
                            Duration.between(started, finished),
                            List.of(), logListener.getRawLog(),
                            Map.of("status", "COMPILATION_FAILED"), groovyDiags);
                }

                RuleSet mergedRuleSet = compilation.mergedRuleSet();
                groovyDiags = compilation.allDiagnostics();

                List<Path> modelDirs = resolveModelDirs(options, dataFiles);

                emitProgress(stdout, requestId, "generating_model",
                        "Generiere INTERLIS-Zusatzmodell");

                preparedGroovy = GroovyValidationPreparer.prepare(mergedRuleSet, modelDirs);
                GroovyValidationPreparer.contributeToSettings(settings, preparedGroovy);
            }

            String[] filesArray = dataFiles.toArray(new String[0]);

            emitProgress(stdout, requestId, "validating",
                    "Validiere " + dataFiles.size() + " Transferdatei(en)");

            boolean ok = Validator.runValidation(filesArray, settings);

            Instant finished = Instant.now();
            Duration duration = Duration.between(started, finished);

            HashMap<String, String> meta = new HashMap<>();
            meta.put("files", String.join("; ", dataFiles));
            meta.put("result", ok ? "OK" : "FAILED");
            meta.put("duration", String.format("%.1f s", duration.toMillis() / 1000.0));
            meta.put("execution", "worker-process");

            return new ValidationRunResult(ok, started, finished, duration,
                    logListener.getMessages(), logListener.getRawLog(), meta, groovyDiags);

        } finally {
            if (preparedGroovy != null) {
                try { preparedGroovy.close(); } catch (Exception ignored) {}
            }
            logListener.unregister();
        }
    }

    private static ValidationOptions buildOptions(Map<String, String> settingsMap) {
        ValidationOptions options = new ValidationOptions();

        String modelNames = settingsMap.getOrDefault("org.interlis2.validator.modelNames", "");
        if (!modelNames.isBlank()) {
            options.modelNames = List.of(modelNames.split(";"));
        }

        String ilidirs = settingsMap.getOrDefault("org.interlis2.validator.ilidirs", "");
        if (!ilidirs.isBlank()) {
            options.modelDirectories = List.of(ilidirs.split(";"));
        }

        options.referenceData = splitList(settingsMap, "org.interlis2.validator.refData");
        options.referenceMappings = splitList(settingsMap, "org.interlis2.validator.refMappingData");
        options.validationScope = settingsMap.getOrDefault("org.interlis2.validator.validationScope", "");
        options.allObjectsAccessible = "true".equals(settingsMap.get("org.interlis2.validator.allObjectsAccessible"));
        options.configFile = settingsMap.getOrDefault("org.interlis2.validator.config", "");
        options.metaConfigFile = settingsMap.getOrDefault("org.interlis2.validator.metaConfig", "");
        options.forceTypeValidation = "true".equals(settingsMap.get("org.interlis2.validator.forceTypeValidation"));
        options.disableAreaValidation = "true".equals(settingsMap.get("org.interlis2.validator.disableAreaValidation"));
        options.disableConstraintValidation = "true".equals(settingsMap.get("org.interlis2.validator.disableConstraintValidation"));
        options.multiplicityOff = "true".equals(settingsMap.get("org.interlis2.validator.multiplicity"));
        options.singlePass = "true".equals(settingsMap.get("org.interlis2.validator.singlePass"));
        options.allowItfAreaHoles = "true".equals(settingsMap.get("org.interlis2.validator.allowItfAreaHoles"));
        options.simpleBoundary = "true".equals(settingsMap.get("org.interlis2.validator.simpleBoundary"));
        options.skipPolygonBuilding = "do".equals(settingsMap.get("ch.interlis.iox_j.validator.doItfLineTables"));
        options.mandatoryBaskets = splitList(settingsMap, "org.interlis2.validator.mandatoryBaskets");
        options.optionalBaskets = splitList(settingsMap, "org.interlis2.validator.optionalBaskets");
        options.bannedBaskets = splitList(settingsMap, "org.interlis2.validator.bannedBaskets");
        options.textLogFile = settingsMap.getOrDefault("org.interlis2.validator.logfile", "");
        options.logTime = "true".equals(settingsMap.get("org.interlis2.validator.logtime"));
        options.xtfLogFile = settingsMap.getOrDefault("org.interlis2.validator.xtflog", "");
        options.csvLogFile = settingsMap.getOrDefault("org.interlis2.validator.csvlog", "");
        options.verbose = "true".equals(settingsMap.get("org.interlis2.validator.verbose"));
        options.trace = "true".equals(settingsMap.get("org.interlis2.validator.trace"));
        options.pluginFolder = settingsMap.getOrDefault("org.interlis2.validator.pluginDir", "");
        options.proxyHost = settingsMap.getOrDefault("org.interlis2.validator.proxy", "");
        options.proxyPort = settingsMap.getOrDefault("org.interlis2.validator.proxyPort", "");

        return options;
    }

    private static List<String> splitList(Map<String, String> map, String key) {
        String value = map.getOrDefault(key, "");
        if (value.isBlank()) return List.of();
        return List.of(value.split(";"));
    }

    private static List<Path> resolveModelDirs(ValidationOptions options, List<String> dataFiles) {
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

    private static void emitProgress(PrintWriter stdout, String requestId, String stage, String message) {
        String json = WorkerProtocol.serializeProgress(
                new WorkerProtocol.ProgressEvent(requestId, stage, message));
        stdout.println(json);
        stdout.flush();
    }

    private static void sendError(PrintWriter stdout, String requestId,
                                   String message, String details, String stage) {
        String json = WorkerProtocol.serializeError(
                new WorkerProtocol.WorkerErrorMessage(requestId, message, details, stage));
        stdout.println(json);
        stdout.flush();
    }

    private static String stackTraceToString(Throwable t) {
        java.io.StringWriter sw = new java.io.StringWriter();
        t.printStackTrace(new java.io.PrintWriter(sw));
        return sw.toString();
    }
}
