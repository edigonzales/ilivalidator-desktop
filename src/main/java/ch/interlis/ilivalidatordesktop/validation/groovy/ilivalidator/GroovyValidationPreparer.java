package ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator;

import ch.ehi.basics.settings.Settings;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GeneratedModelResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.IliModelHelper;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleRegistry;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.ValidationModelGenerator;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class GroovyValidationPreparer {

    private static final String RUNTIME_MODEL_RESOURCE =
        "/ch/interlis/ilivalidatordesktop/validation/groovy/GroovyValidationRuntime.ili";

    private GroovyValidationPreparer() {
    }

    public static PreparedGroovyValidation prepare(RuleSet ruleSet, List<Path> modelDirectories) {
        if (ruleSet == null || ruleSet.rules().isEmpty()) {
            throw new IllegalArgumentException("ruleSet must not be null or empty");
        }

        try {
            Path tempDir = Files.createTempDirectory("groovy-validation-");
            Path modelsDir = tempDir.resolve("models");
            Files.createDirectories(modelsDir);

            copyRuntimeModel(modelsDir);

            ValidationModelGenerator generator = new ValidationModelGenerator();
            GeneratedModelResult generatedModel = generator.generate(ruleSet);

            Path generatedIli = modelsDir.resolve(generatedModel.modelName() + ".ili");
            Files.writeString(generatedIli, generatedModel.iliContent(), StandardCharsets.UTF_8);

            List<Path> allModelDirs = new ArrayList<>();
            if (modelDirectories != null) {
                allModelDirs.addAll(modelDirectories);
            }
            allModelDirs.add(modelsDir);

            IliModelHelper.IliCompileResult compileResult =
                IliModelHelper.compileFile(generatedIli, allModelDirs);

            if (!compileResult.ok()) {
                throw new IllegalStateException(
                    "Generated ILI model failed to compile: " + compileResult.logOutput()
                        + "\nGenerated ILI:\n" + generatedModel.iliContent());
            }

            RuleRegistry registry = new RuleRegistry(ruleSet);

            return new PreparedGroovyValidation(
                generatedModel,
                registry,
                tempDir,
                List.of(modelsDir),
                List.of(ValidationModelGenerator.RUNTIME_MODEL_NAME, generatedModel.modelName())
            );

        } catch (IOException e) {
            throw new RuntimeException("Failed to prepare Groovy validation: " + e.getMessage(), e);
        }
    }

    public static void contributeToSettings(
        Settings settings,
        PreparedGroovyValidation prepared
    ) {
        Map<String, Class<?>> customFunctions = Map.of(
            "GroovyValidationRuntime.check",
            GroovyCheckIoxPlugin.class
        );
        settings.setTransientObject(
            ch.interlis.iox_j.validator.Validator.CONFIG_CUSTOM_FUNCTIONS,
            customFunctions
        );

        RuleRegistry.storeIn(settings, prepared.ruleRegistry());

        String existingModels = settings.getValue("org.interlis2.validator.modelNames");
        for (String name : prepared.additionalModelNames()) {
            if (existingModels == null || existingModels.isEmpty()) {
                existingModels = name;
            } else {
                existingModels = existingModels + ";" + name;
            }
        }
        settings.setValue("org.interlis2.validator.modelNames", existingModels);

        String existingDirs = settings.getValue("org.interlis2.validator.ilidirs");
        for (Path dir : prepared.additionalModelDirectories()) {
            String dirPath = dir.toAbsolutePath().toString();
            if (existingDirs == null || existingDirs.isEmpty()) {
                existingDirs = dirPath;
            } else {
                existingDirs = existingDirs + ";" + dirPath;
            }
        }
        settings.setValue("org.interlis2.validator.ilidirs", existingDirs);
    }

    private static void copyRuntimeModel(Path modelsDir) throws IOException {
        Path target = modelsDir.resolve(
            ValidationModelGenerator.RUNTIME_MODEL_NAME + ".ili");
        try (InputStream in = GroovyValidationPreparer.class.getResourceAsStream(
            RUNTIME_MODEL_RESOURCE)) {
            if (in == null) {
                throw new IOException(
                    "Runtime model not found on classpath: " + RUNTIME_MODEL_RESOURCE);
            }
            Files.copy(in, target);
        }
    }
}
