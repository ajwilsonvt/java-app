package toolsuite.text;

import java.io.IOException;

/** Input bytes are not valid UTF-8. Carries the 1-based line where decoding failed. */
public final class MalformedTextException extends IOException {

    private static final long serialVersionUID = 1L;

    private final long lineNumber;

    public MalformedTextException(long lineNumber, Throwable cause) {
        super("Input is not valid UTF-8 (line " + lineNumber + ")", cause);
        this.lineNumber = lineNumber;
    }

    public long lineNumber() {
        return lineNumber;
    }
}
