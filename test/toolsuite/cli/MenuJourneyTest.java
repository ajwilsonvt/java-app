package toolsuite.cli;

import static toolsuite.testing.Assert.assertEquals;
import static toolsuite.testing.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import toolsuite.Main;
import toolsuite.testing.Test;

/** Drives the real menu with scripted keyboard input against files in a temp folder. */
public class MenuJourneyTest {

    @Test
    public void summationFromTheMenu() throws IOException {
        String transcript = run(Files.createTempDirectory("menu"), "1", "x", "100", "q");
        assertTrue(transcript.contains("not a whole number"), "invalid input re-prompts");
        assertTrue(transcript.contains("1 + 2 + ... + 100 = 5,050"), transcript);
    }

    @Test
    public void dedupeWritesANewFileAndNeverTouchesTheSource() throws IOException {
        Path dir = Files.createTempDirectory("menu");
        Path source = dir.resolve("words.txt");
        byte[] original = "pear\r\napple\npear\r\nfig".getBytes(StandardCharsets.UTF_8);
        Files.write(source, original);

        String transcript = run(dir, "2", "words.txt", "n", "n", "words.txt", "clean.txt", "q");

        assertTrue(transcript.contains("Output must be a different file"), "source refused as output");
        assertTrue(transcript.contains("line 3: pear"), "preview lists the removal");
        assertEquals("pear\r\napple\nfig", read(dir.resolve("clean.txt")));
        assertEquals(new String(original, StandardCharsets.UTF_8), read(source));
    }

    @Test
    public void existingOutputNeedsConfirmation() throws IOException {
        Path dir = Files.createTempDirectory("menu");
        Files.write(dir.resolve("in.txt"), "a\na\n".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("out.txt"), "precious".getBytes(StandardCharsets.UTF_8));

        run(dir, "2", "in.txt", "n", "n", "out.txt", "n", "", "q");

        assertEquals("precious", read(dir.resolve("out.txt")));
    }

    @Test
    public void malformedInputWritesNothing() throws IOException {
        Path dir = Files.createTempDirectory("menu");
        Files.write(dir.resolve("bad.txt"), new byte[] {'a', '\n', (byte) 0xFF, '\n'});

        String transcript = run(dir, "2", "bad.txt", "n", "n", "q");

        assertTrue(transcript.contains("not valid UTF-8 (line 2)"), transcript);
        assertEquals(1L, Files.list(dir).count());
    }

    private static String run(Path dir, String... keystrokes) throws IOException {
        String input = String.join("\n", keystrokes) + "\n";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Console console = new Console(
                new BufferedReader(new StringReader(input)),
                new PrintStream(out, true, "UTF-8"));
        Main.run(console, dir);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String read(Path path) throws IOException {
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }
}
