// --- about start ---
// desc: Tests Enumerable.groupBy(key, value): mapped groups in first-seen key order, kept nulls and key types, call order, null functions, no newList hook, no change to the source and read-only results.
// outline: mappedGroups, keyOrder, keyTypes, nullKeysAndValues, callOrder, emptyAndSingle, nullFunctions, hookNotCalled, sourceUnchanged, readOnlyResult
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.LazyFixtures.assertReadOnly;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.junit.jupiter.api.Test;

class EnumerableGroupByValueTest {

    private record Item(int id, String name) {
    }

    private static EnumerableList<Item> items() {
        return EnumerableList.of(asList(
                new Item(1, "A"), new Item(2, "B"), new Item(3, "C"), new Item(4, "B")));
    }

    @Test
    void groupByKeyAndValueGivesMappedGroups() {
        EnumerableMap<String, EnumerableList<Integer>> result =
                items().groupBy(Item::name, Item::id);

        Map<String, List<Integer>> expected = new LinkedHashMap<>();
        expected.put("A", asList(1));
        expected.put("B", asList(2, 4));
        expected.put("C", asList(3));
        assertEquals(3, result.size());
        assertEquals(expected, result);
        assertReadOnly(result.get("B"));
    }

    @Test
    void keysComeBackInFirstSeenOrderAndValuesKeepSourceOrder() {
        EnumerableList<Integer> source = EnumerableList.of(asList(10, 2, 1, 0, 10, 1));

        EnumerableMap<Integer, EnumerableList<String>> result =
                source.groupBy(i -> i, i -> "v" + i);

        assertEquals(4, result.size());
        assertEquals(asList(10, 2, 1, 0), new ArrayList<>(result.keySet()));
        assertEquals(asList("v10", "v10"), result.get(10));
        assertEquals(asList("v1", "v1"), result.get(1));
    }

    @Test
    void integerLongAndStringKeysStayThreeKeys() {
        EnumerableList<Object> source = EnumerableList.of(asList(1, 1L, "1"));

        EnumerableMap<Object, EnumerableList<Object>> result = source.groupBy(x -> x, x -> x);

        Map<Object, List<Object>> expected = new LinkedHashMap<>();
        expected.put(1, asList((Object) 1));
        expected.put(1L, asList((Object) 1L));
        expected.put("1", asList((Object) "1"));
        assertEquals(3, result.size());
        assertEquals(expected, result);
        assertEquals(asList(1, 1L, "1"), new ArrayList<>(result.keySet()));
    }

    @Test
    void textKeysStayAsGivenAndInOrder() {
        EnumerableList<String> source = EnumerableList.of(asList("01", "-1", "10", "2"));

        EnumerableMap<String, EnumerableList<Integer>> result =
                source.groupBy(s -> s, String::length);

        assertEquals(4, result.size());
        assertEquals(asList("01", "-1", "10", "2"), new ArrayList<>(result.keySet()));
        assertEquals(asList(2), result.get("01"));
        assertEquals(asList(1), result.get("2"));
    }

