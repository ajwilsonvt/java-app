package toolsuite.text;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.CharacterCodingException;

/**
 * Streams lines from a reader one at a time, keeping each line's terminator.
 *
 * Unlike BufferedReader.readLine, this distinguishes "\n", "\r\n", "\r" and a
 * missing final terminator, so a transformation can write lines back exactly.
 * Memory use is bounded by the longest single line.
 */
public final class LineReader implements Closeable {

    private static final int NONE = -2;

    private final Reader in;
    private int pending = NONE;
    private long lineNumber;

    public LineReader(Reader in) {
        this.in = in;
    }

    /** Opens a stream as strict UTF-8: malformed bytes raise MalformedTextException. */
    public static LineReader utf8(InputStream stream) {
        return new LineReader(strictUtf8(stream));
    }

    /** A buffered reader that reports malformed UTF-8 instead of substituting U+FFFD. */
    public static Reader strictUtf8(InputStream stream) {
        return new StrictUtf8Reader(stream);
    }

    /** Returns the next line, or null at end of input. */
    public Line next() throws IOException {
        int c = take();
        if (c == -1) {
            return null;
        }
        StringBuilder content = new StringBuilder();
        while (c != -1) {
            if (c == '\n') {
                lineNumber++;
                return new Line(content.toString(), "\n");
            }
            if (c == '\r') {
                int following = take();
                lineNumber++;
                if (following == '\n') {
                    return new Line(content.toString(), "\r\n");
                }
                pending = following;
                return new Line(content.toString(), "\r");
            }
            content.append((char) c);
            c = take();
        }
        lineNumber++;
        return new Line(content.toString(), "");
    }

    /** Number of lines returned so far. */
    public long lineNumber() {
        return lineNumber;
    }

    private int take() throws IOException {
        if (pending != NONE) {
            int value = pending;
            pending = NONE;
            return value;
        }
        try {
            return in.read();
        } catch (CharacterCodingException e) {
            throw new MalformedTextException(lineNumber + 1, e);
        }
    }

    @Override
    public void close() throws IOException {
        in.close();
    }
}
