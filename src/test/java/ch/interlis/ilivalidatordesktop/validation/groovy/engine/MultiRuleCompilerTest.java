package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MultiRuleCompilerTest {

    @TempDir
    Path tempDir;

    private static final String VALID_RULE = """
        rules {
            mandatory('test-rule') {
                on 'Model.Topic.Class'
                message 'Test message'
                check { self -> self.text('title') != null }
            }
        }
        """;

    private static final String ANOTHER_VALID_RULE = """
        rules {
            mandatory('another-rule') {
                on 'Model.Topic.OtherClass'
                message 'Another message'
                check { self -> self.text('name') != null }
            }
        }
        """;

    private static final String INVALID_SYNTAX = """
        rules {
            mandatory('broken')
                on 'Model.Topic.Class'
        """;

    private static final String DUPLICATE_ID_RULE = """
        rules {
            mandatory('test-rule') {
                on 'Model.Topic.OtherClass'
                message 'Duplicate'
                check { self -> true }
            }
        }
        """;

    @Test
    void compile_singleValidFile_succeeds() throws Exception {
        Path file = tempDir.resolve("valid.groovy");
        Files.writeString(file, VALID_RULE);

        MultiRuleCompiler compiler = new MultiRuleCompiler();
        MultiRuleCompiler.MultiCompilationResult result = compiler.compile(List.of(file));

        assertFalse(result.hasErrors());
        assertTrue(result.hasAnyRules());
        assertEquals(1, result.mergedRuleSet().size());
        assertEquals(1, result.perFileResults().size());
    }

    @Test
    void compile_multipleValidFiles_succeeds() throws Exception {
        Path file1 = tempDir.resolve("rules1.groovy");
        Path file2 = tempDir.resolve("rules2.groovy");
        Files.writeString(file1, VALID_RULE);
        Files.writeString(file2, ANOTHER_VALID_RULE);

        MultiRuleCompiler compiler = new MultiRuleCompiler();
        MultiRuleCompiler.MultiCompilationResult result = compiler.compile(List.of(file1, file2));

        assertFalse(result.hasErrors());
        assertEquals(2, result.mergedRuleSet().size());
    }

    @Test
    void compile_invalidFile_returnsErrors() throws Exception {
        Path file = tempDir.resolve("invalid.groovy");
        Files.writeString(file, INVALID_SYNTAX);

        MultiRuleCompiler compiler = new MultiRuleCompiler();
        MultiRuleCompiler.MultiCompilationResult result = compiler.compile(List.of(file));

        assertTrue(result.hasErrors());
        assertFalse(result.hasAnyRules());
    }

    @Test
    void compile_mixedValidAndInvalid_collectsDiagnostics() throws Exception {
        Path file1 = tempDir.resolve("valid.groovy");
        Path file2 = tempDir.resolve("invalid.groovy");
        Files.writeString(file1, VALID_RULE);
        Files.writeString(file2, INVALID_SYNTAX);

        MultiRuleCompiler compiler = new MultiRuleCompiler();
        MultiRuleCompiler.MultiCompilationResult result = compiler.compile(List.of(file1, file2));

        assertTrue(result.hasErrors());
        // Valid file rules are still included
        assertTrue(result.perFileResults().size() >= 1);
    }

    @Test
    void compile_duplicateIdsAcrossFiles_detectsDuplicates() throws Exception {
        Path file1 = tempDir.resolve("rules1.groovy");
        Path file2 = tempDir.resolve("rules2.groovy");
        Files.writeString(file1, VALID_RULE); // contains 'test-rule'
        Files.writeString(file2, DUPLICATE_ID_RULE); // also contains 'test-rule'

        MultiRuleCompiler compiler = new MultiRuleCompiler();
        MultiRuleCompiler.MultiCompilationResult result = compiler.compile(List.of(file1, file2));

        assertTrue(result.hasErrors());
        boolean hasDuplicateDiag = result.allDiagnostics().stream()
            .anyMatch(d -> "DUPLICATE_ID".equals(d.code()));
        assertTrue(hasDuplicateDiag);
    }

    @Test
    void compile_emptyFileList_returnsEmpty() {
        MultiRuleCompiler compiler = new MultiRuleCompiler();
        MultiRuleCompiler.MultiCompilationResult result = compiler.compile(List.of());

        assertFalse(result.hasErrors());
        assertFalse(result.hasAnyRules());
        assertTrue(result.mergedRuleSet().isEmpty());
    }

    @Test
    void compile_nullFileList_returnsEmpty() {
        MultiRuleCompiler compiler = new MultiRuleCompiler();
        MultiRuleCompiler.MultiCompilationResult result = compiler.compile(null);

        assertFalse(result.hasErrors());
        assertFalse(result.hasAnyRules());
    }
}
