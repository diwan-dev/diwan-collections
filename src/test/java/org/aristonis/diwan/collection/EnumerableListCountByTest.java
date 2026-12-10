// --- about start ---
// desc: Tests countBy() and countBy(Function) for counts, null keys and read-only results.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.aristonis.diwan.collection.MapFixtures.counted;
import static org.aristonis.diwan.collection.MapFixtures.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class EnumerableListCountByTest {

    @Test
    void countByWithoutKeyFunctionCountsEachElementInFirstSeenOrder() {
        EnumerableList<String> words = EnumerableList.make("a", "b", "a");

        EnumerableMap<String, Long> result = words.countBy();

        assertEquals(mapOf("a", 2L, "b", 1L), result);
    }

    @Test
    void countByWithKeyFunctionCountsElementsPerKey() {
        EnumerableList<String> words = EnumerableList.make("a", "bb", "c");

        EnumerableMap<Integer, Long> result = words.countBy(String::length);

        assertEquals(mapOf(1, 2L, 2, 1L), result);
    }

    @Test
    void countByCountsNullElementUnderNullKey() {
        EnumerableList<String> words = EnumerableList.make("a", null, "a");

        EnumerableMap<String, Long> result = words.countBy();

        assertEquals(mapOf("a", 2L, null, 1L), result);
    }

    @Test
    void countByCountsNullKeyReturnedByFunctionUnderNullKey() {
        EnumerableList<String> words = EnumerableList.make("a", "bb", "ccc");

        EnumerableMap<Integer, Long> result =
                words.countBy(s -> s.length() == 2 ? null : s.length());

        assertEquals(mapOf(1, 1L, null, 1L, 3, 1L), result);
    }

    @Test
    void countByRunsKeyFunctionOncePerElement() {
        MapFixtures.Counter counter = new MapFixtures.Counter();
        EnumerableList<String> words = EnumerableList.make("a", "bb", "a");

        words.countBy(counted(counter, String::length));

        assertEquals(3, counter.count);
        assertEquals(Arrays.asList("a", "bb", "a"), counter.arguments);
    }

    @Test
    void countByOnEmptyListReturnsEmptyMap() {
        EnumerableList<String> empty = EnumerableList.empty();

        EnumerableMap<String, Long> result = empty.countBy();

        assertEquals(new LinkedHashMap<String, Long>(), result);
    }

    @Test
    void countByWithKeyFunctionOnEmptyListReturnsEmptyMap() {
        EnumerableList<String> empty = EnumerableList.empty();

        EnumerableMap<Integer, Long> result = empty.countBy(String::length);

        assertEquals(new LinkedHashMap<Integer, Long>(), result);
    }

    @Test
    void countByWithKeyFunctionOnEmptyListDoesNotRunFunction() {
        MapFixtures.Counter counter = new MapFixtures.Counter();
        EnumerableList<String> empty = EnumerableList.empty();

        empty.countBy(counted(counter, String::length));

        assertEquals(0, counter.count);
    }

    @Test
    void countByWithNullKeyFunctionThrowsNullPointerExceptionNamingKey() {
        EnumerableList<String> words = EnumerableList.make("a");
        Function<String, String> nothing = null;

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> words.countBy(nothing));

        assertEquals("key", thrown.getMessage());
    }

    @Test
    void countByReturnsLongCounts() {
        EnumerableList<String> words = EnumerableList.make("a", "a");

        EnumerableMap<String, Long> result = words.countBy();

        assertEquals(Long.valueOf(2L), result.get("a"));
    }

    @Test
    void countByResultIsReadOnly() {
        EnumerableList<String> words = EnumerableList.make("a");
        EnumerableMap<String, Long> result = words.countBy();

        assertThrows(UnsupportedOperationException.class, () -> result.put("z", 1L));
    }

    @Test
    void countByWithKeyFunctionResultIsReadOnly() {
        EnumerableList<String> words = EnumerableList.make("a");
        EnumerableMap<Integer, Long> result = words.countBy(String::length);

        assertThrows(UnsupportedOperationException.class, () -> result.put(9, 1L));
    }

    @Test
    void countByResultPassedToOfReturnsSameInstance() {
        EnumerableList<String> words = EnumerableList.make("a");
        EnumerableMap<String, Long> result = words.countBy();

        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void countByBothFormsResolveWithoutAmbiguity() {
        EnumerableList<String> words = EnumerableList.make("a", "bb");

        Map<String, Long> plain = words.countBy();
        Map<Integer, Long> byLength = words.countBy(String::length);

        assertEquals(mapOf("a", 1L, "bb", 1L), plain);
        assertEquals(mapOf(1, 1L, 2, 1L), byLength);
    }
}
