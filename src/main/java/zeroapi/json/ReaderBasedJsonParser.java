package zeroapi.json;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reader-backed parser that supports strict validation and duplicate-key detection. */
public class ReaderBasedJsonParser extends ParserBase {
    private String source;
    private int index;

    /** Parses a JSON document from its raw text. */
    @Override
    public Object parse(String json) {
        if (json == null) {
            throw new JsonParseException("JSON input is null");
        }
        this.source = json;
        this.index = 0;
        // dupDetector.reset();
        if (source.isBlank()) {
            throw new JsonParseException("File is empty", 0, source);
        }
        Object value = readValue();
        skipWhitespace();
        if (index != source.length()) {
            throw new JsonParseException("Unexpected trailing content", index, source);
        }
        return value;
    }

    /** Parses a JSON document from a Reader. */
    @Override
    public Object parse(Reader reader) throws IOException {
        StringBuilder sb = new StringBuilder();
        char[] buffer = new char[4096];
        for (int read; (read = reader.read(buffer)) != -1;) {
            sb.append(buffer, 0, read);
        }
        return parse(sb.toString());
    }

    private Object readValue() {
        skipWhitespace();
        if (index >= source.length()) {
            throw new JsonParseException("Unexpected end of input", index, source);
        }
        char ch = source.charAt(index);
        return switch (ch) {
            case '{' -> readObject();
            case '[' -> readArray();
            case '"' -> readString();
            case 't' -> readLiteral("true", true);
            case 'f' -> readLiteral("false", false);
            case 'n' -> readLiteral("null", null);
            default -> readNumber();
        };
    }

    private Map<String, Object> readObject() {
    Map<String, Object> object = new LinkedHashMap<>();
    DupDetector objectDupDetector = new DupDetector();

    expect('{');
    skipWhitespace();

    if (peek('}')) {
        return object;
    }

    while (true) {
        skipWhitespace();
        String key = readString();
        skipWhitespace();
        expect(':');

        if (!objectDupDetector.accept(key)) {
            throw new JsonParseException(
                "Duplicate key: " + key, index, source
            );
        }

        Object value = readValue();
        object.put(key, value);

        skipWhitespace();

        if (peek('}')) {
            return object;
        }

        expect(',');
    }
}

    private List<Object> readArray() {
        List<Object> array = new ArrayList<>();
        expect('[');
        skipWhitespace();
        if (peek(']')) {
            return array;
        }
        while (true) {
            array.add(readValue());
            skipWhitespace();
            if (peek(']')) {
                return array;
            }
            expect(',');
        }
    }

    private String readString() {
        expect('"');
        StringBuilder sb = new StringBuilder();
        while (index < source.length()) {
            char c = source.charAt(index++);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\') {
                if (index >= source.length()) {
                    throw new JsonParseException("Unterminated escape sequence", index, source);
                }
                char esc = source.charAt(index++);
                switch (esc) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (index + 4 > source.length()) {
                            throw new JsonParseException("Invalid unicode escape", index, source);
                        }
                        String hex = source.substring(index, index + 4);
                        try {
                            sb.append((char) Integer.parseInt(hex, 16));
                        } catch (NumberFormatException ex) {
                            throw new JsonParseException("Invalid unicode escape: " + hex, index, source);
                        }
                        index += 4;
                    }
                    default -> throw new JsonParseException("Invalid escape sequence: \\" + esc, index, source);
                }
            } else {
                if (c < 0x20) {
                    throw new JsonParseException("Invalid control character", index, source);
                }
                sb.append(c);
            }
        }
        throw new JsonParseException("Unterminated string", index, source);
    }

    private Object readNumber() {
        int start = index;
        if (peek('-')) {
            index++;
        }
        if (index >= source.length()) {
            throw new JsonParseException("Invalid number", start, source);
        }
        StringBuilder number = new StringBuilder();
        while (index < source.length() && Character.isDigit(source.charAt(index))) {
            number.append(source.charAt(index++));
        }
        if (source.charAt(index - 1) == '0' && number.length() > 1) {
            throw new JsonParseException("Leading zero is not allowed", start, source);
        }
        if (peek('.')) {
            number.append('.');
            index++;
            if (index >= source.length() || !Character.isDigit(source.charAt(index))) {
                throw new JsonParseException("Invalid decimal number", index, source);
            }
            while (index < source.length() && Character.isDigit(source.charAt(index))) {
                number.append(source.charAt(index++));
            }
        }
        if (peek('e') || peek('E')) {
            number.append(source.charAt(index++));
            if (peek('+') || peek('-')) {
                number.append(source.charAt(index++));
            }
            if (index >= source.length() || !Character.isDigit(source.charAt(index))) {
                throw new JsonParseException("Invalid exponent number", index, source);
            }
            while (index < source.length() && Character.isDigit(source.charAt(index))) {
                number.append(source.charAt(index++));
            }
        }
        String token = source.substring(start, index);
        if (token.equals("-")) {
            throw new JsonParseException("Invalid number", start, source);
        }
        return ParserBase.parseNumberToken(token);
    }

    private Object readLiteral(String literal, Object value) {
        if (!source.startsWith(literal, index)) {
            throw new JsonParseException("Invalid literal: " + literal, index, source);
        }
        index += literal.length();
        return value;
    }

    private void skipWhitespace() {
        while (index < source.length() && Character.isWhitespace(source.charAt(index))) {
            index++;
        }
    }

    private boolean peek(char expected) {
        if (index >= source.length()) {
            return false;
        }
        if (source.charAt(index) == expected) {
            index++;
            return true;
        }
        return false;
    }

    private void expect(char expected) {
        skipWhitespace();
        if (index >= source.length() || source.charAt(index) != expected) {
            throw new JsonParseException("Expected '" + expected + "'", index, source);
        }
        index++;
    }

    /** Creates a compact default parser instance. */
    public static ReaderBasedJsonParser defaultParser() {
        return new ReaderBasedJsonParser();
    }
}
