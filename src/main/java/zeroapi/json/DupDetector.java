package zeroapi.json;

import java.util.HashSet;
import java.util.Set;

/** Tracks duplicate object keys and rejects them during parsing. */
public final class DupDetector {
    private final Set<String> keys = new HashSet<>();

    /** Resets the duplicate detector for a new object scope. */
    public void reset() {
        keys.clear();
    }

    /** Accepts a key and returns true when it has not been seen before. */
    public boolean accept(String key) {
        return keys.add(key);
    }
}
