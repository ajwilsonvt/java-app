package toolsuite.workbench;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import toolsuite.io.AtomicFileWriter;
import toolsuite.text.LineReader;
import toolsuite.text.Pipeline;
import toolsuite.text.PipelineReport;

/** Writes the transformed file atomically. Replacing any existing file needs confirmation. */
public final class Exporter {

    /** The question a caller must have answered yes to before an existing file is replaced. */
    public enum Risk { NONE, REPLACES_FILE, REPLACES_SOURCE }

    private Exporter() {
    }

    public static Risk risk(Path source, Path target) throws IOException {
        if (!Files.exists(target)) {
            return Risk.NONE;
        }
        return Files.isSameFile(source, target) ? Risk.REPLACES_SOURCE : Risk.REPLACES_FILE;
    }

    public static PipelineReport export(Path source, Pipeline pipeline, Path target, Risk confirmed)
            throws IOException {
        Risk actual = risk(source, target);
        if (actual != Risk.NONE && actual != confirmed) {
            throw new IllegalStateException("Replacing " + target + " was not confirmed.");
        }
        try (AtomicFileWriter out = AtomicFileWriter.open(target)) {
            PipelineReport report;
            // The source is closed before commit so that replacing it works everywhere.
            try (InputStream stream = Files.newInputStream(source); LineReader reader = LineReader.utf8(stream)) {
                report = pipeline.run(reader, line -> out.write(line.text()), Pipeline.Listener.NONE);
            }
            out.commit();
            return report;
        }
    }
}
