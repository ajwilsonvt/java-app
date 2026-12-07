package toolsuite.text;

import static toolsuite.testing.Assert.assertEquals;
import static toolsuite.testing.Assert.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import toolsuite.testing.Test;

public class LineReaderTest {

    @Test
    public void keepsEveryKindOfTerminator() throws IOException {
        List<Line> lines = readAll("a\nb\r\nc\rd");
        assertEquals(4, lines.size());
        assertEquals(new Line("a", "\n"), lines.get(0));
        assertEquals(new Line("b", "\r\n"), lines.get(1));
        assertEquals(new Line("c", "\r"), lines.get(2));
        assertEquals(new Line("d", ""), lines.get(3));
    }

    @Test
    public void finalTerminatorDoesNotCreateAnExtraLine() throws IOException {
        assertEquals(1, readAll("only\n").size());
        assertEquals(0, readAll("").size());
    }

    @Test
    public void emptyLinesAreLines() throws IOException {
        List<Line> lines = readAll("\n\r\n\r");
        assertEquals(3, lines.size());
        assertEquals(new Line("", "\r"), lines.get(2));
    }

    @Test
    public void carriageReturnAtEndOfInput() throws IOException {
        List<Line> lines = readAll("x\r");
        assertEquals(1, lines.size());
        assertEquals(new Line("x", "\r"), lines.get(0));
    }

    @Test
    public void decodesMultibyteText() throws IOException {
        assertEquals("naïve café 日本 🙂", readAll("naïve café 日本 🙂\n").get(0).content());
    }

    @Test
    public void reportsMalformedUtf8WithItsLine() {
        byte[] bytes = {'o', 'k', '\n', (byte) 0xC3, (byte) 0x28, '\n'};
        MalformedTextException e = assertThrows(MalformedTextException.class, () -> {
            try (LineReader reader = LineReader.utf8(new ByteArrayInputStream(bytes))) {
                while (reader.next() != null) {
                    continue;
                }
            }
        });
        assertEquals(2L, e.lineNumber());
    }

    static List<Line> readAll(String text) throws IOException {
        List<Line> lines = new ArrayList<>();
        try (LineReader reader = LineReader.utf8(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)))) {
            Line line;
            while ((line = reader.next()) != null) {
                lines.add(line);
            }
        }
        return lines;
    }
}
