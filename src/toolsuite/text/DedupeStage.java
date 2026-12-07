package toolsuite.text;

/**
 * Removes every line whose content has already appeared, keeping the first
 * occurrence in its original position. Lines are compared by content only, so
 * "a\n" and "a\r\n" are duplicates.
 */
public final class DedupeStage implements LineStage {

    private final DistinctSet seen;
    private final boolean keepBlankLines;

    /**
     * @param keepBlankLines when true, blank lines are always kept so paragraph
     *        spacing survives; when false they are deduplicated like any other line
     * @param distinctLimit the most distinct lines to remember before failing
     */
    public DedupeStage(boolean keepBlankLines, long distinctLimit) {
        this.seen = new DistinctSet(distinctLimit);
        this.keepBlankLines = keepBlankLines;
    }

    @Override
    public Line apply(Line line) {
        if (keepBlankLines && line.isBlank()) {
            return line;
        }
        return seen.add(line.content()) ? line : null;
    }
}
