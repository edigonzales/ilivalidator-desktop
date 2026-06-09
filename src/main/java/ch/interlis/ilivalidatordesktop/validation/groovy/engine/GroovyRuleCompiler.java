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

/**
 * Compiles a Groovy rule file into a {@link RuleSet}.
 *
 * <p>Configures a {@link GroovyClassLoader} with {@link ValidationRuleScript}
 * as the script base class, which provides the {@code rules { }} DSL entry point.
 *
 * <h3>Compilation pipeline</h3>
 * <ol>
 *   <li>Read the {@code .groovy} file with UTF-8 encoding</li>
 *   <li>Parse with GroovyClassLoader; syntax errors are captured as diagnostics</li>
 *   <li>Instantiate the script and call {@link Script#run()} to collect DSL rules</li>
 *   <li>Call {@link ValidationRuleScript#buildRuleSet()} and return the result</li>
 * </ol>
 *
 * <h3>Error handling</h3>
 * Compilation produces a {@link RuleCompilationResult} that either contains
 * a {@link RuleSet} on success or a list of {@link Diagnostic} entries on failure.
 * Errors are classified as:
 * <ul>
 *   <li>{@code SYNTAX_ERROR} – Groovy syntax/parse error (includes line number)</li>
 *   <li>{@code COMPILE_FAILED} – general compilation failure</li>
 *   <li>{@code RULE_DSL_ERROR} – DSL validation error (missing check, duplicate ID, etc.)</li>
 *   <li>{@code EXECUTION_ERROR} – runtime exception during script execution</li>
 * </ul>
 *
 * <h3>Security</h3>
 * {@code @Grab} annotations are effectively disabled because no dependency
 * management is configured. The compiler does not perform network downloads.
 *
 * <h3>ClassLoader lifecycle</h3>
 * The compiler owns a {@link GroovyClassLoader}. Call {@link #close()} to release
 * classloader resources when done. However, the loaded script classes must remain
 * accessible during validation, so the loader must not be closed until after the
 * validation run completes.
 */
public final class GroovyRuleCompiler {

    private final GroovyClassLoader groovyClassLoader;

    /**
     * Creates a compiler with the default parent classloader.
     */
    public GroovyRuleCompiler() {
        this(GroovyRuleCompiler.class.getClassLoader());
    }

    /**
     * Creates a compiler with a specific parent classloader.
     *
     * @param parent the parent classloader for Groovy classes
     */
    public GroovyRuleCompiler(ClassLoader parent) {
        CompilerConfiguration config = new CompilerConfiguration();
        config.setScriptBaseClass(ValidationRuleScript.class.getName());
        config.setSourceEncoding(StandardCharsets.UTF_8.name());
        config.setTolerance(0);

        this.groovyClassLoader = new GroovyClassLoader(parent, config);
    }

    /**
     * Compiles a rule file from disk.
     *
     * @param file the path to the {@code .groovy} rule file
     * @return the compilation result (rule set or diagnostics)
     */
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

    /**
     * Compiles a rule from in-memory source code.
     *
     * @param file     the source file path (for error reporting)
     * @param source   the Groovy source code
     * @param fileName the logical file name for error messages
     * @return the compilation result
     */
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

    /**
     * Closes the underlying {@link GroovyClassLoader} and releases resources.
     *
     * <p>Must only be called after all validation runs using this compiler
     * have completed, as the loaded script classes need the classloader to
     * remain open during rule evaluation.
     */
    public void close() {
        try {
            groovyClassLoader.close();
        } catch (IOException ignored) {
        }
    }
}
