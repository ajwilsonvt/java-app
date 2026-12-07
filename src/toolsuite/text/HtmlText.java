package toolsuite.text;

/** Turns the raw text between two HTML tags into plain, single-spaced text. */
final class HtmlText {

    private HtmlText() {
    }

    /** Decodes common entities and collapses whitespace runs to single spaces. */
    static String normalize(CharSequence raw) {
        String decoded = decodeEntities(raw);
        StringBuilder out = new StringBuilder(decoded.length());
        boolean space = false;
        for (int i = 0; i < decoded.length(); i++) {
            char c = decoded.charAt(i);
            if (Character.isWhitespace(c) || c == ' ') {
                space = out.length() > 0;
            } else {
                if (space) {
                    out.append(' ');
                    space = false;
                }
                out.append(c);
            }
        }
        return out.toString();
    }

    private static String decodeEntities(CharSequence raw) {
        StringBuilder out = new StringBuilder(raw.length());
        int i = 0;
        while (i < raw.length()) {
            char c = raw.charAt(i);
            int semicolon = c == '&' ? indexOf(raw, ';', i + 1, i + 12) : -1;
            String decoded = semicolon > 0 ? decodeEntity(raw.subSequence(i + 1, semicolon).toString()) : null;
            if (decoded == null) {
                out.append(c);
                i++;
            } else {
                out.append(decoded);
                i = semicolon + 1;
            }
        }
        return out.toString();
    }

    private static String decodeEntity(String name) {
        switch (name) {
            case "amp":
                return "&";
            case "lt":
                return "<";
            case "gt":
                return ">";
            case "quot":
                return "\"";
            case "apos":
            case "#39":
                return "'";
            case "nbsp":
                return " ";
            default:
                return decodeNumeric(name);
        }
    }

    private static String decodeNumeric(String name) {
        try {
            int codePoint;
            if (name.startsWith("#x") || name.startsWith("#X")) {
                codePoint = Integer.parseInt(name.substring(2), 16);
            } else if (name.startsWith("#")) {
                codePoint = Integer.parseInt(name.substring(1));
            } else {
                return null;
            }
            return Character.isValidCodePoint(codePoint) ? new String(Character.toChars(codePoint)) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int indexOf(CharSequence text, char target, int from, int limit) {
        int end = Math.min(text.length(), limit);
        for (int i = from; i < end; i++) {
            if (text.charAt(i) == target) {
                return i;
            }
        }
        return -1;
    }
}
