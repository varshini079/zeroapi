package zeroapi.json;

import java.math.BigDecimal;
import java.math.BigInteger;

/** Shared parsing helpers used by the JSON parsers. */
public abstract class ParserBase implements JsonParserEngine {
    protected final DupDetector dupDetector = new DupDetector();

    /** Validates and resolves a numeric token to a strict Java number type. */
    protected static Number parseNumberToken(String token) {
        if (token == null || token.isEmpty()) {
            throw new JsonParseException("Invalid number");
        }
        validateNumber(token);
        if (token.indexOf('.') >= 0 || token.indexOf('e') >= 0 || token.indexOf('E') >= 0) {
            return new BigDecimal(token);
        }
        try {
            long value = Long.parseLong(token);
            return value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE ? (int) value : value;
        } catch (NumberFormatException ex) {
            return new BigInteger(token);
        }
    }

    /** Ensures number syntax follows strict JSON rules. */
    protected static void validateNumber(String token) {
        if (token == null || token.isEmpty()) {
            throw new JsonParseException("Invalid number");
        }
        if (token.startsWith("+") || token.startsWith("-0") && token.length() > 2 && token.charAt(2) == '0') {
            throw new JsonParseException("Invalid number format: " + token);
        }
        if (token.startsWith("-") || token.startsWith("+")) {
            token = token.substring(1);
        }
        if (token.isEmpty() || token.startsWith(".")) {
            throw new JsonParseException("Invalid number format: " + token);
        }
        int eIndex = token.indexOf('e');
        if (eIndex < 0) {
            eIndex = token.indexOf('E');
        }
        if (eIndex >= 0) {
            String mantissa = token.substring(0, eIndex);
            String exponent = token.substring(eIndex + 1);
            if (mantissa.isEmpty() || exponent.isEmpty()) {
                throw new JsonParseException("Invalid exponent format: " + token);
            }
            if (exponent.startsWith("+") || exponent.startsWith("-")) {
                exponent = exponent.substring(1);
            }
            if (exponent.isEmpty() || !exponent.chars().allMatch(Character::isDigit)) {
                throw new JsonParseException("Invalid exponent format: " + token);
            }
            if (mantissa.indexOf('.') >= 0) {
                String[] parts = mantissa.split("\\.");
                if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
                    throw new JsonParseException("Invalid decimal format: " + token);
                }
            }
            return;
        }
        if (token.startsWith("0") && token.length() > 1 && Character.isDigit(token.charAt(1))) {
            throw new JsonParseException("Leading zero is not allowed: " + token);
        }
        if (token.indexOf('.') >= 0) {
            String[] parts = token.split("\\.");
            if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
                throw new JsonParseException("Invalid decimal format: " + token);
            }
            if (!parts[0].chars().allMatch(Character::isDigit) || !parts[1].chars().allMatch(Character::isDigit)) {
                throw new JsonParseException("Invalid decimal format: " + token);
            }
        } else if (!token.chars().allMatch(Character::isDigit)) {
            throw new JsonParseException("Invalid integer format: " + token);
        }
    }
}
