package ch.interlis.ilivalidatordesktop.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ProcessRunner}.
 */
class ProcessRunnerTest {

    @Test
    void resultRecordWorks() {
        ProcessRunner.Result r = new ProcessRunner.Result(0, "stdout", "stderr");
        assertTrue(r.isSuccess());
        assertEquals("stdout", r.output());
        assertNotNull(r.combined());
        assertTrue(r.combined().contains("stdout"));
    }

    @Test
    void nonZeroExitIsNotSuccess() {
        ProcessRunner.Result r = new ProcessRunner.Result(1, "", "error");
        assertFalse(r.isSuccess());
    }
}
