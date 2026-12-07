package toolsuite.workbench;

import java.util.List;

/** A window of the edit script, and whether more input lines follow it. */
public record PreviewPage(long firstLine, List<Edit> edits, boolean hasMore) {
}
