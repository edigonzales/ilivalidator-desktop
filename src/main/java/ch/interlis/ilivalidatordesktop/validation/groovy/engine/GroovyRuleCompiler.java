package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.dsl.ValidationRuleScript;

import groovy.lang.GroovyClassLoader;
import groovy.lang.GroovyCodeSource;
import groovy.lang.Script;
import org.codehaus.groovy.control.CompilationFailedException;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.codehaus.groovy.control.messages.Message;
import org.codehaus.groovy.control.messages.SyntaxErrorMessage;
import org.codehaus.groovy.syntax.SyntaxException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult.Diagnostic;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult.DiagnosticSeverity;

public final class GroovyRuleCompiler {

    private final GroovyClassLoader groovyClassLoader;

    public GroovyRuleCompiler() {
        this(GroovyRuleCompiler.class.getClassLoader());
    }

    public GroovyRuleCompiler(ClassLoader parent) {
        CompilerConfiguration config = new CompilerConfiguration();
        config.setScriptBaseClass(ValidationRuleScript.class.getName());
        config.setSourceEncoding(StandardCharsets.UTF_8.name());
        config.setTolerance(0);

        this.groovyClassLoader = new GroovyClassLoader(parent, config);
    }

    public RuleCompilationResult compile(Path file) {
        if (file == null) {
            return RuleCompilationResult.failure(
                Diagnostic.error("file is null", null, 0));
        }

        String fileName = file.getFileName() != null ? file.getFileName().toString() : "unknown.groovy";
        String source;
        try {
            source = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return RuleCompilationResult.failure(
                Diagnostic.error("COMPILE_IO", "Cannot read file: " + e.getMessage(), file, 0));
        }

        return compile(file, source, fileName);
    }

    public RuleCompilationResult compile(Path file, String source, String fileName) {
        GroovyCodeSource codeSource = new GroovyCodeSource(
            source, fileName, "");

        Class<?> scriptClass;
        try {
            scriptClass = groovyClassLoader.parseClass(codeSource);
        } catch (MultipleCompilationErrorsException e) {
            return handleCompilationErrors(e, file);
        } catch (CompilationFailedException e) {
            return RuleCompilationResult.failure(
                Diagnostic.error("COMPILE_FAILED",
                    "Compilation failed: " + e.getMessage(), file, 0));
        }

        if (!ValidationRuleScript.class.isAssignableFrom(scriptClass)) {
            return RuleCompilationResult.failure(
                Diagnostic.error("NOT_SCRIPT",
                    "Script must extend ValidationRuleScript (check CompilerConfiguration)", file, 0));
        }

        try {
            Script script = (Script) scriptClass.getDeclaredConstructor().newInstance();
            script.run();

            if (!(script instanceof ValidationRuleScript ruleScript)) {
                return RuleCompilationResult.failure(
                    Diagnostic.error("NOT_SCRIPT",
                        "Expected ValidationRuleScript instance", file, 0));
            }

            RuleSet ruleSet = ruleScript.buildRuleSet();
            return RuleCompilationResult.success(ruleSet);

        } catch (Exception e) {
            return handleExecutionError(e, file, fileName);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private RuleCompilationResult handleCompilationErrors(
        MultipleCompilationErrorsException e, Path file) {

        List<Diagnostic> diagnostics = new ArrayList<>();
        List errors = e.getErrorCollector().getErrors();

        for (Object obj : errors) {
            Message msg = (Message) obj;
            if (msg instanceof SyntaxErrorMessage sem) {
                SyntaxException se = sem.getCause();
                diagnostics.add(Diagnostic.error(
                    "SYNTAX_ERROR",
                    se.getMessage(),
                    file,
                    se.getLine()));
            } else {
                diagnostics.add(Diagnostic.error(
                    "COMPILE_ERROR",
                    msg.toString(),
                    file,
                    0));
            }
        }

        if (diagnostics.isEmpty()) {
            diagnostics.add(Diagnostic.error(
                "COMPILE_FAILED",
                e.getMessage(),
                file,
                0));
        }

        return RuleCompilationResult.failure(diagnostics);
    }

    private RuleCompilationResult handleExecutionError(Exception e, Path file, String fileName) {
        if (e instanceof IllegalStateException || e instanceof IllegalArgumentException) {
            return RuleCompilationResult.failure(
                Diagnostic.error("RULE_DSL_ERROR",
                    "DSL validation error: " + e.getMessage(), file, 0));
        }

        StackTraceElement[] stack = e.getStackTrace();
        int line = 0;
        for (StackTraceElement el : stack) {
            if (fileName.equals(el.getFileName())) {
                line = el.getLineNumber();
                break;
            }
        }

        String exceptionMessage = e.getMessage() != null
            ? e.getMessage()
            : e.getClass().getSimpleName();

        return RuleCompilationResult.failure(
            Diagnostic.error("EXECUTION_ERROR",
                exceptionMessage, file, line));
    }

    public void close() {
        try {
            groovyClassLoader.close();
        } catch (IOException ignored) {
        }
    }
}
