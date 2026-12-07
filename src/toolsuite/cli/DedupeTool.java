package toolsuite.cli;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import toolsuite.io.AtomicFileWriter;
import toolsuite.text.DedupeStage;
import toolsuite.text.DistinctSet;
import toolsuite.text.Line;
import toolsuite.text.LineReader;
import toolsuite.text.LineStage;
import toolsuite.text.MalformedTextException;
import toolsuite.text.Pipeline;
import toolsuite.text.PipelineReport;
import toolsuite.text.TrimTrailingStage;

/**
 * Menu entry for removing duplicate lines. It makes a streaming preview pass
 * that counts and samples removals, then a second identical pass that writes
 * the result atomically to a separate file.
 */
public final class DedupeTool implements Tool {

    static final long DISTINCT_LIMIT = 20_000_000L;
    private static final int PREVIEW_LINES = 10;

    private final Path workingDirectory;

    public DedupeTool(Path workingDirectory) {
        this.workingDirectory = workingDirectory;
    }

    @Override
    public String title() {
        return "Remove duplicate lines from a text file";
    }

    @Override
    public void run(Console console) throws IOException {
        FilePrompts files = new FilePrompts(console, workingDirectory);
        Path input = files.askInput("Text file to clean");
        if (input == null) {
            return;
        }
        boolean trim = console.confirm("Ignore trailing spaces when comparing lines?");
        boolean keepBlank = console.confirm("Keep every blank line (preserves paragraph spacing)?");
        Pipeline pipeline = buildPipeline(trim, keepBlank);

        try {
            PipelineReport preview = preview(console, pipeline, input);
            if (preview.removed() == 0 && preview.changed() == 0) {
                console.println("No duplicates found. Nothing to write.");
                return;
            }
            Path output = files.askOutput("Save cleaned text as", input);
            if (output == null) {
                console.println("Cancelled. Nothing was written.");
                return;
            }
            PipelineReport written = write(pipeline, input, output);
            console.println("Saved " + output + " (" + written + ").");
        } catch (MalformedTextException e) {
            console.println(e.getMessage() + ". No output was written.");
        } catch (DistinctSet.LimitExceededException e) {
            console.println(e.getMessage() + " No output was written.");
        }
    }

    static Pipeline buildPipeline(final boolean trim, final boolean keepBlank) {
        List<Supplier<LineStage>> stages = new ArrayList<>();
        if (trim) {
            stages.add(TrimTrailingStage::new);
        }
        stages.add(() -> new DedupeStage(keepBlank, DISTINCT_LIMIT));
        return Pipeline.of(stages);
    }

    private PipelineReport preview(final Console console, Pipeline pipeline, Path input) throws IOException {
        final List<String> samples = new ArrayList<>();
        PipelineReport report;
        try (InputStream stream = Files.newInputStream(input); LineReader reader = LineReader.utf8(stream)) {
            report = pipeline.run(reader, line -> { }, new Pipeline.Listener() {
                @Override
                public void removed(long lineNumber, Line line) {
                    if (samples.size() < PREVIEW_LINES) {
                        samples.add(String.format("  line %,d: %s", lineNumber, line.content()));
                    }
                }
            });
        }
        console.println("Preview: " + report + ".");
        if (!samples.isEmpty()) {
            console.println("First removals:");
            for (String sample : samples) {
                console.println(sample);
            }
        }
        return report;
    }

    static PipelineReport write(Pipeline pipeline, Path input, Path output) throws IOException {
        try (InputStream stream = Files.newInputStream(input);
             LineReader reader = LineReader.utf8(stream);
             AtomicFileWriter out = AtomicFileWriter.open(output)) {
            PipelineReport report = pipeline.run(reader, line -> out.write(line.text()), Pipeline.Listener.NONE);
            out.commit();
            return report;
        }
    }
}
