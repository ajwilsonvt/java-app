package toolsuite.text;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CoderResult;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;

/**
 * Decodes UTF-8 strictly, delivering every valid character that precedes a
 * malformed sequence before reporting it.
 *
 * InputStreamReader decodes ahead in large blocks and throws as soon as a
 * block contains bad bytes, so the caller never sees the valid text before the
 * error and cannot say which line was broken. This reader defers the error
 * until the decoded characters ahead of it have been consumed.
 */
final class StrictUtf8Reader extends Reader {

    private static final int BUFFER_SIZE = 64 * 1024;

    private final InputStream in;
    private final CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT);
    private final ByteBuffer bytes = ByteBuffer.allocate(BUFFER_SIZE);
    private final CharBuffer chars = CharBuffer.allocate(BUFFER_SIZE);
    private boolean endOfStream;
    private boolean finished;
    private CharacterCodingException pendingError;

    StrictUtf8Reader(InputStream in) {
        this.in = in;
        bytes.flip();
        chars.flip();
    }

    @Override
    public int read() throws IOException {
        if (!chars.hasRemaining() && !fill()) {
            return -1;
        }
        return chars.get();
    }

    @Override
    public int read(char[] buffer, int offset, int length) throws IOException {
        if (length == 0) {
            return 0;
        }
        if (!chars.hasRemaining() && !fill()) {
            return -1;
        }
        int count = Math.min(length, chars.remaining());
        chars.get(buffer, offset, count);
        return count;
    }

    /** Refills the character buffer; returns false once the input is exhausted. */
    private boolean fill() throws IOException {
        while (true) {
            if (pendingError != null) {
                throw pendingError;
            }
            if (finished) {
                return false;
            }
            chars.clear();
            CoderResult result = decoder.decode(bytes, chars, endOfStream);
            if (result.isError()) {
                pendingError = new MalformedInputException(result.length());
            } else if (endOfStream && result.isUnderflow()) {
                decoder.flush(chars);
                finished = true;
            }
            chars.flip();
            if (chars.hasRemaining()) {
                return true;
            }
            if (pendingError != null || finished) {
                continue;
            }
            bytes.compact();
            int read = in.read(bytes.array(), bytes.arrayOffset() + bytes.position(), bytes.remaining());
            if (read < 0) {
                endOfStream = true;
            } else {
                bytes.position(bytes.position() + read);
            }
            bytes.flip();
        }
    }

    @Override
    public void close() throws IOException {
        in.close();
    }
}
