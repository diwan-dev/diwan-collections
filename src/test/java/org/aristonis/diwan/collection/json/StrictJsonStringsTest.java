// --- about start ---
// desc: Tests the string writing of StrictJsonEncoder: exact escape bytes, lowercase hex, raw
//     slash and non-ASCII, locale independence, and invalid surrogates that leak no text.
// --- about end ---
package org.aristonis.diwan.collection.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import org.aristonis.diwan.contracts.error.DiwanContractsErrorCode;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonInvalidTextException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

class StrictJsonStringsTest {

    private static final String MARKER = "LEAKMARKER";
    private static final String HIGH = "\uD800";
    private static final String LOW = "\uDC00";
    private static final String EXPECTED_ALL =
            "\"a\\\"b\\\\c\\n\\t\\r\\b\\f\\u0001\\u001f/\u007f\u00e9\u20ac\u2028\u2029\"";
    private static final String INPUT_ALL =
            "a\"b\\c\n\t\r\b\f\u0001\u001f/\u007f\u00e9\u20ac\u2028\u2029";

    private final StrictJsonEncoder encoder = new StrictJsonEncoder();

    private static Map<String, Object> valueMap(String value) {
        return Collections.<String, Object>singletonMap("k", value);
    }

    private static Map<String, Object> keyMap(String key) {
        return Collections.<String, Object>singletonMap(key, "v");
    }

    private static String printedTrace(Throwable error) {
        StringWriter sink = new StringWriter();
        error.printStackTrace(new PrintWriter(sink));
        return sink.toString();
    }

    private void assertInvalidText(Object input) {
        DiwanContractsJsonInvalidTextException error =
                assertThrows(DiwanContractsJsonInvalidTextException.class,
                        () -> encoder.encode(input));
        assertEquals(DiwanContractsErrorCode.JSON_INVALID_TEXT, error.errorCode());
        String trace = printedTrace(error);
        assertFalse(trace.contains(MARKER));
        assertFalse(trace.contains(HIGH));
        assertFalse(trace.contains(LOW));
        assertFalse(error.getMessage().contains(MARKER));
        assertFalse(error.getMessage().contains(HIGH));
        assertFalse(error.getMessage().contains(LOW));
    }

    @Test
    void escapesQuoteBackslashControlsAndKeepsOthersRaw() {
        assertEquals(EXPECTED_ALL, encoder.encode(INPUT_ALL));
    }

    @Test
    void controlCharsUseLowercaseHex() {
        assertEquals("\"\\u001b\"", encoder.encode("\u001b"));
        assertEquals("\"\\u001f\"", encoder.encode("\u001f"));
        assertEquals("\"\\u0000\"", encoder.encode("\u0000"));
    }

    @Test
    void mapKeysAreEscapedLikeValues() {
        assertEquals("{\"a\\nb\":\"c\\td\"}",
                encoder.encode(Collections.<String, Object>singletonMap("a\nb", "c\td")));
    }

    @Test
    void prettyOutputEscapesTheSameWay() {
        assertEquals("{\n  \"k\": " + EXPECTED_ALL + "\n}",
                encoder.encodePretty(valueMap(INPUT_ALL)));
    }

    @Test
    void slashDelAndNonAsciiAreRaw() {
        String raw = "/\u007f\u00e9\u20ac\u2028\u2029";
        assertEquals("\"" + raw + "\"", encoder.encode(raw));
    }

    @Test
    void scriptTagIsWrittenRaw() {
        assertEquals("\"</script>\"", encoder.encode("</script>"));
    }

    @Test
    void emptyStringIsTwoQuotes() {
        assertEquals("\"\"", encoder.encode(""));
    }

    @Test
    void validSurrogatePairIsWrittenRaw() {
        String pair = "\uD83D\uDE00";
        assertEquals("\"x" + pair + "y\"", encoder.encode("x" + pair + "y"));
    }

    @Test
    void loneHighSurrogateInValueFails() {
        assertInvalidText(valueMap(MARKER + HIGH));
    }

    @Test
    void loneLowSurrogateInValueFails() {
        assertInvalidText(valueMap(MARKER + LOW + "a"));
    }

    @Test
    void reversedPairInValueFails() {
        assertInvalidText(valueMap(MARKER + LOW + HIGH));
    }

    @Test
    void highSurrogateAtEndOfValueFails() {
        assertInvalidText(valueMap("a" + MARKER + HIGH));
    }

    @Test
    void highSurrogateFollowedByOrdinaryCharInValueFails() {
        assertInvalidText(valueMap(HIGH + "a" + MARKER));
    }

    @Test
    void loneHighSurrogateInKeyFails() {
        assertInvalidText(keyMap(MARKER + HIGH));
    }

    @Test
    void loneLowSurrogateInKeyFails() {
        assertInvalidText(keyMap(MARKER + LOW));
    }

    @Test
    void reversedPairInKeyFails() {
        assertInvalidText(keyMap(MARKER + LOW + HIGH));
    }

    @Test
    void highSurrogateAtEndOfKeyFails() {
        assertInvalidText(keyMap("a" + MARKER + HIGH));
    }

    @Test
    void highSurrogateFollowedByOrdinaryCharInKeyFails() {
        assertInvalidText(keyMap(HIGH + "a" + MARKER));
    }

    @Test
    void topLevelLoneSurrogateStringFails() {
        assertInvalidText(MARKER + HIGH);
    }

    @Test
    @ResourceLock(Resources.LOCALE)
    void outputIsTheSameUnderTurkishAndArabicDefaultLocales() {
        Locale saved = Locale.getDefault();
        try {
            Locale[] locales = {Locale.forLanguageTag("tr-TR"), Locale.forLanguageTag("ar")};
            for (Locale locale : locales) {
                Locale.setDefault(locale);
                assertEquals(EXPECTED_ALL, encoder.encode(INPUT_ALL));
                assertEquals("\"\\u001b\"", encoder.encode("\u001b"));
                assertEquals("\"\\u001f\"", encoder.encode("\u001f"));
            }
        } finally {
            Locale.setDefault(saved);
        }
    }
}
