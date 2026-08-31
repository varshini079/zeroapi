package zeroapi.cli;

import zeroapi.config.*;
import zeroapi.environment.*;
import zeroapi.model.TimeoutConfig;
import zeroapi.report.*;
import zeroapi.runner.*;
import java.nio.file.*;
import java.util.*;

public class RunCommand {
    public int execute(String[] args) {
        if (args.length < 2) {
            System.err.println(
                    "Usage: run <file|curl-command> [OPTIONS]\n"
                            + "\n"
                            + "Options:\n"
                            + "  --env file              : Load environment variables from a file\n"
                            + "  --request REQUEST-ID    : Run a specific request by ID or name\n"
                            + "  --timeout <ms|30s|2m>  : Set timeout (milliseconds, seconds, or minutes)\n"
                            + "  --fail-fast             : Stop on first failure\n"
                            + "  --quiet / --silent      : Suppress verbose output\n"
                            + "  --verbose               : Show detailed output");
            return ExitCodes.CLI_USAGE_ERROR;
        }
        try {
            Map<String, String> env = new LinkedHashMap<>();
            Map<String, String> options = CommandParser.options(args, 2);
            String ep = options.get("env");
            if (ep != null) {
                env.putAll(EnvFileLoader.load(ep));
            } else {
                Path defaultEnv = Path.of(".env");
                if (Files.isRegularFile(defaultEnv))
                    env.putAll(EnvFileLoader.load(defaultEnv));
                String selectedProfile = System.getenv("ZEROAPI_ENV");
                if (selectedProfile != null && !selectedProfile.isBlank()) {
                    Path profileEnv = Path.of(".env." + selectedProfile.trim());
                    if (Files.isRegularFile(profileEnv))
                        env.putAll(EnvFileLoader.load(profileEnv));
                }
            }
            VariableResolver resolver = new VariableResolver(env, true);

            String target = args[1];
            List<zeroapi.model.ApiTest> tests;
            if (isCurlCommand(target)) {
                tests = zeroapi.config.CurlFileLoader.parse(target);
            } else {
                Path p = Path.of(target);
                if (!Files.isRegularFile(p))
                    throw new java.io.FileNotFoundException(missingFileMessage(p));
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

            TimeoutConfig cliTimeout = options.containsKey("timeout") ? TimeoutConfig.fromCli(options.get("timeout")) : null;
            boolean quiet = hasFlag(options, "quiet") || hasFlag(options, "silent");
            boolean verbose = hasFlag(options, "verbose");
            boolean failFast = hasFlag(options, "fail-fast") || hasFlag(options, "failfast");

            var results = new CollectionRunner().run(tests, resolver, cliTimeout, failFast);
            new ConsoleReporter().report(results, quiet, verbose);
            return determineExitCode(results);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            return ExitCodes.CONFIGURATION_OR_PARSER_ERROR;
        }
    }

    public static int determineExitCode(Collection<SingleTestRunner.RunResult> results) {
        if (results == null || results.isEmpty()) {
            return ExitCodes.SUCCESS;
        }
        boolean hasFailures = results.stream().anyMatch(r -> !r.isPassed());
        if (hasFailures) {
            boolean hasContractFailures = results.stream().anyMatch(r -> r.getErrors() != null && !r.getErrors().isEmpty());
            if (hasContractFailures) {
                return ExitCodes.CONTRACT_VALIDATION_FAILURE;
            }
            return ExitCodes.TEST_OR_REQUEST_FAILURE;
        }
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

    private String missingFileMessage(Path p) {
        String original = "Test file not found: " + p;
        String fileName = p.getFileName() == null ? "" : p.getFileName().toString();
        if (fileName.isBlank())
            return original;

        String stem = stripExtension(fileName);
        if (!stem.isBlank()) {
            String usage = "Create the file first " + p ;
            return original + ". " + usage;
        }

        return original + ". Create the file first and make sure the path is correct.Refer to Readme.md for creating files.";
    }

    private String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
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
