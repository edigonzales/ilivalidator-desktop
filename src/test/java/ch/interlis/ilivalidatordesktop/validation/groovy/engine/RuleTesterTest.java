package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.iom.IomObject;
import ch.interlis.iom_j.Iom_jObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RuleTesterTest {

    private GroovyRuleCompiler compiler;
    private RuleSet ruleSet;
    private RuleSet multiTargetRuleSet;
    private RuleSet whereRuleSet;

    @BeforeEach
    void setUp() {
        compiler = new GroovyRuleCompiler();

        RuleCompilationResult result = compiler.compile(
            resource("valid-multiple-rules.groovy"));
        assertTrue(result.success());
        ruleSet = result.ruleSet().get();

        RuleCompilationResult multiResult = compiler.compile(
            resource("valid-multiple-targets.groovy"));
        assertTrue(multiResult.success());
        multiTargetRuleSet = multiResult.ruleSet().get();

        RuleCompilationResult whereResult = compiler.compile(
            resource("valid-where-clause.groovy"));
        assertTrue(whereResult.success());
        whereRuleSet = whereResult.ruleSet().get();
    }

    @AfterEach
    void tearDown() {
        compiler.close();
    }

    private Path resource(String name) {
        return Path.of("src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/" + name);
    }

    private IomObject createDataset(String oid) {
        IomObject obj = new Iom_jObject("Example.Topic.Dataset", oid);
        return obj;
    }

    @Test
    void rulePassesWhenCheckReturnsTrue() {
        IomObject dataset = createDataset("oid-1");
        dataset.setattrvalue("title", "My Title");
        dataset.setattrvalue("identifier", "DS-001");

        RuleTester tester = new RuleTester(ruleSet);
        List<RuleTestResult> results = tester.test(dataset, "Example.Topic.Dataset");

        assertEquals(2, results.size());
        assertTrue(results.get(0).isPassed());
        assertTrue(results.get(1).isPassed());
        assertNull(results.get(0).exception());
    }

    @Test
    void ruleFailsWhenCheckReturnsFalse() {
        IomObject dataset = createDataset("oid-2");
        dataset.setattrvalue("title", "My Title");

        RuleTester tester = new RuleTester(ruleSet);
        List<RuleTestResult> results = tester.test(dataset, "Example.Topic.Dataset");

        assertEquals(2, results.size());
        assertTrue(results.get(0).isPassed(), "title is present");
        assertTrue(results.get(1).isFailed(), "identifier is missing");
        assertNotNull(results.get(1).result());
        assertTrue(results.get(1).result() instanceof RuleEvaluationResult.Failed);
    }

    @Test
    void textMethodReturnsNullForUndefinedAttribute() {
        IomObject dataset = createDataset("oid-3");
        dataset.setattrvalue("title", "My Title");

        RuleTester tester = new RuleTester(ruleSet);
        List<RuleTestResult> results = tester.test(dataset, "Example.Topic.Dataset");

        assertEquals(2, results.size());
        assertTrue(results.get(0).isPassed(), "title-present: title is set");
        assertTrue(results.get(1).isFailed(), "identifier-present: identifier is not set");
    }

    @Test
    void whereClauseSkipsWhenWhereFalse() {
        RuleTester tester = new RuleTester(whereRuleSet);

        IomObject draft = new Iom_jObject("Catalog.Topic.Dataset", "oid-draft");
        draft.setattrvalue("status", "draft");

        List<RuleTestResult> results = tester.test(draft, "Catalog.Topic.Dataset");
        assertEquals(1, results.size());
        assertTrue(results.get(0).isSkipped(), "Should skip when status != published");
        assertTrue(results.get(0).result() instanceof RuleEvaluationResult.Skipped);
        String reason = ((RuleEvaluationResult.Skipped) results.get(0).result()).reason();
        assertTrue(reason.contains("where"));
    }

    @Test
    void whereClauseEvaluatesWhenWhereTrue() {
        RuleTester tester = new RuleTester(whereRuleSet);

        IomObject published = new Iom_jObject("Catalog.Topic.Dataset", "oid-pub");
        published.setattrvalue("status", "published");
        published.setattrvalue("publicationDate", "2024-01-15");

        List<RuleTestResult> results = tester.test(published, "Catalog.Topic.Dataset");
        assertEquals(1, results.size());
        assertTrue(results.get(0).isPassed(), "Should pass when status=published and date is set");
    }

    @Test
    void whereTrueCheckFails() {
        RuleTester tester = new RuleTester(whereRuleSet);

        IomObject published = new Iom_jObject("Catalog.Topic.Dataset", "oid-nodate");
        published.setattrvalue("status", "published");

        List<RuleTestResult> results = tester.test(published, "Catalog.Topic.Dataset");
        assertEquals(1, results.size());
        assertTrue(results.get(0).isFailed(), "Should fail: status=published but date missing");
    }

    @Test
    void exceptionInCheckIsCaught() {
        GroovyRuleCompiler localCompiler = new GroovyRuleCompiler();
        try {
            Path brokenRuleFile = writeTempRule(
                "rules.groovy",
                """
                rules {
                    mandatory('broken-rule') {
                        on 'Example.Topic.Dataset'
                        message 'Test'
                        check { self -> self.unknownMethod() }
                    }
                }
                """);
            RuleCompilationResult result = localCompiler.compile(brokenRuleFile);
            assertTrue(result.success());

            RuleTester tester = new RuleTester(result.ruleSet().get());
            IomObject dataset = createDataset("oid-err");
            List<RuleTestResult> results = tester.test(dataset, "Example.Topic.Dataset");

            assertEquals(1, results.size());
            assertTrue(results.get(0).hasError());
            assertNotNull(results.get(0).exception());
        } finally {
            localCompiler.close();
        }
    }

    @Test
    void testMultipleObjects() {
        RuleTester tester = new RuleTester(ruleSet);

        IomObject obj1 = new Iom_jObject("Example.Topic.Dataset", "oid-1");
        obj1.setattrvalue("title", "Title 1");
        obj1.setattrvalue("identifier", "ID-1");

        IomObject obj2 = new Iom_jObject("Example.Topic.Dataset", "oid-2");
        obj2.setattrvalue("title", "Title 2");

        List<RuleTestResult> results = tester.test(List.of(obj1, obj2), "Example.Topic.Dataset");
        assertEquals(4, results.size());

        long passed = results.stream().filter(RuleTestResult::isPassed).count();
        long failed = results.stream().filter(RuleTestResult::isFailed).count();
        assertEquals(3, passed);
        assertEquals(1, failed);
    }

    @Test
    void ruleAppliesToMultipleTargetClasses() {
        RuleTester tester = new RuleTester(multiTargetRuleSet);

        IomObject dataset = new Iom_jObject("Catalog.Topic.Dataset", "oid-1");
        dataset.setattrvalue("identifier", "ID-1");
        List<RuleTestResult> results1 = tester.test(dataset, "Catalog.Topic.Dataset");
        assertEquals(1, results1.size());
        assertTrue(results1.get(0).isPassed());

        IomObject series = new Iom_jObject("Catalog.Topic.DatasetSeries", "oid-2");
        series.setattrvalue("identifier", "ID-2");
        List<RuleTestResult> results2 = tester.test(series, "Catalog.Topic.DatasetSeries");
        assertEquals(1, results2.size());
        assertTrue(results2.get(0).isPassed());
    }

    @Test
    void noRulesMatchForDifferentTargetClass() {
        RuleTester tester = new RuleTester(ruleSet);

        IomObject other = new Iom_jObject("Other.Topic.Person", "oid-1");
        List<RuleTestResult> results = tester.test(other, "Other.Topic.Person");
        assertEquals(0, results.size());
    }

    @Test
    void ruleAppliesToWithClassNameMatching() {
        RuleTester tester = new RuleTester(ruleSet);

        IomObject obj = new Iom_jObject("Other.Model.Example.Topic.Dataset", "oid-1");
        obj.setattrvalue("title", "Title");

        List<RuleTestResult> results = tester.test(obj, "Other.Model.Example.Topic.Dataset");
        assertEquals(2, results.size());
    }

    @Test
    void ruleTestResultContainsMetadata() {
        RuleTester tester = new RuleTester(ruleSet);

        IomObject dataset = createDataset("oid-1");
        dataset.setattrvalue("title", "Test");
        dataset.setattrvalue("identifier", "ID-1");

        List<RuleTestResult> results = tester.test(dataset, "Example.Topic.Dataset");
        assertEquals(2, results.size());

        for (RuleTestResult r : results) {
            assertNotNull(r.rule());
            assertNotNull(r.duration());
            assertEquals("Example.Topic.Dataset", r.objectTag());
            assertEquals("oid-1", r.objectTid());
            assertNotNull(r.description());
        }
    }

    @Test
    void nullRuleSetThrows() {
        assertThrows(IllegalArgumentException.class, () -> new RuleTester(null));
    }

    @Test
    void nullIomObjectThrows() {
        RuleTester tester = new RuleTester(ruleSet);
        assertThrows(IllegalArgumentException.class, () -> tester.test((IomObject) null, "Example.Topic.Dataset"));
    }

    @Test
    void ruleSetAccessor() {
        RuleTester tester = new RuleTester(ruleSet);
        assertSame(ruleSet, tester.ruleSet());
    }

    private Path writeTempRule(String fileName, String content) {
        try {
            Path dir = Path.of("build/tmp/test-rules");
            java.nio.file.Files.createDirectories(dir);
            Path file = dir.resolve(fileName);
            java.nio.file.Files.writeString(file, content);
            return file;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
