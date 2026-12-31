// --- about start ---
// desc: Tests the pretty and compact layout of StrictJsonEncoder: exact bytes, empty containers
//     and nested Jsonable text kept unchanged.
// --- about end ---
package org.aristonis.diwan.collection.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StrictJsonPrettyTest {

    private final StrictJsonEncoder encoder = new StrictJsonEncoder();

    private static Map<String, Object> sample() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("a", 1);
        map.put("b", Arrays.asList(1, 2));
        map.put("c", new LinkedHashMap<String, Object>());
        map.put("d", new ArrayList<Object>());
        return map;
    }

    @Test
    void prettyUsesTwoSpacesAndNoTrailingNewline() {
        String expected = "{\n  \"a\": 1,\n  \"b\": [\n    1,\n    2\n  ],\n"
            + "  \"c\": {},\n  \"d\": []\n}";

        assertEquals(expected, encoder.encodePretty(sample()));
    }

    @Test
    void compactHasNoWhitespace() {
        assertEquals("{\"a\":1,\"b\":[1,2],\"c\":{},\"d\":[]}", encoder.encode(sample()));
    }

    @Test
    void emptyTopLevelContainersStayEmpty() {
        assertEquals("{}", encoder.encodePretty(new LinkedHashMap<String, Object>()));
        assertEquals("[]", encoder.encodePretty(new ArrayList<Object>()));
        assertEquals("{}", encoder.encode(new LinkedHashMap<String, Object>()));
        assertEquals("[]", encoder.encode(new ArrayList<Object>()));
    }

    @Test
    void nestedJsonableTextStaysCompactAndUnchanged() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("x", JsonFixtures.jsonableWithText("[1, 2]"));

        assertEquals("{\n  \"x\": [1, 2]\n}", encoder.encodePretty(map));
    }
}
