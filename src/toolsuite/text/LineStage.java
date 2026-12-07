package toolsuite.text;

/**
 * One step of a line pipeline. A stage may keep a line, rewrite its content, or
 * remove it, but never reorders lines. Stages may hold state (such as the lines
 * already seen), so a fresh instance is created for every pass over the input.
 */
public interface LineStage {

    /** Returns the line to keep (possibly rewritten), or null to remove it. */
    Line apply(Line line);
}
