package zeroapi.cli;

import zeroapi.config.*;
import zeroapi.environment.*;
import zeroapi.report.*;
import zeroapi.runner.*;
import java.nio.file.*;
import java.util.*;

public class RunCommand {
    public int execute(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: run <file|curl-command> [--env file] [--request REQUEST-ID]");
            return 2;
        }
        try {
            Map<String, String> env = new LinkedHashMap<>();
            Map<String, String> options = CommandParser.options(args, 2);
            String ep = options.get("env");
            if (ep != null)
                env.putAll(EnvFileLoader.load(ep));
            VariableResolver resolver = new VariableResolver(env);

            String target = args[1];
            List<zeroapi.model.ApiTest> tests;
            if (isCurlCommand(target)) {
                tests = zeroapi.config.CurlFileLoader.parse(target);
            } else {
                Path p = Path.of(target);
                if (!Files.isRegularFile(p))
                    throw new java.io.FileNotFoundException("Test file not found: " + p);
                tests = looksLikeCollection(p) ? CollectionLoader.load(p)
                        : List.of(TestFileLoader.load(p));
            }
            if (tests.isEmpty())
                throw new IllegalArgumentException("No API tests found in " + target);

            String selectedRequest = options.get("request");
            if (selectedRequest != null && !selectedRequest.isBlank()) {
                var filtered = tests.stream()
                        .filter(t -> selectedRequest.equalsIgnoreCase(t.getRequestId()) || selectedRequest.equalsIgnoreCase(t.getName()))
                        .toList();
                if (filtered.isEmpty())
                    throw new IllegalArgumentException("Request ID not found: " + selectedRequest);
                tests = filtered;
            }
            SchemaRegistry.applyToTests(tests);

            var results = new CollectionRunner().run(tests, resolver);
            new ConsoleReporter().report(results);
            return results.stream().allMatch(SingleTestRunner.RunResult::isPassed) ? 0 : 1;
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            return 2;
        }
    }

    private boolean looksLikeCollection(Path p) throws Exception {
        String s = Files.readString(p).trim();
        return p.toString().toLowerCase(Locale.ROOT).endsWith(".zero")
                || p.toString().toLowerCase(Locale.ROOT).endsWith(".curl")
                || s.startsWith("[")
                || s.contains("\"tests\"")
                || s.startsWith("REQUEST:")
                || s.contains("\nREQUEST:")
                || s.contains("\r\nREQUEST:")
                || s.toLowerCase(Locale.ROOT).startsWith("curl ");
    }

    private boolean isCurlCommand(String value) {
        if (value == null)
            return false;
        String v = value.trim();
        return v.toLowerCase(Locale.ROOT).startsWith("curl ") || v.toLowerCase(Locale.ROOT).startsWith("curl\t");
    }
}
