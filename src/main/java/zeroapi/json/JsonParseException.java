package zeroapi.json;

/** Raised when a document is not valid JSON. */
public class JsonParseException extends RuntimeException {
    private final int position;
    private final int line;
    private final int column;

    public JsonParseException(String message, int position) {
        this(message, position, null);
    }

    public JsonParseException(String message, int position, String source) {
        super(buildMessage(message, position, source));
        this.position = position;
        if (source == null || position < 0 || position > source.length()) {
            this.line = -1;
            this.column = -1;
        } else {
            int[] location = computeLineColumn(source, position);
            this.line = location[0];
            this.column = location[1];
        }
    }

    public JsonParseException(String message) { this(message, -1, null); }

    public int getPosition() { return position; }
    public int getLine() { return line; }
    public int getColumn() { return column; }

    private static String buildMessage(String message, int position, String source) {
        if (position < 0) {
            return message;
        }
        if (source == null) {
            return message + " at position " + position;
        }
        int[] location = computeLineColumn(source, position);
        return message + " at line " + location[0] + ", column " + location[1] + " (position " + position + ")";
    }

    private static int[] computeLineColumn(String source, int position) {
        int line = 1;
        int column = 1;
        int index = 0;
        while (index < source.length() && index < position) {
            char ch = source.charAt(index++);
            if (ch == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
        }
        return new int[] { line, column };
    }
}
