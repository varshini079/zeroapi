package zeroapi.json;

/** Raised when a document is not valid JSON. */
public class JsonParseException extends RuntimeException {
    private final int position;
    public JsonParseException(String message, int position) {
        super(message + " at position " + position);
        this.position = position;
    }
    public JsonParseException(String message) { this(message, -1); }
    public int getPosition() { return position; }
}
