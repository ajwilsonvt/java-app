package toolsuite.io;

import static toolsuite.testing.Assert.assertEquals;
import static toolsuite.testing.Assert.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import toolsuite.testing.Test;

public class AtomicFileWriterTest {

    @Test
    public void commitReplacesTheTarget() throws IOException {
        Path dir = Files.createTempDirectory("atomic");
        Path target = dir.resolve("out.txt");
        Files.write(target, "old".getBytes(StandardCharsets.UTF_8));
        try (AtomicFileWriter out = AtomicFileWriter.open(target)) {
            out.write("new ünïcode");
            out.commit();
        }
        assertEquals("new ünïcode", new String(Files.readAllBytes(target), StandardCharsets.UTF_8));
        assertEquals(1L, countFiles(dir));
    }

    @Test
    public void failureLeavesTheTargetUntouched() throws IOException {
        Path dir = Files.createTempDirectory("atomic");
        Path target = dir.resolve("out.txt");
        Files.write(target, "keep me".getBytes(StandardCharsets.UTF_8));
        assertThrows(IllegalStateException.class, () -> {
            try (AtomicFileWriter out = AtomicFileWriter.open(target)) {
                out.write("partial");
                throw new IllegalStateException("simulated failure mid-write");
            }
        });
        assertEquals("keep me", new String(Files.readAllBytes(target), StandardCharsets.UTF_8));
        assertEquals(1L, countFiles(dir));
    }

    private static long countFiles(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.count();
        }
    }
}
