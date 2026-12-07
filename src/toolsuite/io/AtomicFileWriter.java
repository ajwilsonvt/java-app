package toolsuite.io;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Writes UTF-8 text to a temporary file beside the target and moves it into
 * place only on commit. If anything fails before commit, the target is left
 * exactly as it was and the temporary file is deleted.
 *
 * Usage: try (AtomicFileWriter out = AtomicFileWriter.open(path)) { ...; out.commit(); }
 */
public final class AtomicFileWriter implements Closeable {

    private final Path target;
    private final Path temp;
    private final Writer writer;
    private boolean committed;
    private boolean closed;

    private AtomicFileWriter(Path target, Path temp, Writer writer) {
        this.target = target;
        this.temp = temp;
        this.writer = writer;
    }

    public static AtomicFileWriter open(Path target) throws IOException {
        Path absolute = target.toAbsolutePath();
        Path directory = absolute.getParent();
        Path temp = Files.createTempFile(directory, "." + absolute.getFileName() + ".", ".tmp");
        try {
            Writer writer = new BufferedWriter(new OutputStreamWriter(
                    Files.newOutputStream(temp),
                    StandardCharsets.UTF_8.newEncoder()
                            .onMalformedInput(CodingErrorAction.REPORT)
                            .onUnmappableCharacter(CodingErrorAction.REPORT)));
            return new AtomicFileWriter(absolute, temp, writer);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temp);
            throw e;
        }
    }

    public void write(String text) throws IOException {
        if (committed || closed) {
            throw new IllegalStateException("writer is no longer open");
        }
        writer.write(text);
    }

    /** Flushes and atomically replaces the target with everything written so far. */
    public void commit() throws IOException {
        writer.close();
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
        committed = true;
    }

    /** Discards the temporary file unless commit succeeded. */
    @Override
    public void close() throws IOException {
        if (closed) {
            return;
        }
        closed = true;
        if (!committed) {
            try {
                writer.close();
            } finally {
                Files.deleteIfExists(temp);
            }
        }
    }
}
