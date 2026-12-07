package toolsuite.workbench;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import toolsuite.text.DedupeStage;
import toolsuite.text.LineStage;
import toolsuite.text.Pipeline;
import toolsuite.text.TrimTrailingStage;

/** Immutable description of one pipeline step, so a configuration can be stored and replayed. */
public record StageSpec(Kind kind, String argument) {

    public enum Kind {
        TRIM("Trim trailing spaces"),
        DEDUPE("Remove duplicate lines"),
        UPPERCASE("Uppercase"),
        LOWERCASE("Lowercase"),
        KEEP_CONTAINING("Keep lines containing"),
        DROP_CONTAINING("Remove lines containing");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public boolean needsArgument() {
            return this == KEEP_CONTAINING || this == DROP_CONTAINING;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    static final long DISTINCT_LIMIT = 2_000_000L;

    public StageSpec {
        argument = argument == null ? "" : argument;
        if (kind.needsArgument() && argument.isEmpty()) {
            throw new IllegalArgumentException(kind + " needs some text to look for.");
        }
    }

    public static StageSpec of(Kind kind) {
        return new StageSpec(kind, "");
    }

    private Supplier<LineStage> factory() {
        return switch (kind) {
            case TRIM -> TrimTrailingStage::new;
            case DEDUPE -> () -> new DedupeStage(false, DISTINCT_LIMIT);
            case UPPERCASE -> () -> line -> line.withContent(line.content().toUpperCase(Locale.ROOT));
            case LOWERCASE -> () -> line -> line.withContent(line.content().toLowerCase(Locale.ROOT));
            case KEEP_CONTAINING -> () -> line -> line.content().contains(argument) ? line : null;
            case DROP_CONTAINING -> () -> line -> line.content().contains(argument) ? null : line;
        };
    }

    public static Pipeline pipeline(List<StageSpec> specs) {
        return Pipeline.of(specs.stream().map(StageSpec::factory).toList());
    }

    @Override
    public String toString() {
        return kind.needsArgument() ? kind + " \"" + argument + "\"" : kind.toString();
    }
}
