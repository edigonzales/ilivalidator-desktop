package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.iom.IomObject;
import ch.interlis.iom_j.Iom_jObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryValidationContextTest {

    private InMemoryValidationContext ctx;
    private IliObject dataset1;
    private IliObject dataset2;

    @BeforeEach
    void setUp() {
        ctx = new InMemoryValidationContext();

        IomObject raw1 = new Iom_jObject("Example.Topic.Dataset", "oid-1");
        raw1.setattrvalue("title", "Dataset One");
        raw1.setattrvalue("identifier", "DS-001");
        dataset1 = new IomObjectIliWrapper(raw1);

        IomObject raw2 = new Iom_jObject("Example.Topic.Dataset", "oid-2");
        raw2.setattrvalue("title", "Dataset Two");
        raw2.setattrvalue("identifier", "DS-002");
        dataset2 = new IomObjectIliWrapper(raw2);
    }

    @Test
    void testObjectsReturnsAddedObjects() {
        ctx.addObject("Example.Topic.Dataset", dataset1);
        ctx.addObject("Example.Topic.Dataset", dataset2);

        List<IliObject> objs = new java.util.ArrayList<>();
        ctx.objects("Example.Topic.Dataset").forEach(objs::add);
        assertEquals(2, objs.size());
        assertTrue(objs.contains(dataset1));
        assertTrue(objs.contains(dataset2));
    }

    @Test
    void testObjectsReturnsEmptyForUnknownClass() {
        List<IliObject> objs = new java.util.ArrayList<>();
        ctx.objects("Unknown.Class").forEach(objs::add);
        assertTrue(objs.isEmpty());
    }

    @Test
    void testCount() {
        ctx.addObject("Example.Topic.Dataset", dataset1);
        ctx.addObject("Example.Topic.Dataset", dataset2);

        assertEquals(2, ctx.count("Example.Topic.Dataset"));
        assertEquals(0, ctx.count("Unknown.Class"));
    }

    @Test
    void testCountWithPredicate() {
        ctx.addObject("Example.Topic.Dataset", dataset1);
        ctx.addObject("Example.Topic.Dataset", dataset2);

        assertEquals(1, ctx.count("Example.Topic.Dataset",
            obj -> "DS-001".equals(obj.text("identifier"))));
        assertEquals(0, ctx.count("Example.Topic.Dataset",
            obj -> "DS-999".equals(obj.text("identifier"))));
    }

    @Test
    void testExists() {
        ctx.addObject("Example.Topic.Dataset", dataset1);
        ctx.addObject("Example.Topic.Dataset", dataset2);

        assertTrue(ctx.exists("Example.Topic.Dataset",
            obj -> "DS-001".equals(obj.text("identifier"))));
        assertFalse(ctx.exists("Example.Topic.Dataset",
            obj -> "DS-999".equals(obj.text("identifier"))));
        assertFalse(ctx.exists("Unknown.Class", obj -> true));
    }

    @Test
    void testExistsByAttributeValue() {
        ctx.addObject("Example.Topic.Dataset", dataset1);
        ctx.addObject("Example.Topic.Dataset", dataset2);

        assertTrue(ctx.exists("Example.Topic.Dataset", "identifier", "DS-001"));
        assertFalse(ctx.exists("Example.Topic.Dataset", "identifier", "DS-999"));
    }

    @Test
    void testFindByTid() {
        ctx.addObject("Example.Topic.Dataset", dataset1);

        Optional<IliObject> found = ctx.findByTid("oid-1");
        assertTrue(found.isPresent());
        assertEquals(dataset1, found.get());

        assertEquals(Optional.empty(), ctx.findByTid("oid-999"));
    }

    @Test
    void testParameters() {
        ctx.setParameter("minLength", 5);
        assertEquals(5, ctx.parameter("minLength"));
        assertNull(ctx.parameter("nonexistent"));
    }

    @Test
    void testAddObjects() {
        ctx.addObjects("Example.Topic.Dataset", List.of(dataset1, dataset2));
        assertEquals(2, ctx.count("Example.Topic.Dataset"));
    }

    @Test
    void testUniqueReturnsTrueWhenValueAppearsOnce() {
        ctx.addObject("Example.Topic.Dataset", dataset1);
        ctx.addObject("Example.Topic.Dataset", dataset2);

        assertTrue(ctx.unique(
            List.of("Example.Topic.Dataset"), "identifier", "DS-001"));
        assertTrue(ctx.unique(
            List.of("Example.Topic.Dataset"), "identifier", "DS-002"));
    }

    @Test
    void testUniqueReturnsTrueWhenValueIsNull() {
        ctx.addObject("Example.Topic.Dataset", dataset1);

        assertTrue(ctx.unique(
            List.of("Example.Topic.Dataset"), "identifier", null));
    }

    @Test
    void testUniqueReturnsTrueWhenValueNotFound() {
        ctx.addObject("Example.Topic.Dataset", dataset1);

        assertTrue(ctx.unique(
            List.of("Example.Topic.Dataset"), "identifier", "DS-999"));
    }

    @Test
    void testUniqueReturnsFalseWhenValueAppearsMultipleTimes() {
        IomObject raw3 = new Iom_jObject("Example.Topic.Dataset", "oid-3");
        raw3.setattrvalue("identifier", "DS-001");
        IliObject dataset3 = new IomObjectIliWrapper(raw3);

        ctx.addObject("Example.Topic.Dataset", dataset1);
        ctx.addObject("Example.Topic.Dataset", dataset3);

        assertFalse(ctx.unique(
            List.of("Example.Topic.Dataset"), "identifier", "DS-001"));
    }

    @Test
    void testUniqueAcrossMultipleClasses() {
        IomObject rawMunicipality = new Iom_jObject("Example.Topic.Municipality", "mun-1");
        rawMunicipality.setattrvalue("code", "1234");
        IliObject municipality = new IomObjectIliWrapper(rawMunicipality);

        ctx.addObject("Example.Topic.Dataset", dataset1);
        ctx.addObject("Example.Topic.Municipality", municipality);

        assertTrue(ctx.unique(
            List.of("Example.Topic.Dataset", "Example.Topic.Municipality"),
            "code", "1234"));
    }

    @Test
    void testUniqueAcrossMultipleClassesDetectsDuplicate() {
        IomObject raw3 = new Iom_jObject("Example.Topic.Dataset", "oid-3");
        raw3.setattrvalue("code", "1234");
        IliObject dataset3 = new IomObjectIliWrapper(raw3);

        IomObject rawMunicipality = new Iom_jObject("Example.Topic.Municipality", "mun-1");
        rawMunicipality.setattrvalue("code", "1234");
        IliObject municipality = new IomObjectIliWrapper(rawMunicipality);

        ctx.addObject("Example.Topic.Dataset", dataset3);
        ctx.addObject("Example.Topic.Municipality", municipality);

        assertFalse(ctx.unique(
            List.of("Example.Topic.Dataset", "Example.Topic.Municipality"),
            "code", "1234"));
    }

    @Test
    void testFindAllReturnsMatchingObjects() {
        ctx.addObject("Example.Topic.Dataset", dataset1);
        ctx.addObject("Example.Topic.Dataset", dataset2);

        List<IliObject> result = ctx.findAll("Example.Topic.Dataset",
            obj -> "DS-001".equals(obj.text("identifier")));
        assertEquals(1, result.size());
        assertEquals(dataset1, result.get(0));
    }

    @Test
    void testFindAllReturnsEmptyForUnknownClass() {
        List<IliObject> result = ctx.findAll("Unknown.Class", obj -> true);
        assertTrue(result.isEmpty());
    }

    @Test
    void testMetricsReturnsEmptyMapByDefault() {
        assertTrue(ctx.metrics().isEmpty());
    }
}
