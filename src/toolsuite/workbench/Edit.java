package toolsuite.workbench;

/** One entry of the edit script. The after text is null for a removed line. */
public record Edit(long lineNumber, Kind kind, String before, String after) {

    public enum Kind { KEPT, CHANGED, REMOVED }
}
