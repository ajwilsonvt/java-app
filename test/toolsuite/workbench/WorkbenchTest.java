package toolsuite.workbench;

import static toolsuite.testing.Assert.assertEquals;
import static toolsuite.testing.Assert.assertTrue;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import toolsuite.testing.Test;

public class WorkbenchTest {

    private static final List<StageSpec> TRIM_DEDUPE =
            List.of(StageSpec.of(StageSpec.Kind.TRIM), StageSpec.of(StageSpec.Kind.DEDUPE));

    @Test
    public void editScriptMarksEveryLineInPlace() throws IOException {
        Path source = file("a \nb\na\n");
        PreviewPage page = Previewer.page(source, StageSpec.pipeline(TRIM_DEDUPE), 1, 10);
        assertEquals(List.of(
                new Edit(1, Edit.Kind.CHANGED, "a ", "a"),
                new Edit(2, Edit.Kind.KEPT, "b", "b"),
                new Edit(3, Edit.Kind.REMOVED, "a", null)), page.edits());
        assertTrue(!page.hasMore(), "short file has one page");
    }

    @Test
    public void laterPagesKeepStateFromEarlierLines() throws IOException {
        Path source = Files.createTempFile("large", ".txt");
        try (BufferedWriter out = Files.newBufferedWriter(source)) {
            for (int i = 0; i < 300_000; i++) {
                out.write("row " + (i % 1000) + "\n");
            }
        }
        PreviewPage page = Previewer.page(source, StageSpec.pipeline(TRIM_DEDUPE), 200_001, 50);
        assertEquals(50, page.edits().size());
        assertEquals(200_001L, page.edits().get(0).lineNumber());
        assertEquals(Edit.Kind.REMOVED, page.edits().get(0).kind());
        assertTrue(page.hasMore(), "more lines follow");
    }

    @Test
    public void undoAndRedoReplayConfigurations() {
        History<List<StageSpec>> history = new History<>(List.of());
        history.push(TRIM_DEDUPE);
        history.undo();
        assertEquals(List.of(), history.present());
        history.redo();
        assertEquals(TRIM_DEDUPE, history.present());
        history.undo();
        history.push(List.of(StageSpec.of(StageSpec.Kind.UPPERCASE)));
        assertTrue(!history.canRedo(), "a new change discards the redo branch");
    }

    @Test
    public void matchingStagesNeedText() {
        boolean rejected = false;
        try {
            StageSpec.of(StageSpec.Kind.KEEP_CONTAINING);
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        assertTrue(rejected, "empty match text is refused");
    }

    @Test
    public void sourceIsReplacedOnlyWithTheMatchingConfirmation() throws IOException {
        Path source = file("a\na\n");
        for (Exporter.Risk wrong : List.of(Exporter.Risk.NONE, Exporter.Risk.REPLACES_FILE)) {
            boolean refused = false;
            try {
                Exporter.export(source, StageSpec.pipeline(TRIM_DEDUPE), source, wrong);
            } catch (IllegalStateException e) {
                refused = true;
            }
            assertTrue(refused, "refused with " + wrong);
            assertEquals("a\na\n", Files.readString(source));
        }
        Exporter.export(source, StageSpec.pipeline(TRIM_DEDUPE), source, Exporter.Risk.REPLACES_SOURCE);
        assertEquals("a\n", Files.readString(source));
    }

    @Test
    public void failedExportLeavesTheTargetAlone() throws IOException {
        Path source = Files.createTempFile("bad", ".txt");
        Files.write(source, new byte[] {'a', '\n', (byte) 0xFF});
        Path target = file("precious");
        boolean failed = false;
        try {
            Exporter.export(source, StageSpec.pipeline(TRIM_DEDUPE), target, Exporter.Risk.REPLACES_FILE);
        } catch (IOException e) {
            failed = true;
        }
        assertTrue(failed, "malformed input fails");
        assertEquals("precious", Files.readString(target));
    }

    private static Path file(String content) throws IOException {
        Path path = Files.createTempFile("workbench", ".txt");
        Files.writeString(path, content);
        return path;
    }
}
