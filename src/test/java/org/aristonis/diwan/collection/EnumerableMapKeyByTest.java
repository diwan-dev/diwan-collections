// --- about start ---
// desc: Tests the keyed EnumerableMap.keyBy: key and value arguments, duplicates, null keys.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;

class EnumerableMapKeyByTest {

    private static EnumerableMap<String, Integer> twoValues() {
        Map<String, Integer> source = MapFixtures.mapOf("a", 1, "b", 2);
        return EnumerableMap.of(source);
    }

    @Test
    void keyByBuildsKeysFromKeyAndValue() {
        EnumerableMap<String, Integer> source = twoValues();
        BiFunction<String, Integer, String> keyFn = (key, value) -> key + value;
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a1", 1);
        expected.put("b2", 2);

        EnumerableMap<String, Integer> result = source.keyBy(keyFn);

        assertEquals(expected, result);
    }

    @Test
    void keyByPassesKeyThenValueToTheFunction() {
        EnumerableMap<String, Integer> source = twoValues();
        MapFixtures.Counter counter = new MapFixtures.Counter();
        BiFunction<String, Integer, String> keyFn =
                MapFixtures.counted(counter, (String key, Integer value) -> key + value);

        source.keyBy(keyFn);

        assertEquals(Arrays.asList("a", 1, "b", 2), counter.arguments);
    }

    @Test
    void keyByCallsTheFunctionOncePerEntry() {
        EnumerableMap<String, Integer> source = twoValues();
        MapFixtures.Counter counter = new MapFixtures.Counter();
        BiFunction<String, Integer, String> keyFn =
                MapFixtures.counted(counter, (String key, Integer value) -> key + value);

        source.keyBy(keyFn);

        assertEquals(2, counter.count);
    }

    @Test
    void keyByLaterDuplicateReplacesValueAndKeepsFirstPosition() {
        Map<String, Integer> source = MapFixtures.mapOf("a", 1, "b", 2, "c", 3);
        BiFunction<String, Integer, String> keyFn = (key, value) -> value == 2 ? "j" : "k";
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("k", 3);
        expected.put("j", 2);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source).keyBy(keyFn);

        assertEquals(expected, result);
    }

    @Test
    void keyByKeepsANullKeyReturnedByTheFunction() {
        EnumerableMap<String, Integer> source = twoValues();
        BiFunction<String, Integer, String> keyFn =
                (key, value) -> value == 1 ? null : "b" + value;
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put(null, 1);
        expected.put("b2", 2);

        EnumerableMap<String, Integer> result = source.keyBy(keyFn);

        assertEquals(expected, result);
    }

    @Test
    void keyByOnEmptyReceiverReturnsEmptyMapWithoutCallingTheFunction() {
        EnumerableMap<String, Integer> source = EnumerableMap.empty();
        MapFixtures.Counter counter = new MapFixtures.Counter();
        BiFunction<String, Integer, String> keyFn =
                MapFixtures.counted(counter, (String key, Integer value) -> key + value);

        EnumerableMap<String, Integer> result = source.keyBy(keyFn);

        assertTrue(result.isEmpty());
        assertEquals(0, counter.count);
    }

    @Test
    void keyByWithNullFunctionThrowsNullPointerExceptionNamingKey() {
        EnumerableMap<String, Integer> source = twoValues();
        BiFunction<String, Integer, String> nothing = null;

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> source.keyBy(nothing));

        assertEquals("key", thrown.getMessage());
    }

    @Test
    void keyByWithNullFunctionOnEmptyReceiverThrowsNullPointerExceptionNamingKey() {
        EnumerableMap<String, Integer> source = EnumerableMap.empty();
        BiFunction<String, Integer, String> nothing = null;

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> source.keyBy(nothing));

        assertEquals("key", thrown.getMessage());
    }

    @Test
    void keyByLeavesTheReceiverUnchanged() {
        EnumerableMap<String, Integer> source = twoValues();
        BiFunction<String, Integer, String> keyFn = (key, value) -> key + value;
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        expected.put("b", 2);

        source.keyBy(keyFn);

        assertEquals(expected, source);
    }

    @Test
    void keyByResultIsReadOnly() {
        EnumerableMap<String, Integer> source = twoValues();
        BiFunction<String, Integer, String> keyFn = (key, value) -> key + value;
        EnumerableMap<String, Integer> result = source.keyBy(keyFn);

        assertThrows(UnsupportedOperationException.class, () -> result.put("z", 9));
    }

    @Test
    void ofOnKeyByResultReturnsTheSameInstance() {
        EnumerableMap<String, Integer> source = twoValues();
        BiFunction<String, Integer, String> keyFn = (key, value) -> key + value;
        EnumerableMap<String, Integer> result = source.keyBy(keyFn);

        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void keyByGivesTheKeyFirstWhenKeysAndValuesShareAType() {
        EnumerableMap<String, String> source =
                EnumerableMap.of(MapFixtures.<String, String>mapOf("key-a", "value-1"));

        EnumerableMap<String, String> result = source.keyBy((key, value) -> key + "|" + value);

        assertEquals(MapFixtures.<String, String>mapOf("key-a|value-1", "value-1"), result);
    }
}
