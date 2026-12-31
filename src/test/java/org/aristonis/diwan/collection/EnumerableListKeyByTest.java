// --- about start ---
// desc: Tests the list keyBy: the keyed map keeps the last element per key and is read-only.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.function.Function;
import org.aristonis.diwan.collection.MapFixtures.Counter;
import org.junit.jupiter.api.Test;

class EnumerableListKeyByTest {

    private record Tag(String name) {
    }

    @Test
    void laterElementReplacesValueAndKeepsFirstKeyPosition() {
        EnumerableList<String> list = EnumerableList.make("ab", "c", "de");

        EnumerableMap<Integer, String> result = list.keyBy(String::length);

        assertEquals(MapFixtures.mapOf(2, "de", 1, "c"), result);
        assertEquals(asList(2, 1), new ArrayList<>(result.keySet()));
    }

    @Test
    void uniqueKeysKeepEveryElementInListOrder() {
        EnumerableList<String> list = EnumerableList.make("b", "a", "c");

        EnumerableMap<String, String> result = list.keyBy(s -> s);

        assertEquals(MapFixtures.mapOf("b", "b", "a", "a", "c", "c"), result);
        assertEquals(asList("b", "a", "c"), new ArrayList<>(result.keySet()));
    }

    @Test
    void keyFunctionRunsOncePerElementInOrder() {
        Counter counter = new Counter();
        Function<String, Integer> key = MapFixtures.counted(counter, String::length);
        EnumerableList<String> list = EnumerableList.make("ab", "c", "de");

        list.keyBy(key);

        assertEquals(3, counter.count);
        assertEquals(asList("ab", "c", "de"), counter.arguments);
    }

    @Test
    void keyFunctionDoesNotRunOnEmptyList() {
        Counter counter = new Counter();
        Function<String, Integer> key = MapFixtures.counted(counter, String::length);
        EnumerableList<String> empty = EnumerableList.make();

        EnumerableMap<Integer, String> result = empty.keyBy(key);

        assertEquals(0, counter.count);
        assertEquals(MapFixtures.mapOf(), result);
    }

    @Test
    void nullKeyIsKeptAsAKey() {
        EnumerableList<String> list = EnumerableList.make("x", "ab");

        EnumerableMap<Integer, String> result =
                list.keyBy(s -> "x".equals(s) ? null : s.length());

        assertEquals(MapFixtures.mapOf(null, "x", 2, "ab"), result);
    }

    @Test
    void objectKeyIsFoundByAnEqualInstance() {
        EnumerableList<String> list = EnumerableList.make("apple", "avocado", "banana");

        EnumerableMap<Tag, String> result =
                list.keyBy(s -> new Tag(s.substring(0, 1)));

        assertEquals("avocado", result.get(new Tag("a")));
    }

    @Test
    void keyByWithNullKeyFunctionThrowsNamedNullPointerException() {
        EnumerableList<String> list = EnumerableList.make("ab");

        NullPointerException e = assertThrows(NullPointerException.class,
                () -> list.keyBy(null));

        assertEquals("key", e.getMessage());
    }

    @Test
    void keyByWithNullKeyFunctionOnEmptyListThrowsNamedNullPointerException() {
        EnumerableList<String> empty = EnumerableList.make();

        NullPointerException e = assertThrows(NullPointerException.class,
                () -> empty.keyBy(null));

        assertEquals("key", e.getMessage());
    }

    @Test
    void keyByResultRejectsWritesAsReadOnly() {
        EnumerableList<String> list = EnumerableList.make("ab");
        EnumerableMap<Integer, String> result = list.keyBy(String::length);

        assertThrows(UnsupportedOperationException.class, () -> result.put(9, "z"));
    }

    @Test
    void ofReturnsTheSameKeyByResultInstance() {
        EnumerableList<String> list = EnumerableList.make("ab");
        EnumerableMap<Integer, String> result = list.keyBy(String::length);

        assertSame(result, EnumerableMap.of(result));
    }
}
