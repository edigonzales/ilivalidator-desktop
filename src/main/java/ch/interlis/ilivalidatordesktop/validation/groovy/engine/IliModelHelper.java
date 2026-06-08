package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.ehi.basics.logging.EhiLogger;
import ch.ehi.basics.logging.LogEvent;
import ch.ehi.basics.logging.LogListener;
import ch.interlis.ili2c.Ili2c;
import ch.interlis.ili2c.Ili2cFailure;
import ch.interlis.ili2c.metamodel.TransferDescription;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class IliModelHelper {

    private IliModelHelper() {
    }

    public record IliCompileResult(
        boolean ok,
        String logOutput,
        TransferDescription transferDescription
    ) {}

    public static IliCompileResult compileFile(Path iliFile, List<Path> modelDirectories) {
        if (iliFile == null || !Files.exists(iliFile)) {
            return new IliCompileResult(false,
                "ILI file not found: " + iliFile, null);
        }

        StringBuilder logBuilder = new StringBuilder();
        LogListener listener = event -> {
            String kind = EhiLogger.kindToString(event.getEventKind());
            logBuilder.append(kind).append(": ").append(event.getEventMsg()).append("\n");
        };

        EhiLogger.getInstance().addListener(listener);
        try {
            ArrayList<String> filePaths = new ArrayList<>();
            filePaths.add(iliFile.toFile().getAbsolutePath());

            ArrayList<String> dirPaths = new ArrayList<>();
            if (modelDirectories != null) {
                for (Path dir : modelDirectories) {
                    if (Files.isDirectory(dir)) {
                        dirPaths.add(dir.toFile().getAbsolutePath());
                    }
                }
            }

            TransferDescription td = Ili2c.compileIliFiles(filePaths, dirPaths);
            return new IliCompileResult(true, logBuilder.toString(), td);

        } catch (Ili2cFailure e) {
            logBuilder.append("ERROR: ").append(e.getMessage()).append("\n");
            return new IliCompileResult(false, logBuilder.toString(), null);
        } catch (Exception e) {
            logBuilder.append("ERROR: ").append(e.getMessage()).append("\n");
            return new IliCompileResult(false, logBuilder.toString(), null);
        } finally {
            EhiLogger.getInstance().removeListener(listener);
        }
    }

    public static IliCompileResult compile(Path iliFile) throws IOException {
        return compileFile(iliFile, List.of());
    }

    public static IliCompileResult compile(Path iliFile, List<Path> modelDirectories)
        throws IOException {
        return compileFile(iliFile, modelDirectories);
    }

    public static IliCompileResult compile(String iliContent, List<Path> modelDirectories)
        throws IOException {
        if (iliContent == null || iliContent.isBlank()) {
            return new IliCompileResult(false,
                "ILI content must not be null or blank", null);
        }

        Path tempFile = Files.createTempFile("generated-ili-", ".ili");
        try {
            Files.writeString(tempFile, iliContent, StandardCharsets.UTF_8);
            return compileFile(tempFile, modelDirectories);
        } finally {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
            }
        }
    }
}