    @Test
    void aNullKeyGetsItsOwnGroupAndNullValuesAreKept() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2, 3, 4));

        EnumerableMap<String, EnumerableList<Integer>> result = source.groupBy(
                i -> i % 2 == 0 ? null : "odd", i -> i == 3 ? null : i * 10);

        Map<String, List<Integer>> expected = new LinkedHashMap<>();
        expected.put("odd", asList(10, null));
        expected.put(null, asList(20, 40));
        assertEquals(2, result.size());
        assertEquals(expected, result);
        assertEquals(asList("odd", null), new ArrayList<>(result.keySet()));
    }

    @Test
    void keyFunctionRunsBeforeValueFunctionOncePerElementInSourceOrder() {
        EnumerableList<Integer> source = EnumerableList.of(asList(5, 6, 7));
        List<String> calls = new ArrayList<>();

        EnumerableMap<Integer, EnumerableList<Integer>> result = source.groupBy(
                i -> {
                    calls.add("k" + i);
                    return i % 2;
                },
                i -> {
                    calls.add("v" + i);
                    return i;
                });

        assertEquals(asList("k5", "v5", "k6", "v6", "k7", "v7"), calls);
        assertEquals(2, result.size());
    }

    @Test
    void anEmptySourceGivesAnEmptyMapAndOneElementGivesOneGroup() {
        EnumerableList<Integer> empty = EnumerableList.of(new ArrayList<Integer>());
        EnumerableList<Integer> single = EnumerableList.of(asList(7));

        EnumerableMap<Integer, EnumerableList<Integer>> none = empty.groupBy(i -> i, i -> i);
        EnumerableMap<Integer, EnumerableList<Integer>> one = single.groupBy(i -> i, i -> i + 1);

        assertEquals(0, none.size());
        assertTrue(none.isEmpty());
        assertEquals(1, one.size());
        assertEquals(asList(8), one.get(7));
    }

    @Test
    void aNullFunctionThrowsNamingItOnAFullAndAnEmptySource() {
        EnumerableList<Integer> full = EnumerableList.of(asList(1, 2));
        EnumerableList<Integer> empty = EnumerableList.of(new ArrayList<Integer>());

        for (EnumerableList<Integer> source : asList(full, empty)) {
            NullPointerException noKey = assertThrows(NullPointerException.class,
                    () -> source.groupBy(null, i -> i));
            NullPointerException noValue = assertThrows(NullPointerException.class,
                    () -> source.groupBy(i -> i, null));
            assertEquals("key", noKey.getMessage());
            assertEquals("value", noValue.getMessage());
        }
    }

    @Test
    void aHookedListNeverCallsNewListForTheValueFormButDoesForTheKeyForm() {
        Counting<Integer> list = HookedListFixtures.counting(1, 2, 3, 4);

        EnumerableMap<Integer, EnumerableList<Integer>> mapped =
                list.groupBy(i -> i % 2, i -> i * 10);

        assertEquals(2, mapped.size());
        assertEquals(0, list.newListCalls());
        Class<?> plain = EnumerableList.make(1).getClass();
        assertEquals(plain, mapped.get(1).getClass());

        list.groupBy(i -> i % 2);

        assertEquals(2, list.newListCalls());
    }

    @Test
    void changingTheSourceAfterTheCallLeavesTheResultUnchanged() {
        List<String> backing = new ArrayList<>(asList("a", "bb", "cc", "d"));
        EnumerableList<String> source = EnumerableList.of(backing);

        EnumerableMap<Integer, EnumerableList<String>> result =
                source.groupBy(String::length, s -> s + "!");
        Map<Integer, List<String>> before = new LinkedHashMap<>();
        before.put(1, asList("a!", "d!"));
        before.put(2, asList("bb!", "cc!"));
        assertEquals(before, result);
        backing.set(0, "1");
        backing.remove(3);
        backing.remove(2);

        assertEquals(before, result);
    }

    @Test
    void probingTheResultLeavesTheSourceUnchanged() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2, 3, 4, 5, 6));
        List<Integer> copy = new ArrayList<>(source);
        EnumerableMap<Integer, EnumerableList<Integer>> result =
                source.groupBy(i -> i % 2, i -> i);

        assertReadOnly(result);

        assertEquals(copy, source);
    }

    @Test
    void theResultAndEveryGroupRefuseEveryMutation() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2, 3, 4, 5, 6));

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                source.groupBy(i -> i % 2, i -> i * 10);

        Map<Integer, List<Integer>> expected = new LinkedHashMap<>();
        expected.put(1, asList(10, 30, 50));
        expected.put(0, asList(20, 40, 60));
        assertEquals(2, result.size());
        assertEquals(expected, result);
        assertEquals(asList(1, 0), new ArrayList<>(result.keySet()));
        assertReadOnly(result);
        for (EnumerableList<Integer> group : result.values()) {
            assertReadOnly(group);
        }
    }
}
