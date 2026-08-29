package zeroapi.model;

public class ValidationError {
    private final String path, message, type;
    private final Object expected, actual;

    public ValidationError(String path, String message) {
        this(path, message, null, null, null);
    }

    public ValidationError(String path, String message, String type, Object expected, Object actual) {
        this.path = path;
        this.message = message;
        this.type = type;
        this.expected = expected;
        this.actual = actual;
    }

    public String getPath() {
        return path;
    }

    public String getMessage() {
        return message;
    }

    public String getType() {
        return type;
    }

    public Object getExpected() {
        return expected;
    }

    public Object getActual() {
        return actual;
    }

    @Override
    public String toString() {
        return (path == null || path.isEmpty() ? "" : path + ": ") + message;
    }
}
