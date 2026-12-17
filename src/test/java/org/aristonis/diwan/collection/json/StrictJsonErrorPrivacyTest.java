// --- about start ---
// desc: Tests that no StrictJsonEncoder failure leaks a value, key or number: message, context
//     values and the full printed trace hold none of the marker text, in encode and encodePretty.
// outline: StrictJsonErrorPrivacyTest, SecretValue
// --- about end ---
package org.aristonis.diwan.collection.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.aristonis.diwan.contracts.error.DiwanContractsErrorCode;
import org.aristonis.diwan.contracts.error.ErrorCode;
import org.aristonis.diwan.contracts.support.DiwanContractsJsonEncodingException;
import org.junit.jupiter.api.Test;

class StrictJsonErrorPrivacyTest {

    private static final String MARKER = "SECRET-7731";
    private static final String KEY_MARKER = "SECRET-KEY-7731";
    private static final String NUMBER_MARKER = "77317731";
    private static final int TOO_DEEP_LEVELS = 513;

    private final StrictJsonEncoder encoder = new StrictJsonEncoder();

    /** A value whose text form is the marker, so any leak of the value shows up. */
    private static final class SecretValue {
        @Override
        public String toString() {
            return MARKER;
        }
    }

    private static String printedTrace(Throwable error) {
        StringWriter sink = new StringWriter();
        error.printStackTrace(new PrintWriter(sink));
        return sink.toString();
    }

    private static Object tooDeepInput() {
        List<Object> outer = JsonFixtures.deepList(TOO_DEEP_LEVELS);
        List<Object> current = outer;
        while (current.get(0) instanceof List) {
            @SuppressWarnings("unchecked")
            List<Object> next = (List<Object>) current.get(0);
            current = next;
        }
        current.set(0, MARKER);
        return outer;
    }

    private static Object unsupportedInput() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("a", MARKER);
        map.put("b", new SecretValue());
        return map;
    }

    private static Object notFiniteInput() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("a", MARKER);
        map.put("b", Double.NaN);
        return map;
    }

    private static Object keyNotStringInput() {
        Map<Object, Object> map = new LinkedHashMap<>();
        map.put(Integer.valueOf(NUMBER_MARKER), MARKER);
        return map;
    }

    private static Object invalidTextInput() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(KEY_MARKER, MARKER + "\uD800");
        return map;
    }

    private static void assertNoLeak(
            DiwanContractsJsonEncodingException error, ErrorCode expected) {
        assertEquals(expected, error.errorCode());
        List<String> texts = new ArrayList<>();
        texts.add(String.valueOf(error.getMessage()));
        for (Map.Entry<String, Object> entry : error.context().entrySet()) {
            texts.add(entry.getKey());
            texts.add(String.valueOf(entry.getValue()));
        }
        texts.add(printedTrace(error));
        for (String text : texts) {
            assertNotNull(text);
            for (String marker : Arrays.asList(MARKER, KEY_MARKER, NUMBER_MARKER, "SECRET")) {
                assertFalse(text.contains(marker), "leaked " + marker + " in: " + text);
            }
        }
    }

    private void assertBothModes(Object input, ErrorCode expected) {
        List<Function<Object, String>> modes =
                Arrays.<Function<Object, String>>asList(encoder::encode, encoder::encodePretty);
        for (Function<Object, String> mode : modes) {
            DiwanContractsJsonEncodingException error =
                    assertThrows(DiwanContractsJsonEncodingException.class,
                            () -> mode.apply(input));
            assertNoLeak(error, expected);
        }
    }

    @Test
    void unsupportedTypeLeaksNoValue() {
        assertBothModes(unsupportedInput(), DiwanContractsErrorCode.JSON_UNSUPPORTED_TYPE);
    }

    @Test
    void notFiniteNumberLeaksNoNeighbourValue() {
        assertBothModes(notFiniteInput(), DiwanContractsErrorCode.JSON_NOT_FINITE);
    }

    @Test
    void nonStringKeyLeaksNoKeyOrNumber() {
        assertBothModes(keyNotStringInput(), DiwanContractsErrorCode.JSON_KEY_NOT_STRING);
    }

    @Test
    void invalidTextLeaksNoTextOrKey() {
        assertBothModes(invalidTextInput(), DiwanContractsErrorCode.JSON_INVALID_TEXT);
    }

    @Test
    void tooDeepNestingLeaksNoLeaf() {
        assertBothModes(tooDeepInput(), DiwanContractsErrorCode.JSON_TOO_DEEP);
    }
}
