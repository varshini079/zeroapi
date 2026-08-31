package zeroapi.environment;

import zeroapi.json.JsonParser;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class EnvFileLoader {
    private EnvFileLoader() {
    }

    public static Map<String, String> load(String file) throws IOException {
        return load(Path.of(file));
    }

    public static Map<String, String> loadEnv(String file) throws IOException {
        return load(file);
    }

    public static Map<String, String> load(Path file) throws IOException {
        return load(Files.readString(file), file.toString());
    }

    public static Map<String, String> load(Reader r) throws IOException {
        StringBuilder b = new StringBuilder();
        char[] c = new char[4096];
        for (int n; (n = r.read(c)) >= 0;)
            b.append(c, 0, n);
        return load(b.toString(), "");
    }

    private static Map<String, String> load(String text, String source) {
        Map<String, String> out = new LinkedHashMap<>();
        String t = text.trim();
        if (t.startsWith("{")) {
            Map<String, Object> m = JsonParser.parseObject(t);
            m.forEach((k, v) -> out.put(k, v == null ? "" : String.valueOf(v)));
            return out;
        }
        for (String line : text.split("\\R")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#"))
                continue;
            if (line.startsWith("export "))
                line = line.substring("export ".length()).trim();
            int i = line.indexOf('=');
            if (i < 1)
                continue;
            String k = line.substring(0, i).trim(), v = line.substring(i + 1).trim();
            if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'")))
                v = v.substring(1, v.length() - 1);
            out.put(k, v);
        }
        return out;
    }
}
