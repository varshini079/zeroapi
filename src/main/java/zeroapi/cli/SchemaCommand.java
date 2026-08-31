package zeroapi.cli;

import zeroapi.config.CollectionLoader;
import zeroapi.config.SchemaRegistry;
import zeroapi.contract.ContractValidator;
import zeroapi.contract.SchemaGenerator;
import zeroapi.json.JsonParser;
import zeroapi.json.JsonWriter;
import zeroapi.model.ApiTest;
import zeroapi.model.ValidationError;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SchemaCommand {
    public int execute(String[] args) {
        if (args.length < 2) {
            usage();
            return ExitCodes.CLI_USAGE_ERROR;
        }
        try {
            switch (args[1]) {
                case "add" -> {
                    return addSchema(args);
                }
                case "generate" -> {
                    return generateSchema(args);
                }
                case "validate" -> {
                    return validateSchema(args);
                }
                case "remove" -> {
                    return removeSchema(args);
                }
                default -> {
                    return generateFromTestFile(args[1]);
                }
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            return ExitCodes.CONFIGURATION_OR_PARSER_ERROR;
        }
    }

    private int addSchema(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: zeroapi schema add <schema-file> [--request REQUEST-ID]");
            return ExitCodes.CLI_USAGE_ERROR;
        }
        Map<String, String> options = CommandParser.options(args, 3);
        String requestId = options.get("request");
        Path source = Path.of(args[2]);
        if (requestId != null && !requestId.isBlank()) {
            if (!Files.isRegularFile(source))
                throw new IOException("Schema file not found: " + source.toAbsolutePath().normalize());
            Path target = SchemaRegistry.schemaFileForRequest(requestId);
            if (Files.isRegularFile(target)) {
                System.err.println("Error: Schema already exists for request: " + requestId);
                System.err.println();
                System.err.println(".zeroapi/schemas/" + requestId + ".json");
                return ExitCodes.CONFIGURATION_OR_PARSER_ERROR;
            }
            Map<String, Object> schema = SchemaRegistry.readJsonObjectOrEmpty(source, "Schema file is empty");
            SchemaRegistry.saveSchemaFile(target, schema);
            System.out.println("[IMPORTED] " + requestId + " -> .zeroapi/schemas/" + requestId + ".json");
            return ExitCodes.SUCCESS;
        }
        if (!Files.isRegularFile(source))
            throw new IOException("Schema file not found: " + source.toAbsolutePath().normalize());
        Object parsed = JsonParser.parse(Files.readString(source));
        if (!(parsed instanceof Map<?, ?> wrapper))
            throw new IllegalArgumentException("Expected a top-level object keyed by request ID in: " + source);
        int imported = 0;
        int skipped = 0;
        for (Map.Entry<?, ?> entry : wrapper.entrySet()) {
            Object value = entry.getValue();
            if (!(value instanceof Map<?, ?> schemaMap)) {
                skipped++;
                System.out.println("[SKIPPED]  " + entry.getKey() + " -> not a schema object");
                continue;
            }
            String requestKey = String.valueOf(entry.getKey());
            Path target = SchemaRegistry.schemaFileForRequest(requestKey);
            if (Files.isRegularFile(target)) {
                skipped++;
                System.out.println("[SKIPPED]  " + requestKey + " -> schema already exists");
                continue;
            }
            SchemaRegistry.saveSchemaFile(target, SchemaRegistry.cast((Map<?, ?>) schemaMap));
            imported++;
            System.out.println("[IMPORTED] " + requestKey + " -> .zeroapi/schemas/" + requestKey + ".json");
        }
        System.out.println(imported + " schemas imported");
        System.out.println(skipped + " schema skipped");
        return ExitCodes.SUCCESS;
    }

    private int generateSchema(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: zeroapi schema generate <collection.zero> --request REQUEST-ID");
            return ExitCodes.CLI_USAGE_ERROR;
        }
        Map<String, String> options = CommandParser.options(args, 3);
        String requestId = options.get("request");
        String expectedPath = options.get("expected");
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("Request ID is required.\n\nExample:\nzeroapi schema generate requests.json --request r1");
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
            System.out.println("No request body found for request: " + requestId);
            System.out.println("Schema generation skipped.");
            return ExitCodes.SUCCESS;
        }

        Path schemaFile = SchemaRegistry.schemaFileForRequest(requestId);
        if (Files.isRegularFile(schemaFile)) {
            System.out.println("Schema already exists:");
            System.out.println();
            System.out.println(".zeroapi/schemas/" + requestId + ".json");
            System.out.println();
            System.out.println("Existing schema:");
            System.out.println(JsonWriter.pretty(SchemaRegistry.loadSchemaForRequest(requestId)));
            return ExitCodes.SUCCESS;
        }

        Map<String, Object> inferred = SchemaGenerator.generate(source);
        SchemaRegistry.saveSchemaFile(schemaFile, inferred);
        System.out.println("Schema generated successfully:");
        System.out.println();
        System.out.println(".zeroapi/schemas/" + requestId + ".json");
        System.out.println();
        System.out.println("Generated schema:");
        System.out.println(JsonWriter.pretty(inferred));
        return ExitCodes.SUCCESS;
    }

    private int validateSchema(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: zeroapi schema validate <collection.zero> [--request REQUEST-ID[,REQUEST-ID2,...] | --all]");
            return ExitCodes.CLI_USAGE_ERROR;
        }
        Map<String, String> options = CommandParser.options(args, 3);
        String requestParam = options.get("request");
        boolean validateAll = hasFlag(options, "all");
        
        if (requestParam == null && !validateAll) {
            throw new IllegalArgumentException("Either --request REQUEST-ID or --all is required.\n\nExamples:\nzeroapi schema validate requests.zero --request r1\nzeroapi schema validate requests.zero --request r1,r2,r3\nzeroapi schema validate requests.zero --all");
        }
        
        Path collectionPath = Path.of(args[2]);
        List<ApiTest> tests = CollectionLoader.load(collectionPath);
        
        List<String> requestIds = new ArrayList<>();
        if (validateAll) {
            requestIds = tests.stream()
                    .map(t -> t.getRequestId() != null && !t.getRequestId().isBlank() ? t.getRequestId() : t.getName())
                    .filter(id -> id != null && !id.isBlank())
                    .toList();
        } else {
            String[] ids = requestParam.split(",");
            for (String id : ids) {
                requestIds.add(id.trim());
            }
        }
        
        if (requestIds.isEmpty()) {
            System.out.println("No requests to validate.");
            return ExitCodes.SUCCESS;
        }
        
        int passCount = 0;
        int failCount = 0;
        int skipCount = 0;
        
        for (String id : requestIds) {
            ApiTest selected = tests.stream()
                    .filter(t -> id.equalsIgnoreCase(t.getRequestId()) || id.equalsIgnoreCase(t.getName()))
                    .findFirst()
                    .orElse(null);
            
            if (selected == null) {
                System.out.println("[SKIP] Request not found: " + id);
                skipCount++;
                continue;
            }
            
            if (selected.getRequestId() == null || selected.getRequestId().isBlank())
                selected.setRequestId(id);
            
            if (selected.getRequest() == null || selected.getRequest().getBody() == null) {
                System.out.println("[SKIP] No request body found for request: " + id);
                skipCount++;
                continue;
            }
            
            Path schemaFile = SchemaRegistry.schemaFileForRequest(id);
            if (!Files.isRegularFile(schemaFile)) {
                System.out.println("[SKIP] Schema not found: .zeroapi/schemas/" + id + ".json");
                skipCount++;
                continue;
            }
            
            Map<String, Object> schema = SchemaRegistry.loadSchemaForRequest(id);
            List<ValidationError> errors = ContractValidator.validateSchema(selected.getRequest().getBody(), schema, "request.body");
            if (errors.isEmpty()) {
                System.out.println("[PASS] Request body schema validation: " + id);
                passCount++;
            } else {
                System.out.println("[FAIL] Request body schema validation: " + id);
                for (ValidationError error : errors) {
                    System.out.println("  " + error.toString());
                }
                failCount++;
            }
        }
        
        System.out.println("\nSummary: " + passCount + " passed, " + failCount + " failed, " + skipCount + " skipped");
        return failCount > 0 ? ExitCodes.CONTRACT_VALIDATION_FAILURE : ExitCodes.SUCCESS;
    }

    private int removeSchema(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: zeroapi schema remove --request REQUEST-ID");
            return ExitCodes.CLI_USAGE_ERROR;
        }
        Map<String, String> options = CommandParser.options(args, 3);
        String requestId = options.get("request");
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("Request ID is required.\n\nExample:\nzeroapi schema remove --request r1");
        }
        Path schemaFile = SchemaRegistry.schemaFileForRequest(requestId);
        if (!Files.isRegularFile(schemaFile)) {
            System.out.println("[SCHEMA] Not found: .zeroapi/schemas/" + requestId + ".json");
            System.out.println("Nothing to remove.");
            return ExitCodes.SUCCESS;
        }
        Files.delete(schemaFile);
        System.out.println("[SCHEMA] Removed: .zeroapi/schemas/" + requestId + ".json");
        return ExitCodes.SUCCESS;
    }

    private int generateFromTestFile(String testFile) throws IOException {
        var t = zeroapi.config.TestFileLoader.load(testFile);
        Object body = t.getRequest() == null ? null : t.getRequest().getBody();
        if (body == null) {
            throw new IllegalArgumentException("No request body found in " + testFile);
        }
        String requestId = t.getRequestId();
        if (requestId != null && !requestId.isBlank()) {
            Path existingFile = SchemaRegistry.schemaFileForRequest(requestId);
            if (Files.isRegularFile(existingFile)) {
                System.out.println("Schema already exists:");
                System.out.println();
                System.out.println(".zeroapi/schemas/" + requestId + ".json");
                System.out.println();
                System.out.println("Existing schema:");
                System.out.println(JsonWriter.pretty(SchemaRegistry.loadSchemaForRequest(requestId)));
                return ExitCodes.SUCCESS;
            }
        }

        Map<String, Object> schema = SchemaGenerator.generate(body);
        if (requestId != null && !requestId.isBlank()) {
            SchemaRegistry.saveSchemaFile(SchemaRegistry.schemaFileForRequest(requestId), schema);
            System.out.println("Saved schema for request '" + requestId + "': .zeroapi/schemas/" + requestId + ".json");
        }
        System.out.println(JsonWriter.pretty(schema));
        return ExitCodes.SUCCESS;
    }

    private boolean hasFlag(Map<String, String> options, String name) {
        String value = options.get(name);
        if (value == null)
            return false;
        if (value.isBlank())
            return true;
        return "true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value);
    }

    private static void usage() {
        System.out.println(
                "Usage: schema <subcommand> [OPTIONS]\n"
                        + "\n"
                        + "Subcommands:\n"
                        + "  schema <test-file>\n"
                        + "  schema add <schema-file> [--request REQUEST-ID]\n"
                        + "  schema generate <collection.zero> --request REQUEST-ID\n"
                        + "  schema validate <collection.zero> [--request REQUEST-ID[,REQUEST-ID2,...] | --all]\n"
                        + "  schema remove --request REQUEST-ID\n"
                        + "\n"
                        + "Examples:\n"
                        + "  schema tests/user-test.json\n"
                        + "  schema add schemas-bundle.json\n"
                        + "  schema generate requests.zero --request req-1\n"
                        + "  schema validate requests.zero --request req-1\n"
                        + "  schema remove --request req-1");
    }
}
