// --- about start ---
// desc: Tests that the keyed EnumerableMap.countBy counts entries per key as Long.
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
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;

class EnumerableMapCountByTest {

    private static EnumerableMap<String, Integer> fourValues() {
        Map<String, Integer> source = MapFixtures.mapOf("a", 1, "b", 2, "c", 3, "d", 4);
        return EnumerableMap.of(source);
    }

    @Test
    void countByGroupsEntriesByKeyWithLongCounts() {
        EnumerableMap<String, Integer> source = fourValues();
        BiFunction<Integer, String, Integer> parity = (value, key) -> value % 2;
        Map<Integer, Long> expected = new LinkedHashMap<>();
        expected.put(1, 2L);
        expected.put(0, 2L);

        EnumerableMap<Integer, Long> result = source.countBy(parity);

        assertEquals(expected, result);
    }

    @Test
    void countByReturnsKeysInFirstSeenOrder() {
        EnumerableMap<String, Integer> source = fourValues();
        BiFunction<Integer, String, Integer> parity = (value, key) -> value % 2;

        EnumerableMap<Integer, Long> result = source.countBy(parity);

        assertEquals(Arrays.asList(1, 0), new ArrayList<>(result.keySet()));
    }

    @Test
    void countByPassesValueThenKeyToTheFunction() {
        EnumerableMap<String, Integer> source = fourValues();
        MapFixtures.Counter counter = new MapFixtures.Counter();
        BiFunction<Integer, String, Integer> parity =
                MapFixtures.counted(counter, (Integer value, String key) -> value % 2);

        source.countBy(parity);

        assertEquals(Arrays.asList(1, "a", 2, "b", 3, "c", 4, "d"), counter.arguments);
    }

    @Test
    void countByCallsTheFunctionOncePerEntry() {
        EnumerableMap<String, Integer> source = fourValues();
        MapFixtures.Counter counter = new MapFixtures.Counter();
        BiFunction<Integer, String, Integer> parity =
                MapFixtures.counted(counter, (Integer value, String key) -> value % 2);

        source.countBy(parity);

        assertEquals(4, counter.count);
    }

    @Test
    void countByCountsANullKeyUnderNullKey() {
        Map<String, Integer> source = MapFixtures.mapOf("a", 1, "b", 2, "c", 3);
        EnumerableMap<String, Integer> receiver = EnumerableMap.of(source);
        BiFunction<Integer, String, Integer> nullForTwo =
                (value, key) -> value == 2 ? null : value % 2;
        Map<Integer, Long> expected = new LinkedHashMap<>();
        expected.put(1, 2L);
        expected.put(null, 1L);

        EnumerableMap<Integer, Long> result = receiver.countBy(nullForTwo);

        assertEquals(expected, result);
    }

    @Test
    void countByOnEmptyReceiverReturnsEmptyMapWithoutCallingTheFunction() {
        EnumerableMap<String, Integer> empty = EnumerableMap.empty();
        MapFixtures.Counter counter = new MapFixtures.Counter();
        BiFunction<Integer, String, Integer> parity =
                MapFixtures.counted(counter, (Integer value, String key) -> value % 2);

        EnumerableMap<Integer, Long> result = empty.countBy(parity);

        assertTrue(result.isEmpty());
        assertEquals(0, counter.count);
    }

    @Test
    void countByValuesAreLongNumbers() {
        EnumerableMap<String, Integer> source = fourValues();
        BiFunction<Integer, String, Integer> parity = (value, key) -> value % 2;

        EnumerableMap<Integer, Long> result = source.countBy(parity);

        assertEquals(2L, result.get(1));
    }

    @Test
    void countByWithNullFunctionThrowsNullPointerExceptionNamingKey() {
        EnumerableMap<String, Integer> source = fourValues();
        BiFunction<Integer, String, Integer> nothing = null;

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> source.countBy(nothing));

        assertEquals("key", thrown.getMessage());
    }

    @Test
    void countByResultIsReadOnly() {
        EnumerableMap<String, Integer> source = fourValues();
        BiFunction<Integer, String, Integer> parity = (value, key) -> value % 2;
        EnumerableMap<Integer, Long> result = source.countBy(parity);

        assertThrows(UnsupportedOperationException.class, () -> result.put(9, 9L));
    }

    @Test
    void ofOnCountByResultReturnsTheSameInstance() {
        EnumerableMap<String, Integer> source = fourValues();
        BiFunction<Integer, String, Integer> parity = (value, key) -> value % 2;
        EnumerableMap<Integer, Long> result = source.countBy(parity);

        assertSame(result, EnumerableMap.of(result));
    }
}
