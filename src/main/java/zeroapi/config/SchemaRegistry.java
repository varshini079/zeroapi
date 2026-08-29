package zeroapi.config;

import zeroapi.json.JsonParser;
import zeroapi.json.JsonWriter;
import zeroapi.model.ApiTest;
import zeroapi.model.ContractConfig;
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
        return Path.of(System.getProperty("user.dir")).resolve("schemas");
    }

    public static Path projectSchemaFile() {
        return projectSchemasDir().resolve("schemas.json");
    }

    public static void addSchemaFile(Path inputFile) throws IOException {
        Path source = inputFile.toAbsolutePath().normalize();
        if (!Files.isRegularFile(source))
            throw new IOException("Schema file not found: " + source);
        Path targetDir = projectSchemasDir();
        Files.createDirectories(targetDir);
        Path target = targetDir.resolve("schemas.json");
        Map<String, Object> existing = load();
        Map<String, Object> incoming = readJsonObjectOrEmpty(source, "Schema file is empty");
        existing.putAll(incoming);
        Files.writeString(target, JsonWriter.pretty(existing));
        System.out.println("Registered schema file: " + target);
    }

    public static Map<String, Object> load() throws IOException {
        Path p = projectSchemaFile();
        if (!Files.isRegularFile(p))
            return new LinkedHashMap<>();
        return readJsonObjectOrEmpty(p, "Registry file is empty");
    }

    private static Map<String, Object> readJsonObjectOrEmpty(Path jsonFile, String emptyMessage) throws IOException {
        String text = Files.readString(jsonFile);
        if (text == null || text.isBlank())
            throw new IOException(emptyMessage + ": " + jsonFile);
        return JsonParser.parseObject(text);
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
            throw new IllegalArgumentException("REQUEST-ID is required");
        if (schema == null || schema.isEmpty())
            throw new IllegalArgumentException("Schema is empty for request: " + requestId);

        Map<String, Object> registry = load();
        Map<String, Object> entry = new LinkedHashMap<>();
        if (isSchemaLike(schema)) {
            entry.putAll(schema);
        } else if (schema.containsKey("requestSchema") || schema.containsKey("responseSchema")) {
            entry.putAll(schema);
        } else {
            entry.put("responseSchema", schema);
        }
        registry.put(requestId, entry);
        save(registry);
    }

    private static Map<String, Object> cast(Map<?, ?> map) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : map.entrySet())
            out.put(String.valueOf(e.getKey()), e.getValue());
        return out;
    }

    private static boolean isSchemaLike(Map<?, ?> schemaEntry) {
        return schemaEntry.containsKey("type") || schemaEntry.containsKey("properties") || schemaEntry.containsKey("items")
                || schemaEntry.containsKey("required") || schemaEntry.containsKey("enum");
    }
}
