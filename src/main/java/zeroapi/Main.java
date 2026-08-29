package zeroapi;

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
            return 2;
        }
        if (args[0].equals("run"))
            return new RunCommand().execute(args);
        if (args[0].equals("schema"))
            return new SchemaCommand().execute(args);
        usage();
        return 2;
    }

    private static void usage() {
        System.out.println(
                "zeroapi - dependency-free API contract runner\n"
                        + "  run <file|curl-command> [--env file] [--request REQUEST-ID]\n"
                        + "  run \"curl -X GET https://api.example.com/users\"\n"
                        + "  run collection.zero\n"
                        + "  run collection.zero --request request-3\n"
                        + "  schema add <schemas.json>\n"
                        + "  schema generate <collection.zero> --request REQUEST-ID --expected expected.json\n"
                        + "  schema compile <contract.zeroschema> --request REQUEST-ID\n"
                        + "  schema <test-file>");
    }
}
