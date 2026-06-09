package ch.interlis.ilivalidatordesktop.validation.groovy.worker;

import ch.interlis.ilivalidatordesktop.core.ValidationMessage;
import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

import java.lang.reflect.Type;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class WorkerProtocol {

    static final String PROTOCOL_VERSION = "1.0";

    private WorkerProtocol() {}

    // --- Message types ---

    public record ValidateRequest(
            String type,
            String protocolVersion,
            String requestId,
            RequestPayload payload
    ) {
        public ValidateRequest {
            type = "validate";
        }

        public ValidateRequest(String requestId, RequestPayload payload) {
            this("validate", PROTOCOL_VERSION, requestId, payload);
        }
    }

    public record RequestPayload(
            List<String> dataFiles,
            List<RuleFileSpec> ruleFiles,
            Map<String, String> settings,
            long timeoutSeconds
    ) {
        public RequestPayload {
            if (dataFiles == null) dataFiles = List.of();
            if (ruleFiles == null) ruleFiles = List.of();
            if (settings == null) settings = Collections.emptyMap();
        }
    }

    public record RuleFileSpec(
            String path,
            boolean enabled
    ) {}

    // --- Worker output messages ---

    public record ProgressEvent(
            String type,
            String requestId,
            String stage,
            String message
    ) {
        public ProgressEvent {
            type = "progress";
        }

        public ProgressEvent(String requestId, String stage, String message) {
            this("progress", requestId, stage, message);
        }
    }

    public record ValidationResultMessage(
            String type,
            String requestId,
            boolean success,
            ResultPayload result
    ) {
        public ValidationResultMessage {
            type = "result";
        }

        public ValidationResultMessage(String requestId, ResultPayload result) {
            this("result", requestId, true, result);
        }
    }

    public record ResultPayload(
            boolean ok,
            String startedAt,
            String finishedAt,
            long durationMillis,
            List<SerializedMessage> messages,
            String rawLog,
            Map<String, String> runMetadata,
            List<SerializedDiagnostic> groovyDiagnostics
    ) {}

    public record SerializedMessage(
            String severity,
            String message,
            String dataSource,
            String objectOrLine,
            String modelElement
    ) {
        static SerializedMessage from(ValidationMessage m) {
            return new SerializedMessage(
                    m.severity().name(),
                    m.message(),
                    m.dataSource(),
                    m.objectOrLine(),
                    m.modelElement()
            );
        }

        ValidationMessage toValidationMessage() {
            return new ValidationMessage(
                    ch.interlis.ilivalidatordesktop.core.Severity.valueOf(severity),
                    message,
                    dataSource,
                    objectOrLine,
                    modelElement
            );
        }
    }

    public record SerializedDiagnostic(
            String severity,
            String code,
            String message,
            String file,
            Integer line,
            Integer column,
            String ruleId
    ) {
        static SerializedDiagnostic from(RuleCompilationResult.Diagnostic d) {
            return new SerializedDiagnostic(
                    d.severity().name(),
                    d.code(),
                    d.message(),
                    d.file().map(Object::toString).orElse(null),
                    d.line().isPresent() ? d.line().getAsInt() : null,
                    d.column().isPresent() ? d.column().getAsInt() : null,
                    d.ruleId().map(Object::toString).orElse(null)
            );
        }

        RuleCompilationResult.Diagnostic toDiagnostic() {
            return new RuleCompilationResult.Diagnostic(
                    RuleCompilationResult.DiagnosticSeverity.valueOf(severity),
                    code,
                    message,
                    file != null ? java.util.Optional.of(java.nio.file.Path.of(file)) : java.util.Optional.empty(),
                    line != null ? java.util.OptionalInt.of(line) : java.util.OptionalInt.empty(),
                    column != null ? java.util.OptionalInt.of(column) : java.util.OptionalInt.empty(),
                    ruleId != null ? java.util.Optional.of(new ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId(ruleId)) : java.util.Optional.empty()
            );
        }
    }

    public record WorkerErrorMessage(
            String type,
            String requestId,
            String message,
            String details,
            String stage
    ) {
        public WorkerErrorMessage {
            type = "error";
        }

        public WorkerErrorMessage(String requestId, String message, String details, String stage) {
            this("error", requestId, message, details, stage);
        }
    }

    // --- Gson instance with adapters ---

    static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(ValidationRunResult.class, new ResultSerializer())
            .registerTypeAdapter(Instant.class, (JsonSerializer<Instant>) (src, type, ctx) ->
                    new JsonPrimitive(src.toString()))
            .registerTypeAdapter(Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) ->
                    Instant.parse(json.getAsString()))
            .registerTypeAdapter(Duration.class, (JsonSerializer<Duration>) (src, type, ctx) ->
                    new JsonPrimitive(src.toMillis()))
            .registerTypeAdapter(Duration.class, (JsonDeserializer<Duration>) (json, type, ctx) ->
                    Duration.ofMillis(json.getAsLong()))
            .create();

    public static String serializeResult(ValidationRunResult result) {
        return GSON.toJson(result, ValidationRunResult.class);
    }

    public static ValidationRunResult deserializeResult(String json) {
        return GSON.fromJson(json, ValidationRunResult.class);
    }

    public static String serializeRequest(ValidateRequest request) {
        return GSON.toJson(request) + "\n";
    }

    public static ValidateRequest deserializeRequest(String json) {
        return GSON.fromJson(json, ValidateRequest.class);
    }

    public static String serializeProgress(ProgressEvent event) {
        return GSON.toJson(event);
    }

    public static String serializeError(WorkerErrorMessage error) {
        return GSON.toJson(error);
    }

    static class ResultSerializer implements JsonSerializer<ValidationRunResult>, JsonDeserializer<ValidationRunResult> {
        @Override
        public JsonElement serialize(ValidationRunResult src, Type typeOfSrc, JsonSerializationContext context) {
            JsonObject obj = new JsonObject();
            obj.addProperty("ok", src.ok());
            obj.addProperty("startedAt", src.startedAt().toString());
            obj.addProperty("finishedAt", src.finishedAt().toString());
            obj.addProperty("durationMillis", src.duration().toMillis());

            List<SerializedMessage> messages = src.messages().stream()
                    .map(SerializedMessage::from)
                    .toList();
            obj.add("messages", context.serialize(messages));

            obj.addProperty("rawLog", src.rawLog());
            obj.add("runMetadata", context.serialize(src.runMetadata()));

            List<SerializedDiagnostic> diags = src.groovyDiagnostics().stream()
                    .map(SerializedDiagnostic::from)
                    .toList();
            obj.add("groovyDiagnostics", context.serialize(diags));

            return obj;
        }

        @Override
        public ValidationRunResult deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                throws JsonParseException {
            JsonObject obj = json.getAsJsonObject();

            boolean ok = obj.get("ok").getAsBoolean();
            Instant startedAt = Instant.parse(obj.get("startedAt").getAsString());
            Instant finishedAt = Instant.parse(obj.get("finishedAt").getAsString());
            Duration duration = Duration.ofMillis(obj.get("durationMillis").getAsLong());

            List<ValidationMessage> messages = new java.util.ArrayList<>();
            if (obj.has("messages") && !obj.get("messages").isJsonNull()) {
                for (JsonElement e : obj.get("messages").getAsJsonArray()) {
                    SerializedMessage sm = context.deserialize(e, SerializedMessage.class);
                    messages.add(sm.toValidationMessage());
                }
            }

            String rawLog = obj.has("rawLog") ? obj.get("rawLog").getAsString() : "";

            Map<String, String> metadata = new java.util.LinkedHashMap<>();
            if (obj.has("runMetadata") && !obj.get("runMetadata").isJsonNull()) {
                JsonObject meta = obj.get("runMetadata").getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : meta.entrySet()) {
                    metadata.put(entry.getKey(), entry.getValue().getAsString());
                }
            }

            List<RuleCompilationResult.Diagnostic> diags = new java.util.ArrayList<>();
            if (obj.has("groovyDiagnostics") && !obj.get("groovyDiagnostics").isJsonNull()) {
                for (JsonElement e : obj.get("groovyDiagnostics").getAsJsonArray()) {
                    SerializedDiagnostic sd = context.deserialize(e, SerializedDiagnostic.class);
                    diags.add(sd.toDiagnostic());
                }
            }

            return new ValidationRunResult(ok, startedAt, finishedAt, duration, messages, rawLog, metadata, diags);
        }
    }
}
