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

public class WorkerProcessManager implements AutoCloseable {

    public enum Gc {
        G1GC, ZGC, PARALLEL, SERIAL;

        String jvmFlag() {
            return switch (this) {
                case ZGC -> "-XX:+UseZGC";
                case PARALLEL -> "-XX:+UseParallelGC";
                case SERIAL -> "-XX:+UseSerialGC";
                default -> "-XX:+UseG1GC";
            };
        }
    }

    public interface ProgressListener {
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

    public static Builder builder() {
        return new Builder();
    }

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

    public static class WorkerException extends RuntimeException {
        public WorkerException(String message) {
            super(message);
        }

        public WorkerException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public static class Builder {
        private String javaExecutable;
        private int heapMb = 2048;
        private Gc gc = Gc.G1GC;
        private String requestId = java.util.UUID.randomUUID().toString();
        private final List<String> dataFiles = new ArrayList<>();
        private final List<WorkerProtocol.RuleFileSpec> ruleFiles = new ArrayList<>();
        private final Map<String, String> settings = new java.util.LinkedHashMap<>();
        private long timeoutSeconds = 300;

        public Builder javaExecutable(String path) {
            this.javaExecutable = path;
            return this;
        }

        public Builder heapMb(int mb) {
            this.heapMb = Math.max(64, mb);
            return this;
        }

        public Builder gc(Gc gc) {
            this.gc = gc != null ? gc : Gc.G1GC;
            return this;
        }

        public Builder requestId(String id) {
            this.requestId = id;
            return this;
        }

        public Builder addDataFile(String file) {
            this.dataFiles.add(file);
            return this;
        }

        public Builder addRuleFile(String path, boolean enabled) {
            this.ruleFiles.add(new WorkerProtocol.RuleFileSpec(path, enabled));
            return this;
        }

        public Builder addSetting(String key, String value) {
            if (value != null && !value.isBlank()) {
                this.settings.put(key, value);
            }
            return this;
        }

        public Builder timeoutSeconds(long seconds) {
            this.timeoutSeconds = seconds > 0 ? seconds : 300;
            return this;
        }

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

    public static int getSystemRamMb() {
        try {
            OperatingSystemMXBean osBean = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            return (int) (osBean.getTotalMemorySize() / (1024 * 1024));
        } catch (Exception e) {
            return 0;
        }
    }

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

    public static List<String> availableGcLabels() {
        return List.of("G1 (Standard)", "Z (niedrige Latenz)", "Parallel (Durchsatz)", "Serial (kleiner Heap)");
    }

    public static Gc gcFromIndex(int index) {
        return switch (index) {
            case 1 -> Gc.ZGC;
            case 2 -> Gc.PARALLEL;
            case 3 -> Gc.SERIAL;
            default -> Gc.G1GC;
        };
    }

    public static int gcIndexFrom(Gc gc) {
        return switch (gc) {
            case ZGC -> 1;
            case PARALLEL -> 2;
            case SERIAL -> 3;
            default -> 0;
        };
    }
}
