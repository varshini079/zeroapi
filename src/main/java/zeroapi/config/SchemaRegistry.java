package zeroapi.config;

import zeroapi.contract.ContractValidator;
import zeroapi.json.JsonParser;
import zeroapi.json.JsonWriter;
import zeroapi.model.ApiTest;
import zeroapi.model.ContractConfig;
import zeroapi.model.ValidationError;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SchemaRegistry {
    private SchemaRegistry() {
    }

    public static Path projectSchemasDir() {
        return Path.of(System.getProperty("user.dir")).resolve(".zeroapi").resolve("schemas");
    }

    public static Path projectSchemaFile() {
        return projectSchemasDir().resolve("schemas.json");
    }

    public static Path schemaFileForRequest(String requestId) {
        String safeId = requestId == null ? "" : requestId.trim();
        return projectSchemasDir().resolve(safeId + ".json");
    }

    public static boolean hasSchemaForRequest(String requestId) {
        return requestId != null && !requestId.isBlank() && Files.isRegularFile(schemaFileForRequest(requestId));
    }

    public static Map<String, Object> loadSchemaForRequest(String requestId) throws IOException {
        if (requestId == null || requestId.isBlank())
            return null;
        Path schemaFile = schemaFileForRequest(requestId);
        if (!Files.isRegularFile(schemaFile))
            return null;
        return readJsonObjectOrEmpty(schemaFile, "Schema file is empty");
    }

    public static List<ValidationError> validateRequestBodySchema(ApiTest test) throws IOException {
        if (test == null || test.getRequest() == null || test.getRequestId() == null || test.getRequestId().isBlank())
            return List.of();
        Path schemaFile = schemaFileForRequest(test.getRequestId());
        if (!Files.isRegularFile(schemaFile)) {
            System.out.println("[SCHEMA] Not found: " + schemaFile.getFileName());
            System.out.println("[SKIP] Request body validation");
            return List.of();
        }
        Object body = test.getRequest().getBody();
        if (body == null) {
            System.out.println("[SCHEMA] Found: " + schemaFile.getFileName() + ((ApiTest) schemaFile).getRequestId());
            System.out.println("[SKIP] Request body validation");
            return List.of();
        }
        Map<String, Object> schema = loadSchemaForRequest(test.getRequestId());
        if (schema == null || schema.isEmpty()) {
            System.out.println("[SCHEMA] Found: " + schemaFile.getFileName());
            System.out.println("[SKIP] Request body validation");
            return List.of();
        }
        System.out.println("[SCHEMA] Found: schemas/" + test.getRequestId() + ".json");
        List<ValidationError> errors = ContractValidator.validateSchema(body, schema, "request.body");
        if (errors.isEmpty()) {
            System.out.println("[PASS] Request body validation");
            return List.of();
        }
        System.out.println("[FAIL] Request body validation");
        for (ValidationError error : errors) {
            System.out.println(error.getMessage());
            if (error.getExpected() != null || error.getActual() != null) {
                System.out.println("Expected: " + error.getExpected());
                System.out.println("Actual: " + error.getActual());
            }
        }
        return errors;
    }

    public static void addSchemaFile(Path inputFile) throws IOException {
        addSchemaFile(inputFile, null);
    }

    public static void addSchemaFile(Path inputFile, String requestId) throws IOException {
        Path source = inputFile.toAbsolutePath().normalize();
        if (!Files.isRegularFile(source))
            throw new IOException("Schema file not found: " + source);
        if (requestId != null && !requestId.isBlank()) {
            Path target = schemaFileForRequest(requestId);
            if (Files.isRegularFile(target))
                throw new IOException("Schema already exists for request: " + requestId + "\n\nschemas/" + requestId + ".json");
            Map<String, Object> schema = readJsonObjectOrEmpty(source, "Schema file is empty");
            saveSchemaFile(target, schema);
            return;
        }
        Map<String, Object> incoming = readJsonObjectOrEmpty(source, "Schema file is empty");
        Path targetDir = projectSchemasDir();
        Files.createDirectories(targetDir);
        Path target = targetDir.resolve("schemas.json");
        Map<String, Object> existing = load();
        existing.putAll(incoming);
        Files.writeString(target, JsonWriter.pretty(existing));
        System.out.println("Registered schema file: " + target);
    }

    public static void saveSchemaFile(Path targetFile, Map<String, Object> schema) throws IOException {
        if (schema == null || schema.isEmpty())
            throw new IllegalArgumentException("Schema is empty");
        Path dir = targetFile.getParent();
        if (dir != null)
            Files.createDirectories(dir);
        Files.writeString(targetFile, JsonWriter.pretty(schema));
    }

    public static Map<String, Object> load() throws IOException {
        Path p = projectSchemaFile();
        if (!Files.isRegularFile(p))
            return new LinkedHashMap<>();
        return readJsonObjectOrEmpty(p, "Registry file is empty");
    }

    public static Map<String, Object> readJsonObjectOrEmpty(Path jsonFile, String emptyMessage) throws IOException {
        String text = Files.readString(jsonFile);
        if (text == null || text.isBlank())
            throw new IOException(emptyMessage + ": " + jsonFile);
        Object parsed = JsonParser.parse(text);
        if (!(parsed instanceof Map<?, ?> map))
            throw new IOException("Unsupported schema format: " + jsonFile + ". Expected a JSON object.");
        Map<String, Object> result = cast(map);
        ensureSchemaShape(result, jsonFile);
        return result;
    }

    public static void save(Map<String, Object> registry) throws IOException {
        Path dir = projectSchemasDir();
        Files.createDirectories(dir);
        Files.writeString(projectSchemaFile(), JsonWriter.pretty(registry));
    }

    public static void applyToTests(List<ApiTest> tests) throws IOException {
        Map<String, Object> registry = load();
        if (registry.isEmpty())
            return;
        for (ApiTest test : tests) {
            if (test == null || test.getRequestId() == null || test.getRequestId().isBlank())
                continue;
            if (hasSchemaForRequest(test.getRequestId()))
                continue;
            Object entry = registry.get(test.getRequestId());
            if (!(entry instanceof Map<?, ?> candidate))
                continue;
            Map<String, Object> schemaEntry = cast(candidate);
            ContractConfig config = test.getContract();
            if (config.getRequestSchema() == null && schemaEntry.get("requestSchema") instanceof Map<?, ?> requestSchema)
                config.setRequestSchema(cast(requestSchema));
            if (config.getResponseSchema() == null && schemaEntry.get("responseSchema") instanceof Map<?, ?> responseSchema)
                config.setResponseSchema(cast(responseSchema));
            if (config.getResponseSchema() == null && isSchemaLike(schemaEntry))
                config.setResponseSchema(schemaEntry);
            if (config.getRequestSchema() == null && config.getResponseSchema() != null && !schemaEntry.containsKey("requestSchema"))
                config.setRequestSchema(config.getResponseSchema());
            if (schemaEntry.containsKey("expectedStatus") && config.getExpectedStatuses().isEmpty()) {
                Object status = schemaEntry.get("expectedStatus");
                if (status instanceof Number n)
                    config.setExpectedStatus(n.intValue());
            }
            if (schemaEntry.containsKey("expectedStatuses") && config.getExpectedStatuses().isEmpty()) {
                Object statusList = schemaEntry.get("expectedStatuses");
                if (statusList instanceof Iterable<?> list) {
                    List<Integer> statuses = new ArrayList<>();
                    for (Object item : list)
                        if (item instanceof Number n)
                            statuses.add(n.intValue());
                    if (!statuses.isEmpty())
                        config.setExpectedStatuses(statuses);
                }
            }
        }
    }

    public static Map<String, Object> getSchemaForRequest(String requestId) throws IOException {
        if (requestId == null || requestId.isBlank())
            return null;
        Map<String, Object> registry = load();
        Object entry = registry.get(requestId);
        if (entry instanceof Map<?, ?> map) {
            Map<String, Object> schemaEntry = cast(map);
            if (isSchemaLike(schemaEntry))
                return schemaEntry;
            if (schemaEntry.containsKey("responseSchema") && schemaEntry.get("responseSchema") instanceof Map<?, ?> response)
                return cast(response);
            if (schemaEntry.containsKey("requestSchema") && schemaEntry.get("requestSchema") instanceof Map<?, ?> request)
                return cast(request);
        }
        return null;
    }

    public static void saveSchemaForRequest(String requestId, Map<String, Object> schema) throws IOException {
        if (requestId == null || requestId.isBlank())
            throw new IllegalArgumentException("Request ID is required");
        if (schema == null || schema.isEmpty())
            throw new IllegalArgumentException("Schema is empty for request: " + requestId);
        Path target = schemaFileForRequest(requestId);
        if (Files.isRegularFile(target))
            throw new IOException("Schema already exists for request: " + requestId + "\n\nschemas/" + requestId + ".json");
        saveSchemaFile(target, schema);
    }

    public static boolean removeSchemaForRequest(String requestId) throws IOException {
        if (requestId == null || requestId.isBlank())
            return false;
        Path schemaFile = schemaFileForRequest(requestId);
        if (!Files.isRegularFile(schemaFile))
            return false;
        Files.delete(schemaFile);
        return true;
    }

    public static Map<String, Object> cast(Map<?, ?> map) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : map.entrySet())
            out.put(String.valueOf(e.getKey()), e.getValue());
        return out;
    }

    public static void ensureSchemaShape(Map<String, Object> schema, Path jsonFile) throws IOException {
        if (schema == null || schema.isEmpty())
            throw new IOException("Schema file is empty: " + jsonFile);
        boolean supported = schema.containsKey("type")
                || schema.containsKey("properties")
                || schema.containsKey("items")
                || schema.containsKey("required")
                || schema.containsKey("enum")
                || schema.containsKey("allOf")
                || schema.containsKey("anyOf")
                || schema.containsKey("oneOf")
                || schema.containsKey("$schema");
        if (!supported)
            throw new IOException("Unsupported schema format: " + jsonFile + ". Expected a JSON Schema object.");
    }

    private static boolean isSchemaLike(Map<?, ?> schemaEntry) {
        return schemaEntry.containsKey("type") || schemaEntry.containsKey("properties") || schemaEntry.containsKey("items")
                || schemaEntry.containsKey("required") || schemaEntry.containsKey("enum");
    }
}
