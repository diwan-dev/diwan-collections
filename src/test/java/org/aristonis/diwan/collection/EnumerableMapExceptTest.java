// --- about start ---
// desc: Tests EnumerableMap.except, which drops the entries whose keys are listed.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.MapFixtures.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import org.junit.jupiter.api.Test;

class EnumerableMapExceptTest {

    @Test
    void exceptDropsTheEntriesWhoseKeysAreListed() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3));

        EnumerableMap<String, Integer> result = map.except(asList("b"));

        assertEquals(MapFixtures.<String, Integer>mapOf("a", 1, "c", 3), result);
    }

    @Test
    void exceptIgnoresKeysThatAreNotInTheMap() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3));

        EnumerableMap<String, Integer> result = map.except(asList("x", "y"));

        assertEquals(MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3), result);
    }

    @Test
    void exceptWithNoKeysReturnsANewMapEqualToTheReceiver() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3));

        EnumerableMap<String, Integer> result = map.except(Collections.emptyList());

        assertEquals(MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3), result);
        assertNotSame(map, result);
    }

    @Test
    void exceptRejectsNullKeysWithNullPointerExceptionNamingKeys() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a", 1));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> map.except(null));

        assertEquals("keys", error.getMessage());
    }

    @Test
    void exceptRejectsNullKeysOnAnEmptyMap() {
        EnumerableMap<String, Integer> empty = EnumerableMap.empty();

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> empty.except(null));

        assertEquals("keys", error.getMessage());
    }

    @Test
    void exceptDropsTheNullKeyWhenTheListHoldsNull() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf(null, 0, "a", 1));

        EnumerableMap<String, Integer> result = map.except(Collections.singleton(null));

        assertEquals(MapFixtures.<String, Integer>mapOf("a", 1), result);
    }

    @Test
    void exceptMatchesKeysAsPlainValuesAndNotAsDotPaths() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a.b", 1, "a", 2));

        EnumerableMap<String, Integer> result = map.except(asList("a.b"));

        assertEquals(MapFixtures.<String, Integer>mapOf("a", 2), result);
    }

    @Test
    void exceptReadsTheKeyIterableExactlyOnce() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3));
        MapFixtures.CountingIterable<String> keys =
                new MapFixtures.CountingIterable<>(asList("b", "c"));

        map.except(keys);

        assertEquals(1, keys.iteratorCalls);
    }

    @Test
    void exceptAcceptsTheValuesOfAMapWhoseValuesAreTheKeyType() {
        EnumerableMap<String, String> map = EnumerableMap.of(
                MapFixtures.<String, String>mapOf("a", "b", "b", "c"));

        EnumerableMap<String, String> result = map.except(map.values());

        assertEquals(MapFixtures.<String, String>mapOf("a", "b"), result);
    }

    @Test
    void exceptLeavesTheReceiverUnchanged() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3));

        map.except(asList("b"));

        assertEquals(MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3), map);
    }

    @Test
    void exceptReturnsAReadOnlyMap() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a", 1, "b", 2));
        EnumerableMap<String, Integer> result = map.except(asList("b"));

        assertThrows(UnsupportedOperationException.class, () -> result.put("z", 9));
    }

    @Test
    void ofReturnsTheSameInstanceWhenGivenAnExceptResult() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a", 1, "b", 2));
        EnumerableMap<String, Integer> result = map.except(asList("b"));

        assertSame(result, EnumerableMap.of(result));
    }
}
