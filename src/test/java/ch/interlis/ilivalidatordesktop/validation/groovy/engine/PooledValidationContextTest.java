package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.iom_j.Iom_jObject;
import ch.interlis.iox_j.validator.ObjectPool;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PooledValidationContextTest {

    @Test
    void testCreateEmptyPool() {
        ObjectPool pool = ObjectPoolTestHelper.createEmptyPool();
        assertNotNull(pool);
        assertNotNull(pool.getDataBids());
        assertTrue(pool.getDataBids().isEmpty());
    }

    @Test
    void testCreatePopulatedPool() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("identifier", "DS-001");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1);
        assertNotNull(pool);
        assertEquals(1, pool.getDataBids().size());
        assertEquals(1, pool.getObjectsOfBasketId("bid1").size());
    }

    @Test
    void testUniqueReturnsTrueForUniqueValue() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("identifier", "DS-001");

        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        ds2.setattrvalue("identifier", "DS-002");

        Iom_jObject ds3 = new Iom_jObject("Catalog.Topic.Dataset", "ds-3");
        ds3.setattrvalue("identifier", "DS-003");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, ds2, ds3);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        assertTrue(ctx.unique(
            List.of("Catalog.Topic.Dataset"), "identifier", "DS-001"));
        assertTrue(ctx.unique(
            List.of("Catalog.Topic.Dataset"), "identifier", "DS-002"));
        assertTrue(ctx.unique(
            List.of("Catalog.Topic.Dataset"), "identifier", "DS-003"));
    }

    @Test
    void testUniqueReturnsFalseForDuplicateValue() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("identifier", "DS-001");

        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        ds2.setattrvalue("identifier", "DS-001");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, ds2);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        assertFalse(ctx.unique(
            List.of("Catalog.Topic.Dataset"), "identifier", "DS-001"));
    }

    @Test
    void testUniqueReturnsTrueForNullValue() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("identifier", "DS-001");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        assertTrue(ctx.unique(
            List.of("Catalog.Topic.Dataset"), "identifier", null));
    }

    @Test
    void testUniqueReturnsTrueForNonExistentValue() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("identifier", "DS-001");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        assertTrue(ctx.unique(
            List.of("Catalog.Topic.Dataset"), "identifier", "DS-999"));
    }

    @Test
    void testUniqueAcrossMultipleClasses() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("identifier", "RES-001");

        Iom_jObject series1 = new Iom_jObject("Catalog.Topic.DatasetSeries", "series-1");
        series1.setattrvalue("identifier", "RES-001");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, series1);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset", "Catalog.Topic.DatasetSeries"));

        assertFalse(ctx.unique(
            List.of("Catalog.Topic.Dataset", "Catalog.Topic.DatasetSeries"),
            "identifier", "RES-001"));
    }

    @Test
    void testObjectsReturnsAllAddedObjects() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        Iom_jObject ds3 = new Iom_jObject("Catalog.Topic.Dataset", "ds-3");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, ds2, ds3);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        List<IliObject> objs = new java.util.ArrayList<>();
        ctx.objects("Catalog.Topic.Dataset").forEach(objs::add);
        assertEquals(3, objs.size());
    }

    @Test
    void testCount() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, ds2);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        assertEquals(2, ctx.count("Catalog.Topic.Dataset"));
        assertEquals(0, ctx.count("Unknown.Class"));
    }

    @Test
    void testTotalObjects() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        Iom_jObject ds3 = new Iom_jObject("Catalog.Topic.Dataset", "ds-3");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, ds2, ds3);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        assertEquals(3, ctx.totalObjects());
        assertEquals(1, ctx.indexedClasses());
    }

    @Test
    void testFindAll() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("identifier", "DS-001");

        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        ds2.setattrvalue("identifier", "DS-001");

        Iom_jObject ds3 = new Iom_jObject("Catalog.Topic.Dataset", "ds-3");
        ds3.setattrvalue("identifier", "DS-003");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, ds2, ds3);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        List<IliObject> result = ctx.findAll("Catalog.Topic.Dataset",
            obj -> "DS-001".equals(obj.text("identifier")));
        assertEquals(2, result.size());
    }

    @Test
    void testExistsWithIndex() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("identifier", "DS-001");

        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        ds2.setattrvalue("identifier", "DS-002");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, ds2);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        assertTrue(ctx.exists("Catalog.Topic.Dataset", "identifier", "DS-001"));
        assertFalse(ctx.exists("Catalog.Topic.Dataset", "identifier", "DS-999"));
    }

    @Test
    void testMetricsAfterQueries() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("identifier", "DS-001");

        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        ds2.setattrvalue("identifier", "DS-002");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, ds2);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        ctx.unique(List.of("Catalog.Topic.Dataset"), "identifier", "DS-001");

        java.util.Map<String, Object> results = ctx.metrics();
        assertTrue(results.containsKey("totalObjects"));
        assertTrue((Integer) results.get("totalObjects") > 0);
        assertTrue(results.containsKey("indexedClasses"));
        assertTrue(results.containsKey("queryCount"));
    }

    @Test
    void testCloseReleasesResources() {
        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");

        ObjectPool pool = ObjectPoolTestHelper.createPopulatedPool("bid1", ds1, ds2);
        PooledValidationContext ctx = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));

        assertEquals(2, ctx.count("Catalog.Topic.Dataset"));

        ctx.close();

        PooledValidationContext ctx2 = new PooledValidationContext(
            pool, Set.of("Catalog.Topic.Dataset"));
        assertEquals(2, ctx2.count("Catalog.Topic.Dataset"));
    }
}
