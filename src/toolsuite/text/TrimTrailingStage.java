package toolsuite.text;

/** Strips trailing spaces and tabs so lines that differ only by them compare equal. */
public final class TrimTrailingStage implements LineStage {

    @Override
    public Line apply(Line line) {
        String content = line.content();
        int end = content.length();
        while (end > 0 && (content.charAt(end - 1) == ' ' || content.charAt(end - 1) == '\t')) {
            end--;
        }
        return end == content.length() ? line : line.withContent(content.substring(0, end));
    }
}
