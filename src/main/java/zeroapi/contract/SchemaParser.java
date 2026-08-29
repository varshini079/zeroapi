package zeroapi.contract;

import zeroapi.json.JsonParser;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class SchemaParser {
    private SchemaParser() {
    }

    public static Map<String, Object> parse(String s) {
        return JsonParser.parseObject(s);
    }

    public static Map<String, Object> parse(Path p) throws IOException {
        return parse(Files.readString(p));
    }

    public static Map<String, Object> parse(Reader r) throws IOException {
        StringBuilder b = new StringBuilder();
        char[] c = new char[4096];
        for (int n; (n = r.read(c)) >= 0;)
            b.append(c, 0, n);
        return parse(b.toString());
    }
}
