package toolsuite.text;

/**
 * One line of text and the terminator that ended it: "\n", "\r\n", "\r", or ""
 * for a final line with no terminator. Keeping the terminator separate lets
 * transformations compare content while writing the original ending back out.
 */
public final class Line {

    private final String content;
    private final String terminator;

    public Line(String content, String terminator) {
        if (content == null || terminator == null) {
            throw new IllegalArgumentException("content and terminator must not be null");
        }
        this.content = content;
        this.terminator = terminator;
    }

    public String content() {
        return content;
    }

    public String terminator() {
        return terminator;
    }

    public boolean isBlank() {
        return content.trim().isEmpty();
    }

    public Line withContent(String newContent) {
        return new Line(newContent, terminator);
    }

    /** The exact text this line occupied in the source. */
    public String text() {
        return content + terminator;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof Line)) {
            return false;
        }
        Line that = (Line) other;
        return content.equals(that.content) && terminator.equals(that.terminator);
    }

    @Override
    public int hashCode() {
        return 31 * content.hashCode() + terminator.hashCode();
    }

    @Override
    public String toString() {
        return "Line[" + content + " | " + terminator.replace("\r", "\\r").replace("\n", "\\n") + "]";
    }
}
