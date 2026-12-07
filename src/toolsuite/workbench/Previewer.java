package toolsuite.workbench;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import toolsuite.text.Line;
import toolsuite.text.LineReader;
import toolsuite.text.Pipeline;

/**
 * Produces one window of the edit script by streaming from the top of the file.
 *
 * Stages never reorder lines, so every input line is kept, changed or removed in
 * place and no diff algorithm is needed. Stateful stages such as dedupe depend
 * on all earlier lines, so a window is replayed from the start and the stream
 * stops as soon as the window is full.
 */
public final class Previewer {

    private static final int MAX_CELL_CHARS = 500;

    private Previewer() {
    }

    private static final class WindowFull extends RuntimeException {
        private static final long serialVersionUID = 1L;

        WindowFull() {
            super(null, null, false, false);
        }
    }

    public static PreviewPage page(Path source, Pipeline pipeline, long firstLine, int size) throws IOException {
        if (firstLine < 1 || size < 1) {
            throw new IllegalArgumentException("firstLine and size must be positive");
        }
        List<Edit> edits = new ArrayList<>(size);
        Pipeline.Listener collector = new Pipeline.Listener() {
            private void add(long number, Edit.Kind kind, Line before, Line after) {
                if (number < firstLine) {
                    return;
                }
                if (edits.size() == size) {
                    throw new WindowFull();
                }
                edits.add(new Edit(number, kind, clip(before), after == null ? null : clip(after)));
            }

            @Override
            public void unchanged(long number, Line line) {
                add(number, Edit.Kind.KEPT, line, line);
            }

            @Override
            public void changed(long number, Line before, Line after) {
                add(number, Edit.Kind.CHANGED, before, after);
            }

            @Override
            public void removed(long number, Line line) {
                add(number, Edit.Kind.REMOVED, line, null);
            }
        };
        boolean hasMore = false;
        try (InputStream stream = Files.newInputStream(source); LineReader reader = LineReader.utf8(stream)) {
            pipeline.run(reader, line -> { }, collector);
        } catch (WindowFull full) {
            hasMore = true;
        }
        return new PreviewPage(firstLine, List.copyOf(edits), hasMore);
    }

    private static String clip(Line line) {
        String text = line.content();
        return text.length() <= MAX_CELL_CHARS ? text : text.substring(0, MAX_CELL_CHARS) + "…";
    }
}
