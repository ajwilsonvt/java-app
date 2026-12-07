package toolsuite.text;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.CharacterCodingException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts term/definition pairs from flashcard pages saved as HTML.
 *
 * Input format: each term and each definition is the text of an element whose
 * class list contains "lang-<code>", for example
 * {@code <span class="card-text lang-en">ephemeral</span>}. Matching elements
 * alternate term, definition, term, definition. Markup inside the text, other
 * languages and everything else on the page are ignored.
 *
 * The scanner reads one character at a time and holds at most one tag and one
 * text run, so arbitrarily large pages are processed in bounded memory.
 */
public final class GlossaryExtractor {

    /** Receives each extracted entry. */
    public interface Sink {
        void accept(GlossaryEntry entry) throws IOException;
    }

    private static final int MAX_TAG_CHARS = 8 * 1024;
    private static final int MAX_TEXT_CHARS = 16 * 1024;
    private static final Pattern CLASS_ATTRIBUTE =
            Pattern.compile("\\bclass\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')", Pattern.CASE_INSENSITIVE);

    private final String languageClass;
    private final long distinctLimit;

    public GlossaryExtractor(String languageCode, long distinctLimit) {
        if (languageCode == null || !languageCode.matches("[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8})*")) {
            throw new IllegalArgumentException("Language code must look like en, fr or pt-BR.");
        }
        this.languageClass = "lang-" + languageCode.toLowerCase(Locale.ROOT);
        this.distinctLimit = distinctLimit;
    }

    /** Streams entries to the sink; duplicate terms keep their first definition. */
    public GlossaryReport extract(Reader in, Sink sink) throws IOException {
        DistinctSet terms = new DistinctSet(distinctLimit);
        StringBuilder tag = new StringBuilder();
        StringBuilder text = new StringBuilder();
        boolean inTag = false;
        boolean capturing = false;
        String pendingTerm = null;
        long matched = 0;
        long written = 0;
        long duplicates = 0;

        int c;
        while ((c = read(in)) != -1) {
            if (inTag) {
                if (c == '>') {
                    inTag = false;
                    capturing = opensLanguageElement(tag);
                    text.setLength(0);
                } else if (tag.length() < MAX_TAG_CHARS) {
                    tag.append((char) c);
                }
                continue;
            }
            if (c == '<') {
                if (capturing) {
                    capturing = false;
                    String value = HtmlText.normalize(text);
                    if (!value.isEmpty()) {
                        matched++;
                        if (pendingTerm == null) {
                            pendingTerm = value;
                        } else {
                            if (terms.add(pendingTerm.toLowerCase(Locale.ROOT))) {
                                sink.accept(new GlossaryEntry(pendingTerm, value));
                                written++;
                            } else {
                                duplicates++;
                            }
                            pendingTerm = null;
                        }
                    }
                }
                inTag = true;
                tag.setLength(0);
                continue;
            }
            if (capturing && text.length() < MAX_TEXT_CHARS) {
                text.append((char) c);
            }
        }
        return new GlossaryReport(matched, written, duplicates, pendingTerm != null);
    }

    private boolean opensLanguageElement(CharSequence tag) {
        if (tag.length() == 0 || tag.charAt(0) == '/' || tag.charAt(0) == '!') {
            return false;
        }
        Matcher matcher = CLASS_ATTRIBUTE.matcher(tag);
        if (!matcher.find()) {
            return false;
        }
        String classes = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
        for (String name : classes.trim().split("\\s+")) {
            if (name.equalsIgnoreCase(languageClass)) {
                return true;
            }
        }
        return false;
    }

    private static int read(Reader in) throws IOException {
        try {
            return in.read();
        } catch (CharacterCodingException e) {
            throw new MalformedTextException(0, e);
        }
    }
}
