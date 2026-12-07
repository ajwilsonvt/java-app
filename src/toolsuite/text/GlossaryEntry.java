package toolsuite.text;

/** A term and its definition, written as one tab-separated row. */
public final class GlossaryEntry {

    private final String term;
    private final String definition;

    public GlossaryEntry(String term, String definition) {
        this.term = term;
        this.definition = definition;
    }

    public String term() {
        return term;
    }

    public String definition() {
        return definition;
    }

    /** Formats the entry as a TSV row, escaping backslash, tab, CR and LF. */
    public String toTsvRow() {
        return escape(term) + "\t" + escape(definition) + "\n";
    }

    static String escape(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\':
                    out.append("\\\\");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                default:
                    out.append(c);
            }
        }
        return out.toString();
    }
}
