package zeroapi.config;

import zeroapi.model.ApiTest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ZeroFileLoader {
    private ZeroFileLoader() {
    }

    public static List<ApiTest> load(String file) throws IOException {
        return load(Path.of(file));
    }

    public static List<ApiTest> load(Path p) throws IOException {
        return ZeroFileParser.parse(Files.readString(p, StandardCharsets.UTF_8));
    }

    public static List<ApiTest> parse(String text) {
        return ZeroFileParser.parse(text);
    }
}
