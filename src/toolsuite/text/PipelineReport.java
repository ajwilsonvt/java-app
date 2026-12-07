package toolsuite.text;

/** Exact line counts from one pipeline run. */
public final class PipelineReport {

    private final long read;
    private final long kept;
    private final long removed;
    private final long changed;

    public PipelineReport(long read, long kept, long removed, long changed) {
        this.read = read;
        this.kept = kept;
        this.removed = removed;
        this.changed = changed;
    }

    public long read() {
        return read;
    }

    public long kept() {
        return kept;
    }

    public long removed() {
        return removed;
    }

    public long changed() {
        return changed;
    }

    @Override
    public String toString() {
        return String.format("%,d lines read, %,d kept, %,d removed, %,d changed", read, kept, removed, changed);
    }
}
