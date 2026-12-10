// --- about start ---
// desc: Tests the map factories of, adopt and empty: contents, order, copying and nulls.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class EnumerableMapFactoryTest {

    private static final String READ_ONLY_MESSAGE = "read-only";

    private static LinkedHashMap<String, Integer> abc() {
        LinkedHashMap<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        source.put("c", 3);
        return source;
    }

    @Test
    void ofReadsSizeEntriesAndKeyOrderOfALinkedHashMap() {
        LinkedHashMap<String, Integer> source = abc();

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertEquals(3, result.size());
        assertEquals(source, result);
        assertEquals(Arrays.asList("a", "b", "c"), new ArrayList<>(result.keySet()));
    }

    @Test
    void ofKeepsTheOrderOfANonAlphabeticSource() {
        LinkedHashMap<String, Integer> source = new LinkedHashMap<>();
        source.put("c", 3);
        source.put("a", 1);
        source.put("b", 2);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertEquals(Arrays.asList("c", "a", "b"), new ArrayList<>(result.keySet()));
    }

    @Test
    void ofKeepsTheOrderOfATreeMap() {
        TreeMap<String, Integer> source = new TreeMap<>(Collections.reverseOrder());
        source.put("a", 1);
        source.put("b", 2);
        source.put("c", 3);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertEquals(Arrays.asList("c", "b", "a"), new ArrayList<>(result.keySet()));
    }

    @Test
    void ofReadsTheSameEntriesOfAHashMap() {
        HashMap<String, Integer> source = new HashMap<>(abc());

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertEquals(source, result);
    }

    @Test
    void ofCopiesSoLaterChangesToTheSourceAreNotSeen() {
        LinkedHashMap<String, Integer> source = abc();
        LinkedHashMap<String, Integer> expected = abc();

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);
        source.put("d", 4);
        source.remove("a");

        assertEquals(expected, result);
    }

    @Test
    void ofOfAnEnumerableMapIsTheSameInstance() {
        EnumerableMap<String, Integer> first = EnumerableMap.of(abc());

        EnumerableMap<String, Integer> second = EnumerableMap.of(first);

        assertSame(first, second);
    }

    @Test
    void ofOfAnAdoptedMapIsADifferentInstanceThatDoesNotSeeLaterChanges() {
        LinkedHashMap<String, Integer> source = abc();
        LinkedHashMap<String, Integer> expected = abc();
        EnumerableMap<String, Integer> adopted = EnumerableMap.adopt(source);

        EnumerableMap<String, Integer> copy = EnumerableMap.of(adopted);
        source.put("d", 4);

        assertNotSame(adopted, copy);
        assertEquals(expected, copy);
    }

    @Test
    void ofKeepsANullKeyAndANullValue() {
        LinkedHashMap<String, String> source = new LinkedHashMap<>();
        source.put(null, "x");
        source.put("k", null);

        EnumerableMap<String, String> result = EnumerableMap.of(source);

        assertEquals(2, result.size());
        assertTrue(result.containsKey(null));
        assertEquals("x", result.get(null));
        assertTrue(result.containsKey("k"));
        assertNull(result.get("k"));
    }

    @Test
    void ofRejectsANullMapWithANamedNullPointerException() {
        NullPointerException thrown = assertThrows(NullPointerException.class,
                () -> EnumerableMap.of((Map<String, String>) null));

        assertEquals("entries", thrown.getMessage());
        assertEquals(NullPointerException.class, thrown.getClass());
    }

    @Test
    void adoptRejectsANullMapWithANamedNullPointerException() {
        NullPointerException thrown = assertThrows(NullPointerException.class,
                () -> EnumerableMap.adopt((Map<String, String>) null));

        assertEquals("entries", thrown.getMessage());
        assertEquals(NullPointerException.class, thrown.getClass());
    }

    @Test
    void adoptReadsTheSameEntriesInTheGivenOrder() {
        LinkedHashMap<String, Integer> source = new LinkedHashMap<>();
        source.put("c", 3);
        source.put("a", 1);
        source.put("b", 2);

        EnumerableMap<String, Integer> result = EnumerableMap.adopt(source);

        assertEquals(source, result);
        assertEquals(Arrays.asList("c", "a", "b"), new ArrayList<>(result.keySet()));
    }

    @Test
    void adoptedMapIsReadOnly() {
        EnumerableMap<String, Integer> result = EnumerableMap.adopt(abc());

        UnsupportedOperationException thrown = assertThrows(UnsupportedOperationException.class,
                () -> result.put("z", 26));

        assertEquals(READ_ONLY_MESSAGE, thrown.getMessage());
    }

    @Test
    void adoptOfAnEnumerableMapIsTheSameInstance() {
        EnumerableMap<String, Integer> first = EnumerableMap.of(abc());

        EnumerableMap<String, Integer> second = EnumerableMap.adopt(first);

        assertSame(first, second);
    }

    @Test
    void adoptOfAnAdoptedMapIsTheSameInstance() {
        EnumerableMap<String, Integer> first = EnumerableMap.adopt(abc());

        EnumerableMap<String, Integer> second = EnumerableMap.adopt(first);

        assertSame(first, second);
    }

    @Test
    void adoptOfALibraryResultIsTheSameInstance() {
        EnumerableMap<Integer, String> flipped = EnumerableMap.of(abc()).flip();

        EnumerableMap<Integer, String> adopted = EnumerableMap.adopt(flipped);

        assertSame(flipped, adopted);
    }

    @Test
    void adoptAcceptsATreeMap() {
        TreeMap<String, Integer> source = new TreeMap<>(abc());

        EnumerableMap<String, Integer> result = EnumerableMap.adopt(source);

        assertEquals(source, result);
        assertEquals(Arrays.asList("a", "b", "c"), new ArrayList<>(result.keySet()));
    }

    @Test
    void adoptAcceptsAHashMapWithANullKey() {
        HashMap<String, Integer> source = new HashMap<>();
        source.put(null, 7);
        source.put("a", 1);

        EnumerableMap<String, Integer> result = EnumerableMap.adopt(source);

        assertEquals(2, result.size());
        assertEquals(Integer.valueOf(7), result.get(null));
    }

    @Test
    void emptyHasNoEntries() {
        EnumerableMap<String, Integer> result = EnumerableMap.empty();

        assertTrue(result.isEmpty());
        assertEquals(0, result.size());
    }

    @Test
    void emptyIsReadOnly() {
        EnumerableMap<String, Integer> result = EnumerableMap.empty();

        UnsupportedOperationException thrown = assertThrows(UnsupportedOperationException.class,
                () -> result.put("a", 1));

        assertEquals(READ_ONLY_MESSAGE, thrown.getMessage());
    }

    @Test
    void emptyEqualsAnEmptyJdkMapInBothDirections() {
        EnumerableMap<String, Integer> result = EnumerableMap.empty();
        Map<String, Integer> jdkEmpty = Collections.emptyMap();

        assertEquals(jdkEmpty, result);
        assertEquals(result, jdkEmpty);
    }

    @Test
    void emptyGivesADifferentInstanceOnEachCall() {
        EnumerableMap<String, Integer> first = EnumerableMap.empty();
        EnumerableMap<String, Integer> second = EnumerableMap.empty();

        assertNotSame(first, second);
    }

    @Test
    void ofOfAnEmptyMapIsTheSameInstance() {
        EnumerableMap<String, Integer> empty = EnumerableMap.empty();

        EnumerableMap<String, Integer> result = EnumerableMap.of(empty);

        assertSame(empty, result);
    }
}
