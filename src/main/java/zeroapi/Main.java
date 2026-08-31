package zeroapi;

import zeroapi.cli.ExitCodes;
import zeroapi.cli.RunCommand;
import zeroapi.cli.SchemaCommand;

public final class Main {
    public static void main(String[] args) {
        int code = run(args);
        if (code != 0)
            System.exit(code);
    }

    public static int run(String[] args) {
        if (args.length == 0) {
            usage();
            return ExitCodes.CLI_USAGE_ERROR;
        }
        if (args[0].equals("run"))
            return new RunCommand().execute(args);
        if (args[0].equals("schema"))
            return new SchemaCommand().execute(args);
        usage();
        return ExitCodes.CLI_USAGE_ERROR;
    }

    private static void usage() {
        System.out.println(
                "Usage: run <file|curl-command> [OPTIONS]\n"
                        + "\n"
                        + "Options:\n"
                        + "  --env file              : Load environment variables from a file\n"
                        + "  --request REQUEST-ID    : Run a specific request by ID or name\n"
                        + "  --timeout <ms|30s|2m>  : Set timeout (milliseconds, seconds, or minutes)\n"
                        + "  --fail-fast             : Stop on first failure\n"
                        + "  --quiet / --silent      : Suppress verbose output\n"
                        + "  --verbose               : Show detailed output\n"
                        + "\n"
                        + "Examples:\n"
                        + "  run collection.zero\n"
                        + "  run collection.zero --request request-3\n"
                        + "  run collection.zero --quiet\n"
                        + "  run collection.zero --verbose\n"
                        + "  run collection.zero --timeout 5000\n"
                        + "  run collection.zero --fail-fast\n"
                        + "  run \"curl -X GET https://api.example.com/users\"\n"
                        + "\n"
                        + "Usage: schema <subcommand> [OPTIONS]\n"
                        + "\n"
                        + "Subcommands:\n"
                        + "  schema <test-file>\n"
                        + "  schema add <schema-file> [--request REQUEST-ID]\n"
                        + "  schema generate <collection.zero> --request REQUEST-ID\n"
                        + "  schema validate <collection.zero> --request REQUEST-ID\n"
                        + "  schema remove --request REQUEST-ID");
    }
}
