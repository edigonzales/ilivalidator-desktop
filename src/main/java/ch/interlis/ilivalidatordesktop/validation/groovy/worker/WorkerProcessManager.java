package ch.interlis.ilivalidatordesktop.validation.groovy.worker;

import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.sun.management.OperatingSystemMXBean;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Manages a separate JVM worker process for isolated Groovy rule validation.
 *
 * <p>Implements Phase 10 of the architecture: the worker runs in its own JVM
 * with a configured heap size and GC algorithm. Communication is via
 * stdin/stdout using the {@link WorkerProtocol} JSON message format.
 *
 * <h3>Isolation benefits</h3>
 * <ul>
 *   <li>{@code System.exit()} in a Groovy rule cannot kill the desktop JVM</li>
 *   <li>OutOfMemory in a rule does not crash the GUI</li>
 *   <li>Timeout: validation can be forcibly cancelled after a configurable deadline</li>
 *   <li>Separate classpath per worker (inherits from parent JVM)</li>
 * </ul>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * WorkerProcessManager manager = WorkerProcessManager.builder()
 *     .heapMb(2048)
 *     .gc(WorkerProcessManager.Gc.G1GC)
 *     .timeoutSeconds(300)
 *     .addDataFile("/path/to/data.xtf")
 *     .addRuleFile("/path/to/rules.groovy", true)
 *     .build();
 *
 * CompletableFuture<ValidationRunResult> future = manager.runAsync(
 *     new ValidateRequest("req-1", payload),
 *     (stage, msg) -> System.out.println(stage + ": " + msg));
 *
 * ValidationRunResult result = future.get();
 * manager.close();
 * }</pre>
 */
public class WorkerProcessManager implements AutoCloseable {

    /**
     * Supported garbage collector implementations for the worker JVM.
     */
    public enum Gc {
        /** Default: G1 garbage collector. */
        G1GC,
        /** Z Garbage Collector for low-latency workloads. */
        ZGC,
        /** Parallel collector for throughput-optimized workloads. */
        PARALLEL,
        /** Serial collector for small heap sizes. */
        SERIAL;

        String jvmFlag() {
            return switch (this) {
                case ZGC -> "-XX:+UseZGC";
                case PARALLEL -> "-XX:+UseParallelGC";
                case SERIAL -> "-XX:+UseSerialGC";
                default -> "-XX:+UseG1GC";
            };
        }
    }

    /**
     * Listener for worker progress events.
     */
    public interface ProgressListener {
        /**
         * Called when the worker emits a progress update.
         *
         * @param stage   the current stage, e.g. "compiling_groovy", "validating"
         * @param message a human-readable message
         */
        void onProgress(String stage, String message);
    }

    private final Process process;
    private final BufferedWriter stdin;
    private final BufferedReader stdout;
    private final BufferedReader stderrReader;
    private final String requestId;
    private final long timeoutSeconds;
    private final Path tempDir;

