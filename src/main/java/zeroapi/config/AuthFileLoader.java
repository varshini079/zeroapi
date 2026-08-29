package zeroapi.config;

import zeroapi.json.JsonParser;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class AuthFileLoader {
    private AuthFileLoader() {
    }

    public static Map<String, Object> load(String f) throws IOException {
        return load(Path.of(f));
    }

    public static Map<String, Object> load(Path p) throws IOException {
        return JsonParser.parseObject(Files.readString(p));
    }
}
