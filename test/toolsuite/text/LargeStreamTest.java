package toolsuite.text;

import static toolsuite.testing.Assert.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import toolsuite.testing.Test;

/**
 * Streams roughly 220 MB of generated text through the dedupe pipeline. The
 * test target runs with a small heap, so this fails if any stage buffers the
 * input instead of streaming it.
 */
public class LargeStreamTest {

    private static final long LINES = 4_000_000L;
    private static final int DISTINCT = 10_000;

    @Test
    public void dedupesHundredsOfMegabytesInBoundedMemory() throws IOException {
        final long[] bytesOut = {0};
        try (LineReader reader = LineReader.utf8(new GeneratedText(LINES, DISTINCT))) {
            List<Supplier<LineStage>> stages = new ArrayList<>();
            stages.add(() -> new DedupeStage(false, 1_000_000));
            PipelineReport report = Pipeline.of(stages).run(reader, line -> bytesOut[0] += line.text().length(), Pipeline.Listener.NONE);
            assertEquals(LINES, report.read());
            assertEquals((long) DISTINCT, report.kept());
            assertEquals(LINES - DISTINCT, report.removed());
        }
    }

    /** Produces "record NNNNN with some padding text ...\n" lines without ever holding them all. */
    private static final class GeneratedText extends InputStream {
        private final long lines;
        private final int distinct;
        private long index;
        private byte[] current = new byte[0];
        private int position;

        GeneratedText(long lines, int distinct) {
            this.lines = lines;
            this.distinct = distinct;
        }

        @Override
        public int read() {
            if (position == current.length) {
                if (index == lines) {
                    return -1;
                }
                String line = "record " + (index % distinct) + " with padding text to make the line realistic\n";
                current = line.getBytes(StandardCharsets.UTF_8);
                position = 0;
                index++;
            }
            return current[position++] & 0xFF;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) {
            int count = 0;
            while (count < length) {
                int b = read();
                if (b == -1) {
                    return count == 0 ? -1 : count;
                }
                buffer[offset + count++] = (byte) b;
            }
            return count;
        }
    }
}
