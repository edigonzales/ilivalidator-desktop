package ch.interlis.ilivalidatordesktop.validation.groovy.worker;

import ch.interlis.ilivalidatordesktop.core.Severity;
import ch.interlis.ilivalidatordesktop.core.ValidationMessage;
import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkerProtocolTest {

    @Test
    void serializeAndDeserializeResult() {
        Instant now = Instant.now();
        List<ValidationMessage> messages = List.of(
                new ValidationMessage(Severity.ERROR, "Der Titel fehlt.", "data.xtf", "obj1", "Model.Topic.Class"),
                new ValidationMessage(Severity.WARNING, "Unbekannte Eigenschaft.", "data.xtf", "obj2", null)
        );

        List<RuleCompilationResult.Diagnostic> diagnostics = List.of(
                new RuleCompilationResult.Diagnostic(
                        RuleCompilationResult.DiagnosticSeverity.WARNING,
                        "DSL-001",
                        "Unbekannte Methode 'checkx'",
                        Optional.of(java.nio.file.Path.of("/tmp/test.groovy")),
                        OptionalInt.of(42),
                        OptionalInt.of(5),
                        Optional.empty()
                )
        );

        ValidationRunResult original = new ValidationRunResult(
                true, now, now.plusSeconds(5), Duration.ofSeconds(5),
                messages, "raw log text",
                Map.of("files", "data.xtf", "result", "OK", "duration", "5.0 s"),
                diagnostics
        );

        String json = WorkerProtocol.serializeResult(original);
        assertNotNull(json);
        assertTrue(json.contains("\"ok\":true"));
        assertTrue(json.contains("Der Titel fehlt."));
        assertTrue(json.contains("raw log text"));

        ValidationRunResult deserialized = WorkerProtocol.deserializeResult(json);
        assertNotNull(deserialized);
        assertEquals(original.ok(), deserialized.ok());
        assertEquals(original.messages().size(), deserialized.messages().size());
        assertEquals(original.messages().get(0).message(), deserialized.messages().get(0).message());
        assertEquals(original.messages().get(0).severity(), deserialized.messages().get(0).severity());
        assertEquals(original.rawLog(), deserialized.rawLog());
        assertEquals(original.runMetadata().size(), deserialized.runMetadata().size());
        assertEquals(original.groovyDiagnostics().size(), deserialized.groovyDiagnostics().size());
        assertEquals(original.groovyDiagnostics().get(0).code(),
                deserialized.groovyDiagnostics().get(0).code());
    }

    @Test
    void serializeAndDeserializeResultWithoutDiagnostics() {
        Instant now = Instant.now();
        ValidationRunResult original = new ValidationRunResult(
                false, now, now.plusSeconds(2), Duration.ofSeconds(2),
                List.of(), "",
                Map.of("status", "FAILED"),
                List.of()
        );

        String json = WorkerProtocol.serializeResult(original);
        ValidationRunResult deserialized = WorkerProtocol.deserializeResult(json);

        assertEquals(original.ok(), deserialized.ok());
        assertTrue(deserialized.groovyDiagnostics().isEmpty());
        assertEquals(0, deserialized.messages().size());
    }

    @Test
    void serializeRequest() {
        List<WorkerProtocol.RuleFileSpec> ruleFiles = List.of(
                new WorkerProtocol.RuleFileSpec("/tmp/rules.groovy", true)
        );

        WorkerProtocol.RequestPayload payload = new WorkerProtocol.RequestPayload(
                List.of("/tmp/data.xtf"),
                ruleFiles,
                Map.of("org.interlis2.validator.modelNames", "MyModel"),
                300
        );

        WorkerProtocol.ValidateRequest request = new WorkerProtocol.ValidateRequest("test-123", payload);

        String json = WorkerProtocol.serializeRequest(request);
        assertNotNull(json);
        assertTrue(json.contains("\"type\":\"validate\""));
        assertTrue(json.contains("\"requestId\":\"test-123\""));
        assertTrue(json.contains("\"protocolVersion\":\"1.0\""));

        WorkerProtocol.ValidateRequest deserialized = WorkerProtocol.deserializeRequest(json.trim());
        assertNotNull(deserialized);
        assertEquals("test-123", deserialized.requestId());
        assertEquals("1.0", deserialized.protocolVersion());
        assertEquals(1, deserialized.payload().ruleFiles().size());
        assertEquals("/tmp/rules.groovy", deserialized.payload().ruleFiles().get(0).path());
    }

    @Test
    void progressEventSerialization() {
        WorkerProtocol.ProgressEvent event = new WorkerProtocol.ProgressEvent(
                "req-1", "compiling_groovy", "Kompiliere 2 Regeldateien");

        String json = WorkerProtocol.serializeProgress(event);
        assertTrue(json.contains("\"type\":\"progress\""));
        assertTrue(json.contains("\"stage\":\"compiling_groovy\""));
    }

    @Test
    void errorMessageSerialization() {
        WorkerProtocol.WorkerErrorMessage error = new WorkerProtocol.WorkerErrorMessage(
                "req-1", "Worker crashed", "OutOfMemoryError: Java heap space", "validating");

        String json = WorkerProtocol.serializeError(error);
        assertTrue(json.contains("\"type\":\"error\""));
        assertTrue(json.contains("OutOfMemoryError"));
    }
}
