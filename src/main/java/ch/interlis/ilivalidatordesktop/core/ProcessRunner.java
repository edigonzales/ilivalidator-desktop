package ch.interlis.ilivalidatordesktop.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs ilivalidator tools in a separate Java process.
 *
 * <p>Isolates CLI-oriented tools to avoid {@code System.exit} risks
 * and global logger side-effects (Spec 5.6, Phase 5).</p>
 */
public final class ProcessRunner {

    private ProcessRunner() {
        // utility class
    }

    /**
     * Result of a process execution.
     *
     * @param exitCode process exit code
     * @param output   stdout content
     * @param error    stderr content
     */
    public record Result(int exitCode, String output, String error) {

        public boolean isSuccess() {
            return exitCode == 0;
        }

        public String combined() {
            StringBuilder sb = new StringBuilder();
            if (!output.isEmpty()) {
                sb.append("=== stdout ===\n").append(output).append("\n");
            }
            if (!error.isEmpty()) {
                sb.append("=== stderr ===\n").append(error).append("\n");
            }
            return sb.toString();
        }
    }

    /**
     * Runs the given ilivalidator CLI arguments in a separate Java process.
     *
     * @param args ilivalidator CLI arguments (e.g. {@code "--check-repo-data", "url"})
     * @return process result
     */
    public static Result run(String... args) {
        String javaHome = System.getProperty("java.home");
        String javaExe = javaHome + "/bin/java";

        String classPath = System.getProperty("java.class.path");

        List<String> command = new ArrayList<>();
        command.add(javaExe);
        command.add("--enable-native-access=ALL-UNNAMED");
        command.add("-cp");
        command.add(classPath);
        command.add("org.interlis2.validator.Main");

        for (String arg : args) {
            command.add(arg);
        }

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(false);

        Process process;
        try {
            process = pb.start();
        } catch (IOException e) {
            return new Result(-1, "", "Failed to start process: " + e.getMessage());
        }

        String output = readStream(process.getInputStream());
        String error = readStream(process.getErrorStream());

        try {
            boolean finished = process.waitFor(60, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new Result(-2, output, error + "\nProcess timed out and was killed.");
            }
            return new Result(process.exitValue(), output, error);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            return new Result(-3, output, error + "\nProcess interrupted.");
        }
    }

    private static String readStream(InputStream is) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        } catch (IOException ignored) {
            // Stream closed
        }
        return sb.toString();
    }
}
