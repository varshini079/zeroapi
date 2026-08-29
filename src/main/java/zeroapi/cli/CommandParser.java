package zeroapi.cli;

import java.util.*;

public final class CommandParser {
    private CommandParser() {
    }

    public static Map<String, String> options(String[] args, int from) {
        Map<String, String> o = new LinkedHashMap<>();
        for (int i = from; i < args.length; i++)
            if (args[i].startsWith("--")) {
                String x = args[i].substring(2);
                int eq = x.indexOf('=');
                if (eq >= 0)
                    o.put(x.substring(0, eq), x.substring(eq + 1));
                else if (i + 1 < args.length && !args[i + 1].startsWith("--"))
                    o.put(x, args[++i]);
                else
                    o.put(x, "true");
            }
        return o;
    }
}
