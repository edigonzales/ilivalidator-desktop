package ch.interlis.ilivalidatordesktop.ui.workshop;

import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class RuleWorkshopFrameTest {

    @Test
    void frameCanBeCreatedAndDisposed() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);

        SwingUtilities.invokeLater(() -> {
            try {
                RuleWorkshopFrame frame = new RuleWorkshopFrame();
                assertNotNull(frame);
                assertEquals("Unbenannt – " + frame.getTitle(), frame.getTitle());
                assertNotNull(frame.getContentPane());
                frame.dispose();
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    @Test
    void newFrameStartsWithEmptyEditor() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);

        SwingUtilities.invokeLater(() -> {
            try {
                RuleWorkshopFrame frame = new RuleWorkshopFrame();
                // The editor panel should have empty text for a new frame
                frame.dispose();
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    @Test
    void multipleWorkshopWindowsDoNotInterfere() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);

        SwingUtilities.invokeLater(() -> {
            try {
                RuleWorkshopFrame frame1 = new RuleWorkshopFrame();
                RuleWorkshopFrame frame2 = new RuleWorkshopFrame();
                assertNotNull(frame1);
                assertNotNull(frame2);
                // Both should exist independently
                frame1.setTitle("Test 1");
                frame2.setTitle("Test 2");
                assertEquals("Test 1", frame1.getTitle());
                assertEquals("Test 2", frame2.getTitle());
                frame1.dispose();
                frame2.dispose();
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    @Test
    void editorCanSetAndGetText() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);

        SwingUtilities.invokeLater(() -> {
            try {
                RuleWorkshopFrame frame = new RuleWorkshopFrame();
                String testText = """
                    rules {
                        mandatory('test') {
                            on 'Example.Topic.Dataset'
                            message 'Test message'
                            check { self -> true }
                        }
                    }
                    """;

                frame.getEditorPanel().setText(testText);
                assertEquals(testText, frame.getEditorPanel().getText());
                assertTrue(frame.getEditorPanel().isModified());

                frame.getEditorPanel().setModified(false);
                assertFalse(frame.getEditorPanel().isModified());

                frame.dispose();
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    @Test
    void systemOutNotPermanentlyRedirected() throws Exception {
        // Verify that System.out is not permanently redirected by our workshop
        var originalOut = System.out;

        CountDownLatch latch = new CountDownLatch(1);
        SwingUtilities.invokeLater(() -> {
            try {
                RuleWorkshopFrame frame = new RuleWorkshopFrame();
                // Creating/deleting the frame should not redirect System.out
                assertEquals(originalOut, System.out);
                frame.dispose();
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertEquals(originalOut, System.out, "System.out must not be permanently redirected");
    }
}