    private WorkerProcessManager(Builder builder) throws IOException {
        this.requestId = builder.requestId;
        this.timeoutSeconds = builder.timeoutSeconds;

        tempDir = Files.createTempDirectory("ilivalidator-worker-");
        List<String> command = builder.buildCommand();

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(tempDir.toFile());
        pb.redirectErrorStream(false);

        this.process = pb.start();
        this.stdin = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
        this.stdout = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
        this.stderrReader = new BufferedReader(new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8));
    }

    /**
     * Creates a new {@link Builder}.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Starts an asynchronous validation run in the worker process.
     *
     * <p>Returns a {@link CompletableFuture} that completes when the worker
     * sends a {@code result} message, or fails with {@link WorkerException}
     * on error, timeout, or abnormal worker termination.
     *
     * @param request          the validation request payload
     * @param progressListener optional progress listener (may be null)
     * @return a future completing with the validation result
     */
    public CompletableFuture<ValidationRunResult> runAsync(
            WorkerProtocol.ValidateRequest request,
            ProgressListener progressListener) {

        return CompletableFuture.supplyAsync(() -> {
            try {
                String json = WorkerProtocol.serializeRequest(request);
                stdin.write(json);
                stdin.flush();

                long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(timeoutSeconds);

                String line;
                while ((line = stdout.readLine()) != null) {
                    if (process.isAlive() && System.currentTimeMillis() > deadline) {
                        destroyProcess();
                        throw new WorkerException("Timeout nach " + timeoutSeconds + " Sekunden");
                    }

                    JsonObject msg = new Gson().fromJson(line, JsonObject.class);
                    String type = msg.has("type") ? msg.get("type").getAsString() : "";

                    switch (type) {
                        case "progress" -> {
                            if (progressListener != null) {
                                String stage = msg.has("stage") ? msg.get("stage").getAsString() : "";
                                String message = msg.has("message") ? msg.get("message").getAsString() : "";
                                progressListener.onProgress(stage, message);
                            }
                        }
                        case "result" -> {
                            String resultStr = msg.toString();
                            return WorkerProtocol.deserializeResult(resultStr);
                        }
                        case "error" -> {
                            String errMsg = msg.has("message") ? msg.get("message").getAsString() : "Unknown error";
                            String details = msg.has("details") ? msg.get("details").getAsString() : "";
                            throw new WorkerException(errMsg + (details.isEmpty() ? "" : "\n" + details));
                        }
                    }
                }

                int exitCode = process.waitFor();
                if (exitCode != 0) {
                    String stderr = readStderr();
                    throw new WorkerException("Worker exited with code " + exitCode
                            + (stderr.isEmpty() ? "" : "\n" + stderr));
                }

                throw new WorkerException("Worker terminated without sending result");

            } catch (IOException e) {
                String stderr = readStderr();
                throw new WorkerException("IO error: " + e.getMessage()
                        + (stderr.isEmpty() ? "" : "\n" + stderr), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                destroyProcess();
                throw new WorkerException("Aborted");
            }
        });
    }

    /**
     * Cancels the running validation by destroying the worker process.
     */
    public void cancel() {
        destroyProcess();
        try { stdin.close(); } catch (IOException ignored) {}
    }

    private void destroyProcess() {
        if (process != null && process.isAlive()) {
            process.destroy();
            try {
                if (!process.waitFor(5, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }
            } catch (InterruptedException e) {
                process.destroyForcibly();
                Thread.currentThread().interrupt();
            }
        }
    }

    private String readStderr() {
        try {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = stderrReader.readLine()) != null) {
                if (!sb.isEmpty()) sb.append("\n");
                sb.append(line);
            }
            return sb.toString();
        } catch (IOException e) {
            return "";
        }
    }

    /**
     * Destroys the worker process and cleans up resources.
     */
    @Override
    public void close() {
        destroyProcess();
        try { stdin.close(); } catch (IOException ignored) {}
        try { stdout.close(); } catch (IOException ignored) {}
        try { stderrReader.close(); } catch (IOException ignored) {}
        cleanupTempDir();
    }

    private void cleanupTempDir() {
        try {
            if (Files.exists(tempDir)) {
                try (var stream = Files.walk(tempDir)) {
                    stream.sorted(java.util.Comparator.reverseOrder())
                            .forEach(p -> {
                                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                            });
                }
            }
        } catch (IOException ignored) {}
    }

    /**
     * Exception thrown on worker process failure, timeout, or abnormal termination.
     */
    public static class WorkerException extends RuntimeException {
        public WorkerException(String message) {
            super(message);
        }

        public WorkerException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Builder for configuring and creating a {@link WorkerProcessManager}.
     */
    public static class Builder {
        private String javaExecutable;
        private int heapMb = 2048;
        private Gc gc = Gc.G1GC;
        private String requestId = java.util.UUID.randomUUID().toString();
        private final List<String> dataFiles = new ArrayList<>();
        private final List<WorkerProtocol.RuleFileSpec> ruleFiles = new ArrayList<>();
        private final Map<String, String> settings = new java.util.LinkedHashMap<>();
        private long timeoutSeconds = 300;

        /**
         * Path to the Java executable. Auto-detected if not set.
         */
        public Builder javaExecutable(String path) {
            this.javaExecutable = path;
            return this;
        }

        /**
         * Maximum heap size in MB (minimum 64, default 2048).
         */
        public Builder heapMb(int mb) {
            this.heapMb = Math.max(64, mb);
            return this;
        }

        /**
         * Garbage collector to use (default: G1GC).
         */
        public Builder gc(Gc gc) {
            this.gc = gc != null ? gc : Gc.G1GC;
            return this;
        }

        /**
         * Request identifier for tracing.
         */
        public Builder requestId(String id) {
            this.requestId = id;
            return this;
        }

        /**
         * Adds a transfer data file to validate.
         */
        public Builder addDataFile(String file) {
            this.dataFiles.add(file);
            return this;
        }

        /**
         * Adds a Groovy rule file reference.
         *
         * @param path    the file path
         * @param enabled whether the rule file is active
         */
        public Builder addRuleFile(String path, boolean enabled) {
            this.ruleFiles.add(new WorkerProtocol.RuleFileSpec(path, enabled));
            return this;
        }

        /**
         * Adds a named ilivalidator setting.
         *
         * @param key   the settings key
         * @param value the value; blank values are ignored
         */
        public Builder addSetting(String key, String value) {
            if (value != null && !value.isBlank()) {
                this.settings.put(key, value);
            }
            return this;
        }

        /**
         * Timeout in seconds (default 300).
         */
        public Builder timeoutSeconds(long seconds) {
            this.timeoutSeconds = seconds > 0 ? seconds : 300;
            return this;
        }

        /**
         * Builds and starts the worker process.
         *
         * @return a new WorkerProcessManager with stdin/stdout connected
         * @throws IOException if the process cannot be started
         */
        public WorkerProcessManager build() throws IOException {
            if (javaExecutable == null || javaExecutable.isBlank()) {
                javaExecutable = resolveJavaExecutable();
            }
            return new WorkerProcessManager(this);
        }

        List<String> buildCommand() {
            List<String> cmd = new ArrayList<>();
            cmd.add(javaExecutable);
            cmd.add("-Xmx" + heapMb + "m");
            cmd.add("-Xms64m");
            cmd.add(gc.jvmFlag());
            cmd.add("--enable-native-access=ALL-UNNAMED");
            cmd.add("-Djava.awt.headless=true");
            cmd.add("-cp");
            cmd.add(System.getProperty("java.class.path"));
            cmd.add(WorkerMain.class.getName());
            return cmd;
        }

        static String resolveJavaExecutable() {
            String javaHome = System.getProperty("java.home");
            if (javaHome != null) {
                Path javaBin = Path.of(javaHome, "bin", "java");
                if (Files.isExecutable(javaBin)) {
                    return javaBin.toString();
                }
            }
            var processHandle = ProcessHandle.current().info().command();
            if (processHandle.isPresent()) {
                return processHandle.get();
            }
            return "java";
        }
    }

    /**
     * Returns the total system RAM in MB.
     */
    public static int getSystemRamMb() {
        try {
            OperatingSystemMXBean osBean = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            return (int) (osBean.getTotalMemorySize() / (1024 * 1024));
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Computes a sensible default heap size based on available system memory.
     *
     * <p>Returns 2048 MB for systems with 2 GB or more RAM, otherwise half
     * of the available memory (minimum 256 MB).
     */
    public static int computeDefaultHeapMb() {
        int systemRamMb = getSystemRamMb();
        if (systemRamMb <= 0) {
            return 2048;
        }
        if (systemRamMb >= 2048) {
            return 2048;
        }
        return Math.max(256, systemRamMb / 2);
    }

    /**
     * Returns human-readable labels for the available GC implementations.
     */
    public static List<String> availableGcLabels() {
        return List.of("G1 (Standard)", "Z (niedrige Latenz)", "Parallel (Durchsatz)", "Serial (kleiner Heap)");
    }

    /**
     * Maps a combo box index to a {@link Gc} value.
     */
    public static Gc gcFromIndex(int index) {
        return switch (index) {
            case 1 -> Gc.ZGC;
            case 2 -> Gc.PARALLEL;
            case 3 -> Gc.SERIAL;
            default -> Gc.G1GC;
        };
    }

    /**
     * Maps a {@link Gc} value to a combo box index.
     */
    public static int gcIndexFrom(Gc gc) {
        return switch (gc) {
            case ZGC -> 1;
            case PARALLEL -> 2;
            case SERIAL -> 3;
            default -> 0;
        };
    }
}
