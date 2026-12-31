// --- about start ---
// desc: Tests the keyed groupBy: groups are typed read-only EnumerableList values.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.aristonis.diwan.collection.MapFixtures.Counter;
import org.junit.jupiter.api.Test;

class EnumerableMapGroupByTest {

    private static EnumerableMap<String, Integer> abcd() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        source.put("c", 3);
        source.put("d", 4);
        return EnumerableMap.of(source);
    }

    @Test
    void groupsByTheFunctionResultInFirstSeenKeyOrder() {
        EnumerableMap<String, Integer> map = abcd();

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                map.groupBy((k, v) -> v % 2);

        Map<Integer, List<Integer>> expected = new LinkedHashMap<>();
        expected.put(1, asList(1, 3));
        expected.put(0, asList(2, 4));
        assertEquals(expected, result);
        assertEquals(asList(1, 0), new ArrayList<>(result.keySet()));
    }

    @Test
    void everyGroupIsTypedAsAnEnumerableList() {
        EnumerableMap<String, Integer> map = abcd();

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                map.groupBy((k, v) -> v % 2);

        EnumerableList<Integer> odd = result.get(1);
        assertEquals(asList(3, 1), result.get(1).sortedBy(x -> -x));
        assertEquals(asList(1, 3), odd);
    }

    @Test
    void functionGetsKeyThenValueAndRunsOncePerEntry() {
        Counter counter = new Counter();
        EnumerableMap<String, Integer> map = abcd();

        map.groupBy(MapFixtures.counted(counter, (String k, Integer v) -> v % 2));

        assertEquals(4, counter.count);
        assertEquals(asList("a", 1, "b", 2, "c", 3, "d", 4), counter.arguments);
    }

    @Test
    void nullKeyFromFunctionGroupsUnderNullKey() {
        EnumerableMap<String, Integer> map = abcd();

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                map.groupBy((k, v) -> v == 2 ? null : v % 2);

        Map<Integer, List<Integer>> expected = new LinkedHashMap<>();
        expected.put(1, asList(1, 3));
        expected.put(null, asList(2));
        expected.put(0, asList(4));
        assertEquals(expected, result);
        assertEquals(asList(2), result.get(null));
    }

    @Test
    void groupsAreReadOnly() {
        EnumerableMap<Integer, EnumerableList<Integer>> result =
                abcd().groupBy((k, v) -> v % 2);

        assertThrows(UnsupportedOperationException.class, () -> result.get(1).add(9));
        assertEquals(asList(1, 3), result.get(1));
    }

    @Test
    void groupsAreNotBuiltByTheListHookOfTheReceiverValues() {
        Counting<Integer> hooked = new Counting<>(asList(1, 2, 3, 4));
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", hooked.get(0));
        source.put("b", hooked.get(1));
        source.put("c", hooked.get(2));
        source.put("d", hooked.get(3));

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                EnumerableMap.of(source).groupBy((k, v) -> v % 2);

        assertFalse(result.get(1) instanceof Counting);
        assertEquals(0, hooked.newListCalls());
        assertEquals(asList(1, 3), result.get(1));
    }

    @Test
    void emptyReceiverGivesEmptyMapAndNoCall() {
        Counter counter = new Counter();
        EnumerableMap<String, Integer> empty = EnumerableMap.empty();

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                empty.groupBy(MapFixtures.counted(counter, (String k, Integer v) -> v % 2));

        assertEquals(Collections.emptyMap(), result);
        assertEquals(0, counter.count);
    }

    @Test
    void nullFunctionThrowsNamingKey() {
        EnumerableMap<String, Integer> map = abcd();

        NullPointerException e = assertThrows(NullPointerException.class,
                () -> map.groupBy(null));

        assertEquals("key", e.getMessage());
    }

    @Test
    void outerMapIsReadOnlyAndOfReturnsTheSameInstance() {
        EnumerableMap<Integer, EnumerableList<Integer>> result =
                abcd().groupBy((k, v) -> v % 2);

        assertThrows(UnsupportedOperationException.class,
                () -> result.put(5, EnumerableList.make(1)));
        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void ofOnAGroupReturnsTheSameInstance() {
        EnumerableMap<Integer, EnumerableList<Integer>> result =
                abcd().groupBy((k, v) -> v % 2);

        EnumerableList<Integer> group = result.get(1);

        assertSame(group, EnumerableList.of(group));
        assertNull(result.get(7));
    }

    @Test
    void theKeyParameterReceivesTheKeyWhenKeysAndValuesShareAType() {
        EnumerableMap<String, String> source = EnumerableMap.of(
                MapFixtures.<String, String>mapOf("key-a", "value-1", "key-b", "value-2"));

        EnumerableMap<String, EnumerableList<String>> result =
                source.groupBy((key, value) -> key);

        assertEquals(asList("key-a", "key-b"), new ArrayList<>(result.keySet()));
        assertEquals(asList("value-1"), result.get("key-a"));
    }
}
