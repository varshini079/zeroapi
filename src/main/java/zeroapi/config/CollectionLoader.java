package zeroapi.config;

import zeroapi.json.JsonParser;
import zeroapi.model.ApiTest;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class CollectionLoader {
    private CollectionLoader() {
    }

    public static List<ApiTest> load(String file) throws IOException {
        return load(Path.of(file));
    }

    public static List<ApiTest> loadCollection(String file) throws IOException {
        return load(file);
    }

    public static List<ApiTest> load(Path p) throws IOException {
        String text = Files.readString(p);
        if (p.toString().toLowerCase(Locale.ROOT).endsWith(".zero") || TestFileLoader.looksLikeZero(text))
            return ZeroFileLoader.load(p);
        if (p.toString().toLowerCase(Locale.ROOT).endsWith(".curl") || CurlFileLoader.parse(text).size() > 0)
            return CurlFileLoader.load(p);
        return fromValue(JsonParser.parse(text));
    }

    public static List<ApiTest> fromValue(Object value) {
        List<ApiTest> out = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object item : list)
                if (item instanceof Map<?, ?>)
                    out.add(TestFileLoader.fromMap(cast(item)));
        } else if (value instanceof Map<?, ?> map) {
            Object tests = map.get("tests");
            if (tests instanceof List<?> testList) {
                for (Object item : testList)
                    if (item instanceof Map<?, ?>)
                        out.add(TestFileLoader.fromMap(cast(item)));
            } else
                out.add(TestFileLoader.fromMap(cast(map)));
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cast(Object x) {
        return (Map<String, Object>) x;
    }
}
