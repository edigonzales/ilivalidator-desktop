package ch.interlis.ilivalidatordesktop.validation.groovy.worker;

import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkerProcessManagerTest {

    @Test
    void computeDefaultHeapWhenEnoughRam() {
        int systemRam = WorkerProcessManager.getSystemRamMb();
        if (systemRam >= 2048) {
            assertEquals(2048, WorkerProcessManager.computeDefaultHeapMb());
        }
    }

    @Test
    void computeDefaultHeapReturnsAtLeast256() {
        int heap = WorkerProcessManager.computeDefaultHeapMb();
        assertTrue(heap >= 256, "Heap should be at least 256 MB, got: " + heap);
    }

    @Test
    void computeDefaultHeapReturnsAtMost2048() {
        int heap = WorkerProcessManager.computeDefaultHeapMb();
        assertTrue(heap <= 2048, "Heap should be at most 2048 MB, got: " + heap);
    }

    @Test
    void gcFromIndex() {
        assertEquals(WorkerProcessManager.Gc.G1GC, WorkerProcessManager.gcFromIndex(0));
        assertEquals(WorkerProcessManager.Gc.ZGC, WorkerProcessManager.gcFromIndex(1));
        assertEquals(WorkerProcessManager.Gc.PARALLEL, WorkerProcessManager.gcFromIndex(2));
        assertEquals(WorkerProcessManager.Gc.SERIAL, WorkerProcessManager.gcFromIndex(3));
        assertEquals(WorkerProcessManager.Gc.G1GC, WorkerProcessManager.gcFromIndex(-1));
        assertEquals(WorkerProcessManager.Gc.G1GC, WorkerProcessManager.gcFromIndex(99));
    }

    @Test
    void gcIndexFrom() {
        assertEquals(0, WorkerProcessManager.gcIndexFrom(WorkerProcessManager.Gc.G1GC));
        assertEquals(1, WorkerProcessManager.gcIndexFrom(WorkerProcessManager.Gc.ZGC));
        assertEquals(2, WorkerProcessManager.gcIndexFrom(WorkerProcessManager.Gc.PARALLEL));
        assertEquals(3, WorkerProcessManager.gcIndexFrom(WorkerProcessManager.Gc.SERIAL));
    }

    @Test
    void gcLabels() {
        List<String> labels = WorkerProcessManager.availableGcLabels();
        assertEquals(4, labels.size());
        assertTrue(labels.get(0).contains("G1"));
        assertTrue(labels.get(1).contains("Z"));
        assertTrue(labels.get(2).contains("Parallel"));
        assertTrue(labels.get(3).contains("Serial"));
    }

    @Test
    void resolveJavaExecutable() {
        String java = WorkerProcessManager.Builder.resolveJavaExecutable();
        assertNotNull(java);
        assertTrue(java.endsWith("java") || java.endsWith("java.exe"),
                "Expected java executable, got: " + java);
    }

    @Test
    void buildCommandContainsExpectedArgs() {
        List<String> command = createTestBuilder().buildCommand();

        assertTrue(command.contains("-Xmx512m"), "Expected -Xmx512m, got: " + command);
        assertTrue(command.contains("-Xms64m"), "Expected -Xms64m, got: " + command);
        assertTrue(command.contains(WorkerMain.class.getName()),
                "Expected worker main class, got: " + command);
        assertTrue(command.contains("-cp"), "Expected classpath flag, got: " + command);
        assertTrue(command.contains("--enable-native-access=ALL-UNNAMED"),
                "Expected native access, got: " + command);
    }

    @Test
    void buildCommandWithZgc() {
        WorkerProcessManager.Builder builder = new WorkerProcessManager.Builder()
                .javaExecutable("/usr/bin/java")
                .heapMb(1024)
                .gc(WorkerProcessManager.Gc.ZGC);

        List<String> command = builder.buildCommand();
        assertTrue(command.contains("-XX:+UseZGC"), "Expected ZGC flag, got: " + command);
        assertTrue(command.contains("-Xmx1024m"));
    }

    @Test
    void buildCommandWithSerialGc() {
        WorkerProcessManager.Builder builder = new WorkerProcessManager.Builder()
                .javaExecutable("/usr/bin/java")
                .heapMb(256)
                .gc(WorkerProcessManager.Gc.SERIAL);

        List<String> command = builder.buildCommand();
        assertTrue(command.contains("-XX:+UseSerialGC"), "Expected SerialGC flag, got: " + command);
    }

    @Test
    void getSystemRamMbReturnsPositiveOrZero() {
        int ram = WorkerProcessManager.getSystemRamMb();
        assertTrue(ram >= 0, "System RAM should be >= 0, got: " + ram);
    }

    @Test
    void appPreferencesWorkerDefaults() {
        assertEquals(false, AppPreferences.isGroovyInProcess());
        assertEquals(0, AppPreferences.getWorkerHeapMb());
        assertEquals("G1GC", AppPreferences.getWorkerGc());
    }

    private static WorkerProcessManager.Builder createTestBuilder() {
        return new WorkerProcessManager.Builder()
                .javaExecutable("/usr/bin/java")
                .heapMb(512)
                .gc(WorkerProcessManager.Gc.G1GC)
                .addDataFile("/tmp/test.xtf")
                .addRuleFile("/tmp/rules.groovy", true)
                .addSetting("org.interlis2.validator.modelNames", "TestModel")
                .timeoutSeconds(120);
    }
}
