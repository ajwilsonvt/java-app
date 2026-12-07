package toolsuite.cli;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import toolsuite.io.AtomicFileWriter;
import toolsuite.text.DistinctSet;
import toolsuite.text.GlossaryEntry;
import toolsuite.text.GlossaryExtractor;
import toolsuite.text.GlossaryReport;
import toolsuite.text.LineReader;
import toolsuite.text.MalformedTextException;

/** Menu entry that turns a saved flashcard page into a tab-separated glossary. */
public final class GlossaryTool implements Tool {

    private static final long DISTINCT_LIMIT = 5_000_000L;
    private static final int PREVIEW_ENTRIES = 5;

    private final Path workingDirectory;

    public GlossaryTool(Path workingDirectory) {
        this.workingDirectory = workingDirectory;
    }

    @Override
    public String title() {
        return "Extract words and definitions from a saved flashcard page";
    }

    @Override
    public void run(Console console) throws IOException {
        FilePrompts files = new FilePrompts(console, workingDirectory);
        Path input = files.askInput("Saved HTML page");
        if (input == null) {
            return;
        }
        GlossaryExtractor extractor = askExtractor(console);
        if (extractor == null) {
            return;
        }
        try {
            final List<GlossaryEntry> samples = new ArrayList<>();
            GlossaryReport preview = extract(extractor, input, entry -> {
                if (samples.size() < PREVIEW_ENTRIES) {
                    samples.add(entry);
                }
            });
            console.println("Preview: " + preview + ".");
            for (GlossaryEntry entry : samples) {
                console.println("  " + entry.term() + "  ->  " + entry.definition());
            }
            if (preview.written() == 0) {
                console.println("No entries found for that language. Nothing to write.");
                return;
            }
            Path output = files.askOutput("Save glossary (TSV) as", input);
            if (output == null) {
                console.println("Cancelled. Nothing was written.");
                return;
            }
            GlossaryReport written;
            try (AtomicFileWriter out = AtomicFileWriter.open(output)) {
                written = extract(extractor, input, entry -> out.write(entry.toTsvRow()));
                out.commit();
            }
            console.println("Saved " + output + " (" + written + ").");
        } catch (MalformedTextException e) {
            console.println("Input is not valid UTF-8. No output was written.");
        } catch (DistinctSet.LimitExceededException e) {
            console.println(e.getMessage() + " No output was written.");
        }
    }

    private static GlossaryExtractor askExtractor(Console console) throws IOException {
        while (true) {
            String reply = console.ask("Language code of the entries [en]: ");
            if (reply == null) {
                return null;
            }
            try {
                return new GlossaryExtractor(reply.isEmpty() ? "en" : reply, DISTINCT_LIMIT);
            } catch (IllegalArgumentException e) {
                console.println(e.getMessage());
            }
        }
    }

    private static GlossaryReport extract(GlossaryExtractor extractor, Path input, GlossaryExtractor.Sink sink)
            throws IOException {
        try (InputStream stream = Files.newInputStream(input); Reader reader = LineReader.strictUtf8(stream)) {
            return extractor.extract(reader, sink);
        }
    }
}
