// --- about start ---
// desc: Tests EnumerableMap.flip: values become keys.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EnumerableMapFlipTest {

    @Test
    void flipMapsEachValueToAKeyInKeyOrder() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        Map<Integer, String> expected = new LinkedHashMap<>();
        expected.put(1, "a");
        expected.put(2, "b");

        EnumerableMap<Integer, String> flipped = EnumerableMap.of(source).flip();

        assertEquals(expected, flipped);
        assertEquals(Arrays.asList(1, 2), new ArrayList<>(flipped.keySet()));
    }

    @Test
    void flipKeepsTheLastKeyWhenTwoKeysShareAValue() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 1);
        source.put("c", 2);
        Map<Integer, String> expected = new LinkedHashMap<>();
        expected.put(1, "b");
        expected.put(2, "c");

        EnumerableMap<Integer, String> flipped = EnumerableMap.of(source).flip();

        assertEquals(expected, flipped);
    }

    @Test
    void flipKeepsTheFirstPositionOfARepeatedValue() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 1);
        source.put("c", 2);

        EnumerableMap<Integer, String> flipped = EnumerableMap.of(source).flip();

        assertEquals(Arrays.asList(1, 2), new ArrayList<>(flipped.keySet()));
    }

    @Test
    void flipTurnsANullValueIntoANullKey() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", null);

        EnumerableMap<Integer, String> flipped = EnumerableMap.of(source).flip();

        assertTrue(flipped.containsKey(null));
        assertEquals("a", flipped.get(null));
    }

    @Test
    void flipOfAnEmptyMapIsEmpty() {
        Map<String, Integer> source = new LinkedHashMap<>();

        EnumerableMap<Integer, String> flipped = EnumerableMap.of(source).flip();

        assertTrue(flipped.isEmpty());
    }

    @Test
    void flipLeavesTheReceiverUnchanged() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        expected.put("b", 2);
        EnumerableMap<String, Integer> receiver = EnumerableMap.of(source);

        receiver.flip();

        assertEquals(expected, receiver);
    }

    @Test
    void flipOfAFlipRestoresEntriesWhenValuesAreDistinct() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        EnumerableMap<String, Integer> receiver = EnumerableMap.of(source);

        EnumerableMap<String, Integer> twice = receiver.flip().flip();

        assertEquals(source, twice);
    }

    @Test
    void flipResultRejectsPut() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        EnumerableMap<Integer, String> flipped = EnumerableMap.of(source).flip();

        assertThrows(UnsupportedOperationException.class, () -> flipped.put(3, "c"));
    }

    @Test
    void ofReturnsTheSameInstanceForAFlipResult() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        EnumerableMap<Integer, String> flipped = EnumerableMap.of(source).flip();

        assertSame(flipped, EnumerableMap.of(flipped));
    }

    @Test
    void flipDoesNotCoerceIntegerAndLongValuesIntoOneKey() {
        Map<String, Number> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 1L);
        Map<Number, String> expected = new LinkedHashMap<>();
        expected.put(1, "a");
        expected.put(1L, "b");

        EnumerableMap<Number, String> flipped = EnumerableMap.of(source).flip();

        assertEquals(expected, flipped);
        assertEquals(2, flipped.size());
    }
}
