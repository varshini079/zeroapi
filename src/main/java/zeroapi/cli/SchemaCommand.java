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
import java.util.LinkedHashMap;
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
                case "compile" -> {
                    return compileSchema(args);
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
            System.err.println("Usage: zeroapi schema generate <collection.zero> --request REQUEST-ID --expected expected.json");
            return 2;
        }
        Map<String, String> options = CommandParser.options(args, 3);
        String requestId = options.get("request");
        String expectedPath = options.get("expected");
        if (requestId == null || requestId.isBlank()) {
            System.err.println("Missing --request REQUEST-ID");
            return 2;
        }
        if (expectedPath == null || expectedPath.isBlank()) {
            System.err.println("Missing --expected expected.json");
            return 2;
        }

        Path collectionPath = Path.of(args[2]);
        List<ApiTest> tests = CollectionLoader.load(collectionPath);
        ApiTest selected = tests.stream()
                .filter(t -> requestId.equalsIgnoreCase(t.getRequestId()) || requestId.equalsIgnoreCase(t.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Request ID not found: " + requestId));

        Object expected = JsonParser.parse(Files.readString(Path.of(expectedPath)));
        Map<String, Object> inferred = SchemaGenerator.generate(expected);
        Map<String, Object> contract = contractFromSchema(requestId, inferred);

        Path schemasDir = SchemaRegistry.projectSchemasDir();
        Files.createDirectories(schemasDir);
        Path contractFile = schemasDir.resolve(requestId + ".zeroschema");
        Files.writeString(contractFile, JsonWriter.pretty(contract));

        SchemaRegistry.saveSchemaForRequest(requestId, inferred);
        System.out.println("Generated contract: " + contractFile);
        System.out.println("Saved schema: " + SchemaRegistry.projectSchemaFile());
        return 0;
    }

    private int compileSchema(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: zeroapi schema compile <contract.zeroschema> --request REQUEST-ID");
            return 2;
        }
        Map<String, String> options = CommandParser.options(args, 3);
        String requestId = options.get("request");
        if (requestId == null || requestId.isBlank()) {
            System.err.println("Missing --request REQUEST-ID");
            return 2;
        }

        Path contractFile = Path.of(args[2]);
        if (!Files.isRegularFile(contractFile)) {
            throw new IOException("Contract file not found: " + contractFile);
        }
        Map<String, Object> contract = JsonParser.parseObject(Files.readString(contractFile));
        Map<String, Object> schema = normalizeContractToSchema(contract);
        SchemaRegistry.saveSchemaForRequest(requestId, schema);
        System.out.println("Compiled contract from " + contractFile + " into " + SchemaRegistry.projectSchemaFile());
        return 0;
    }

    private int generateFromTestFile(String testFile) throws IOException {
        var t = zeroapi.config.TestFileLoader.load(testFile);
        Object body = t.getRequest().getBody();
        System.out.println(JsonWriter.pretty(SchemaGenerator.generate(body)));
        return 0;
    }

    private static Map<String, Object> contractFromSchema(String requestId, Map<String, Object> schema) {
        Map<String, Object> contract = new LinkedHashMap<>();
        contract.put("requestId", requestId);
        contract.put("title", "ZeroAPI contract for " + requestId);
        contract.put("$schema", "https://json-schema.org/draft/2020-12/schema");
        if (schema.containsKey("type"))
            contract.put("type", schema.get("type"));
        if (schema.containsKey("properties"))
            contract.put("properties", schema.get("properties"));
        if (schema.containsKey("required"))
            contract.put("required", schema.get("required"));
        if (schema.containsKey("items"))
            contract.put("items", schema.get("items"));
        if (schema.containsKey("enum"))
            contract.put("enum", schema.get("enum"));
        return contract;
    }

    private static Map<String, Object> normalizeContractToSchema(Map<String, Object> contract) {
        Map<String, Object> schema = new LinkedHashMap<>();
        if (contract.containsKey("$schema"))
            schema.put("$schema", contract.get("$schema"));
        if (contract.containsKey("type"))
            schema.put("type", contract.get("type"));
        if (contract.containsKey("properties")) {
            Map<String, Object> out = new LinkedHashMap<>();
            Object properties = contract.get("properties");
            if (properties instanceof Map<?, ?> map) {
                for (var e : map.entrySet()) {
                    Object value = e.getValue();
                    if (value instanceof Map<?, ?> nested)
                        out.put(String.valueOf(e.getKey()), normalizeContractToSchema(cast(nested)));
                    else
                        out.put(String.valueOf(e.getKey()), value);
                }
            }
            schema.put("properties", out);
        }
        if (contract.containsKey("required"))
            schema.put("required", contract.get("required"));
        if (contract.containsKey("items")) {
            Object items = contract.get("items");
            if (items instanceof Map<?, ?> nested)
                schema.put("items", normalizeContractToSchema(cast(nested)));
            else
                schema.put("items", items);
        }
        if (contract.containsKey("enum"))
            schema.put("enum", contract.get("enum"));
        for (String key : java.util.List.of("nullable", "optional", "requiredField")) {
            if (contract.containsKey(key))
                schema.put(key, contract.get(key));
        }
        return schema;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cast(Map<?, ?> source) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (var e : source.entrySet())
            out.put(String.valueOf(e.getKey()), e.getValue());
        return out;
    }

    private static void usage() {
        System.out.println(
                "zeroapi schema commands\n"
                        + "  zeroapi schema <test-file>\n"
                        + "  zeroapi schema add <schemas.json>\n"
                        + "  zeroapi schema generate <collection.zero> --request REQUEST-ID --expected expected.json\n"
                        + "  zeroapi schema compile <contract.zeroschema> --request REQUEST-ID");
    }
}
