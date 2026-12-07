package toolsuite.text;

import static toolsuite.testing.Assert.assertEquals;
import static toolsuite.testing.Assert.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import toolsuite.testing.Test;

public class PipelineTest {

    @Test
    public void dedupeKeepsFirstSeenOrderAndEndings() throws IOException {
        Result result = run("b\r\na\nb\nc\r\na", dedupe(false));
        assertEquals("b\r\na\nc\r\n", result.output);
        assertEquals(5L, result.report.read());
        assertEquals(3L, result.report.kept());
        assertEquals(2L, result.report.removed());
    }

    @Test
    public void blankLinesDedupeLikeAnyLineByDefault() throws IOException {
        assertEquals("p1\n\np2\n", run("p1\n\np2\n\n", dedupe(false)).output);
    }

    @Test
    public void blankLinesCanBeKept() throws IOException {
        assertEquals("p1\n\np2\n\n", run("p1\n\np2\n\np1\n", dedupe(true)).output);
    }

    @Test
    public void trimmingBeforeDedupeMergesTrailingSpaceVariants() throws IOException {
        List<Supplier<LineStage>> stages = new ArrayList<>();
        stages.add(TrimTrailingStage::new);
        stages.addAll(dedupe(false));
        Result result = run("x  \nx\t\nx\n", stages);
        assertEquals("x\n", result.output);
        assertEquals(1L, result.report.changed());
    }

    @Test
    public void eachRunStartsWithFreshStageState() throws IOException {
        Pipeline pipeline = Pipeline.of(dedupe(false));
        assertEquals("a\n", runWith(pipeline, "a\na\n").output);
        assertEquals("a\n", runWith(pipeline, "a\na\n").output);
    }

    @Test
    public void listenerSeesRemovedLineNumbers() throws IOException {
        final List<Long> removed = new ArrayList<>();
        Pipeline pipeline = Pipeline.of(dedupe(false));
        try (LineReader reader = reader("a\nb\na\nb\n")) {
            pipeline.run(reader, line -> { }, new Pipeline.Listener() {
                @Override
                public void removed(long lineNumber, Line line) {
                    removed.add(lineNumber);
                }
            });
        }
        assertEquals(Arrays.asList(3L, 4L), removed);
    }

    @Test
    public void distinctLimitFailsCleanly() {
        List<Supplier<LineStage>> stages = new ArrayList<>();
        stages.add(() -> new DedupeStage(false, 2));
        assertThrows(DistinctSet.LimitExceededException.class, () -> run("a\nb\nc\n", stages));
    }

    static List<Supplier<LineStage>> dedupe(final boolean keepBlank) {
        List<Supplier<LineStage>> stages = new ArrayList<>();
        stages.add(() -> new DedupeStage(keepBlank, 1000));
        return stages;
    }

    private static Result run(String input, List<Supplier<LineStage>> stages) throws IOException {
        return runWith(Pipeline.of(stages), input);
    }

    private static Result runWith(Pipeline pipeline, String input) throws IOException {
        final StringBuilder out = new StringBuilder();
        try (LineReader reader = reader(input)) {
            PipelineReport report = pipeline.run(reader, line -> out.append(line.text()), Pipeline.Listener.NONE);
            return new Result(out.toString(), report);
        }
    }

    private static LineReader reader(String input) {
        return LineReader.utf8(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
    }

    private static final class Result {
        final String output;
        final PipelineReport report;

        Result(String output, PipelineReport report) {
            this.output = output;
            this.report = report;
        }
    }
}
