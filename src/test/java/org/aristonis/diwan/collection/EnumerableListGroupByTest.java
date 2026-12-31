// --- about start ---
// desc: Tests list groupBy: typed read-only groups in first-seen key order.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.MapFixtures.Counter;
import org.junit.jupiter.api.Test;

class EnumerableListGroupByTest {

    @Test
    void groupsByTheKeyInFirstSeenKeyOrder() {
        EnumerableList<String> list = EnumerableList.make("bb", "a", "cc", "d");

        EnumerableMap<Integer, EnumerableList<String>> result = list.groupBy(String::length);

        Map<Integer, List<String>> expected = new LinkedHashMap<>();
        expected.put(2, asList("bb", "cc"));
        expected.put(1, asList("a", "d"));
        assertEquals(expected, result);
        assertEquals(asList(2, 1), new ArrayList<>(result.keySet()));
    }

    @Test
    void everyGroupIsTypedAsAnEnumerableList() {
        EnumerableList<String> list = EnumerableList.make("bb", "a", "cc", "d");

        EnumerableMap<Integer, EnumerableList<String>> result = list.groupBy(String::length);

        assertEquals(asList("cc", "bb"), result.get(2).sortedBy(s -> s, SortDirection.DESC));
        assertEquals(asList("a", "d"), result.get(1).sortedBy(s -> s));
    }

    @Test
    void nullKeysGroupUnderANullKeyInListOrder() {
        EnumerableList<String> list = EnumerableList.make("a", "bb", "c", "dd");

        EnumerableMap<Integer, EnumerableList<String>> result =
                list.groupBy(s -> s.length() == 2 ? null : s.length());

        Map<Integer, List<String>> expected = new LinkedHashMap<>();
        expected.put(1, asList("a", "c"));
        expected.put(null, asList("bb", "dd"));
        assertEquals(expected, result);
        assertEquals(asList("bb", "dd"), result.get(null));
    }

    @Test
    void emptyListGivesAnEmptyMapAndCallsNothing() {
        Counter counter = new Counter();
        EnumerableList<String> list = EnumerableList.make();

        EnumerableMap<Integer, EnumerableList<String>> result =
                list.groupBy(MapFixtures.counted(counter, String::length));

        assertTrue(result.isEmpty());
        assertEquals(0, counter.count);
    }

    @Test
    void functionRunsOncePerElementInOrder() {
        Counter counter = new Counter();
        EnumerableList<String> list = EnumerableList.make("bb", "a", "cc", "d");

        list.groupBy(MapFixtures.counted(counter, String::length));

        assertEquals(4, counter.count);
        assertEquals(asList("bb", "a", "cc", "d"), counter.arguments);
    }

    @Test
    void nullFunctionThrowsNamingKey() {
        EnumerableList<String> list = EnumerableList.make("a");

        NullPointerException e = assertThrows(NullPointerException.class,
                () -> list.groupBy(null));

        assertEquals("key", e.getMessage());
    }

    @Test
    void nullFunctionThrowsNamingKeyOnAnEmptyList() {
        EnumerableList<String> list = EnumerableList.make();

        NullPointerException e = assertThrows(NullPointerException.class,
                () -> list.groupBy(null));

        assertEquals("key", e.getMessage());
    }

    @Test
    void groupsAreReadOnlyAndOfReturnsTheSameInstance() {
        EnumerableList<String> list = EnumerableList.make("bb", "a", "cc", "d");

        EnumerableMap<Integer, EnumerableList<String>> result = list.groupBy(String::length);

        EnumerableList<String> group = result.get(2);
        assertThrows(UnsupportedOperationException.class, () -> group.add("x"));
        assertSame(group, EnumerableList.of(group));
        assertEquals(asList("bb", "cc"), group);
    }

    @Test
    void outerMapIsReadOnlyAndOfReturnsTheSameInstance() {
        EnumerableList<String> list = EnumerableList.make("bb", "a", "cc", "d");

        EnumerableMap<Integer, EnumerableList<String>> result = list.groupBy(String::length);

        assertThrows(UnsupportedOperationException.class,
                () -> result.put(9, EnumerableList.make("x")));
        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void groupsOfAPlainListArePlainLibraryLists() {
        EnumerableList<String> list = EnumerableList.make("bb", "a", "cc", "d");

        EnumerableMap<Integer, EnumerableList<String>> result = list.groupBy(String::length);

        Class<?> plain = EnumerableList.make("x").getClass();
        assertEquals(plain, result.get(2).getClass());
        assertEquals(plain, result.get(1).getClass());
    }

    @Test
    void nullElementsAreKeptInsideAGroup() {
        EnumerableList<String> list = EnumerableList.make("a", null, "b", null);

        EnumerableMap<Boolean, EnumerableList<String>> result =
                list.groupBy(s -> s == null);

        Map<Boolean, List<String>> expected = new LinkedHashMap<>();
        expected.put(false, asList("a", "b"));
        expected.put(true, asList(null, null));
        assertEquals(expected, result);
    }

    @Test
    void listIsUnchangedAfterGrouping() {
        EnumerableList<String> list = EnumerableList.make("bb", "a", "cc", "d");

        list.groupBy(String::length);

        assertEquals(asList("bb", "a", "cc", "d"), list);
    }
}
