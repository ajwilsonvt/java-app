package toolsuite.text;

import static toolsuite.testing.Assert.assertEquals;
import static toolsuite.testing.Assert.assertThrows;
import static toolsuite.testing.Assert.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import toolsuite.testing.Test;

public class GlossaryExtractorTest {

    private static final String PAGE = ""
            + "<html><body><div class=\"set\">\n"
            + "<span class=\"card-text lang-en\">ephemeral</span>\n"
            + "<span class=\"card-text lang-en\">lasting a very\n   short time</span>\n"
            + "<span class=\"card-text lang-fr\">éphémère</span>\n"
            + "<span class='lang-en card-text'>R&amp;D</span>\n"
            + "<span class=\"lang-en\">research &#x26; development&nbsp;</span>\n"
            + "<span class=\"lang-en\">Ephemeral</span><span class=\"lang-en\">duplicate entry</span>\n"
            + "<span class=\"lang-en\">orphan</span>\n"
            + "</div></body></html>";

    @Test
    public void extractsPairsInOrder() throws IOException {
        List<GlossaryEntry> entries = new ArrayList<>();
        GlossaryReport report = extractor("en").extract(new StringReader(PAGE), entries::add);
        assertEquals(2, entries.size());
        assertEquals("ephemeral", entries.get(0).term());
        assertEquals("lasting a very short time", entries.get(0).definition());
        assertEquals("R&D", entries.get(1).term());
        assertEquals("research & development", entries.get(1).definition());
        assertEquals(1L, report.duplicateTerms());
        assertTrue(report.unpairedTrailingTerm(), "trailing term without a definition is reported");
    }

    @Test
    public void filtersByLanguage() throws IOException {
        List<GlossaryEntry> entries = new ArrayList<>();
        extractor("fr").extract(new StringReader(PAGE), entries::add);
        assertEquals(0, entries.size());
    }

    @Test
    public void escapesTsvSpecialCharacters() {
        assertEquals("a\\tb\tline\\nnext \\\\ end\n", new GlossaryEntry("a\tb", "line\nnext \\ end").toTsvRow());
    }

    @Test
    public void rejectsImplausibleLanguageCodes() {
        assertThrows(IllegalArgumentException.class, () -> extractor("en\"><script"));
        assertThrows(IllegalArgumentException.class, () -> extractor(""));
    }

    private static GlossaryExtractor extractor(String language) {
        return new GlossaryExtractor(language, 1000);
    }
}
