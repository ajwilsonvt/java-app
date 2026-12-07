package toolsuite.text;

/** Exact counts from one glossary extraction. */
public final class GlossaryReport {

    private final long matchedElements;
    private final long written;
    private final long duplicateTerms;
    private final boolean unpairedTrailingTerm;

    public GlossaryReport(long matchedElements, long written, long duplicateTerms, boolean unpairedTrailingTerm) {
        this.matchedElements = matchedElements;
        this.written = written;
        this.duplicateTerms = duplicateTerms;
        this.unpairedTrailingTerm = unpairedTrailingTerm;
    }

    public long matchedElements() {
        return matchedElements;
    }

    public long written() {
        return written;
    }

    public long duplicateTerms() {
        return duplicateTerms;
    }

    public boolean unpairedTrailingTerm() {
        return unpairedTrailingTerm;
    }

    @Override
    public String toString() {
        String summary = String.format("%,d entries, %,d duplicate terms skipped", written, duplicateTerms);
        return unpairedTrailingTerm ? summary + ", last term had no definition" : summary;
    }
}
