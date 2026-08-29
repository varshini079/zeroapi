package zeroapi.cli;

import zeroapi.config.CollectionLoader;
import zeroapi.config.SchemaRegistry;
import zeroapi.contract.SchemaGenerator;
import zeroapi.json.JsonParser;
import zeroapi.json.JsonWriter;
import zeroapi.model.ApiTest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class SchemaCommand {
    public int execute(String[] args) {
        if (args.length < 2) {
            usage();
            return 2;
        }
        try {
            switch (args[1]) {
                case "add" -> {
                    return addSchema(args);
                }
                case "generate" -> {
                    return generateSchema(args);
                }
                default -> {
                    return generateFromTestFile(args[1]);
                }
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            return 2;
        }
    }

    private int addSchema(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: zeroapi schema add <schemas.json>");
            return 2;
        }
        SchemaRegistry.addSchemaFile(Path.of(args[2]));
        return 0;
    }

    private int generateSchema(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: zeroapi schema generate <collection.zero> --request REQUEST-ID [--expected expected.json]");
            return 2;
        }
        Map<String, String> options = CommandParser.options(args, 3);
        String requestId = options.get("request");
        String expectedPath = options.get("expected");
        if (requestId == null || requestId.isBlank()) {
            System.err.println("Missing --request REQUEST-ID");
            return 2;
        }

        Path collectionPath = Path.of(args[2]);
        List<ApiTest> tests = CollectionLoader.load(collectionPath);
        ApiTest selected = tests.stream()
                .filter(t -> requestId.equalsIgnoreCase(t.getRequestId()) || requestId.equalsIgnoreCase(t.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Request ID not found: " + requestId));
        if (selected.getRequestId() == null || selected.getRequestId().isBlank())
            selected.setRequestId(requestId);

        Object source = null;
        if (expectedPath != null && !expectedPath.isBlank()) {
            source = JsonParser.parse(Files.readString(Path.of(expectedPath)));
        } else if (selected.getRequest() != null) {
            source = selected.getRequest().getBody();
        }
        if (source == null) {
            throw new IllegalArgumentException("No request body or expected payload found for request: " + requestId);
        }

        Map<String, Object> existing = SchemaRegistry.getSchemaForRequest(requestId);
        if (existing != null) {
            System.out.println("Existing schema for request '" + requestId + "':");
            System.out.println(JsonWriter.pretty(existing));
            return 0;
        }

        Map<String, Object> inferred = SchemaGenerator.generate(source);
        SchemaRegistry.saveSchemaForRequest(requestId, inferred);
        String fileName = requestId + ".json";
        Path schemaDir = SchemaRegistry.projectSchemasDir();
        Files.createDirectories(schemaDir);
        Path schemaFile = schemaDir.resolve(fileName);
        Files.writeString(schemaFile, JsonWriter.pretty(inferred));
        System.out.println("Saved schema for request '" + requestId + "': " + schemaFile);
        System.out.println(JsonWriter.pretty(inferred));
        return 0;
    }

    private int generateFromTestFile(String testFile) throws IOException {
        var t = zeroapi.config.TestFileLoader.load(testFile);
        Object body = t.getRequest() == null ? null : t.getRequest().getBody();
        if (body == null) {
            throw new IllegalArgumentException("No request body found in " + testFile);
        }
        String requestId = t.getRequestId();
        if (requestId != null && !requestId.isBlank()) {
            Map<String, Object> existing = SchemaRegistry.getSchemaForRequest(requestId);
            if (existing != null) {
                System.out.println("Existing schema for request '" + requestId + "':");
                System.out.println(JsonWriter.pretty(existing));
                return 0;
            }
        }

        Map<String, Object> schema = SchemaGenerator.generate(body);
        if (requestId != null && !requestId.isBlank()) {
            SchemaRegistry.saveSchemaForRequest(requestId, schema);
            String fileName = requestId + ".json";
            Path schemaDir = SchemaRegistry.projectSchemasDir();
            Files.createDirectories(schemaDir);
            Path schemaFile = schemaDir.resolve(fileName);
            Files.writeString(schemaFile, JsonWriter.pretty(schema));
            System.out.println("Saved schema for request '" + requestId + "': " + schemaFile);
        }
        System.out.println(JsonWriter.pretty(schema));
        return 0;
    }

    private static void usage() {
        System.out.println(
                "zeroapi schema commands\n"
                        + "  zeroapi schema <test-file>\n"
                        + "  zeroapi schema add <schemas.json>\n"
                        + "  zeroapi schema generate <collection.zero> --request REQUEST-ID [--expected expected.json]");
    }
}
