package toolsuite.text;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Streams lines from a reader through an ordered list of stages into a sink,
 * holding one line in memory at a time.
 *
 * Stages are supplied by factories rather than instances, so each run starts
 * with fresh stage state. That lets the same pipeline make a counting preview
 * pass and then an identical writing pass.
 */
public final class Pipeline {

    /** Receives each kept line. */
    public interface LineSink {
        void accept(Line line) throws IOException;
    }

    /** Observes the effect of the pipeline on individual lines. */
    public interface Listener {
        Listener NONE = new Listener() {
        };

        /** Called for each line that leaves the pipeline exactly as it entered. */
        default void unchanged(long lineNumber, Line line) {
        }

        default void removed(long lineNumber, Line line) {
        }

        default void changed(long lineNumber, Line before, Line after) {
        }
    }

    private final List<Supplier<LineStage>> stageFactories;

    private Pipeline(List<Supplier<LineStage>> stageFactories) {
        this.stageFactories = Collections.unmodifiableList(new ArrayList<>(stageFactories));
    }

    public static Pipeline of(List<Supplier<LineStage>> stageFactories) {
        return new Pipeline(stageFactories);
    }

    /** Runs every line from the reader through the stages; the caller owns closing both ends. */
    public PipelineReport run(LineReader reader, LineSink sink, Listener listener) throws IOException {
        List<LineStage> stages = new ArrayList<>(stageFactories.size());
        for (Supplier<LineStage> factory : stageFactories) {
            stages.add(factory.get());
        }
        long read = 0;
        long kept = 0;
        long changed = 0;
        Line original;
        while ((original = reader.next()) != null) {
            read++;
            Line current = original;
            for (LineStage stage : stages) {
                current = stage.apply(current);
                if (current == null) {
                    break;
                }
            }
            if (current == null) {
                listener.removed(read, original);
                continue;
            }
            if (!current.content().equals(original.content())) {
                changed++;
                listener.changed(read, original, current);
            } else {
                listener.unchanged(read, original);
            }
            kept++;
            sink.accept(current);
        }
        return new PipelineReport(read, kept, read - kept, changed);
    }
}
