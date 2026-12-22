// --- about start ---
// desc: Tests the public EnumerableMap and keyed EnumerableList API.
// outline: map factories, values, flip, sortKeys, sortKeys(Comparator), mergeWith, union, only,
//   except, filter, mapWithKeys, keyBy, groupBy; list countBy, flip, mapWithKeys, keyBy, groupBy
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ExternalEnumerableMapTest {

    @Test
    void ofCopiesEntriesInSourceOrder() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("b", 2);
        source.put("a", 1);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("b", 2);
        expected.put("a", 1);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertEquals(expected, result);
    }

    @Test
    void adoptExposesEntriesOfTheGivenMap() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);

        EnumerableMap<String, Integer> result = EnumerableMap.adopt(source);

        assertEquals(expected, result);
    }

    @Test
    void emptyHasNoEntries() {
        EnumerableMap<String, Integer> result = EnumerableMap.empty();

        assertEquals(Collections.emptyMap(), result);
    }

    @Test
    void putOnResultThrowsUnsupportedOperationException() {
        EnumerableMap<String, Integer> result = EnumerableMap.of(Collections.singletonMap("a", 1));

        assertThrows(UnsupportedOperationException.class, () -> result.put("b", 2));
    }

    @Test
    void valuesReturnsValuesInMapOrder() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("b", 2);
        source.put("a", 1);
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        EnumerableList<Integer> result = map.values();

        assertEquals(Arrays.asList(2, 1), result);
    }

    @Test
    void flipSwapsKeysAndValues() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        Map<Integer, String> expected = new LinkedHashMap<>();
        expected.put(1, "a");
        expected.put(2, "b");
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        EnumerableMap<Integer, String> result = map.flip();

        assertEquals(expected, result);
    }

    @Test
    void sortKeysAscendingOrdersByKey() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("b", 1);
        source.put("a", 2);
        source.put("c", 3);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 2);
        expected.put("b", 1);
        expected.put("c", 3);
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        EnumerableMap<String, Integer> result = map.sortKeys();

        assertEquals(expected, result);
    }

    /** A generated map: keys are the characters of {@code keys}, values count from 1. */
    private static MapFixtures.RecordingMap<String, Integer> recording(String keys) {
        return new MapFixtures.RecordingMap<String, Integer>(keys.length(),
                position -> String.valueOf(keys.charAt(position)),
                key -> keys.indexOf(key) + 1);
    }

    private static Map<String, Integer> plain(String keys) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (char key : keys.toCharArray()) {
            map.put(String.valueOf(key), keys.indexOf(key) + 1);
        }
        return map;
    }

    @Test
    void sortKeysWithComparatorOrdersAnOfMapAndAnAdoptedMap() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("c", 3);
        expected.put("b", 1);
        expected.put("a", 2);

        EnumerableMap<String, Integer> ofResult =
                EnumerableMap.of(plain("bac")).sortKeys(Comparator.<String>reverseOrder());
        EnumerableMap<String, Integer> adoptResult = EnumerableMap.adopt(recording("bac"))
                .sortKeys(Comparator.<String>reverseOrder());

        assertEquals(expected, ofResult);
        assertEquals(Arrays.asList("c", "b", "a"), new ArrayList<>(ofResult.keySet()));
        assertEquals(expected, adoptResult);
        assertEquals(Arrays.asList("c", "b", "a"), new ArrayList<>(adoptResult.keySet()));
    }

    @Test
    void mergeWithLetsTheOtherMapWinOnAnOfMapAndAnAdoptedMap() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        expected.put("b", 20);
        expected.put("c", 3);
        Map<String, Integer> other = new LinkedHashMap<>();
        other.put("b", 20);
        other.put("c", 3);

        EnumerableMap<String, Integer> ofResult = EnumerableMap.of(plain("ab")).mergeWith(other);
        EnumerableMap<String, Integer> adoptResult =
                EnumerableMap.adopt(recording("ab")).mergeWith(other);

        assertEquals(expected, ofResult);
        assertEquals(Arrays.asList("a", "b", "c"), new ArrayList<>(ofResult.keySet()));
        assertEquals(expected, adoptResult);
        assertEquals(Arrays.asList("a", "b", "c"), new ArrayList<>(adoptResult.keySet()));
    }

    @Test
    void unionLetsThisMapWinOnAnOfMapAndAnAdoptedMap() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        expected.put("b", 2);
        expected.put("c", 3);
        Map<String, Integer> other = new LinkedHashMap<>();
        other.put("b", 20);
        other.put("c", 3);

        EnumerableMap<String, Integer> ofResult = EnumerableMap.of(plain("ab")).union(other);
        EnumerableMap<String, Integer> adoptResult =
                EnumerableMap.adopt(recording("ab")).union(other);

        assertEquals(expected, ofResult);
        assertEquals(Arrays.asList("a", "b", "c"), new ArrayList<>(ofResult.keySet()));
        assertEquals(expected, adoptResult);
        assertEquals(Arrays.asList("a", "b", "c"), new ArrayList<>(adoptResult.keySet()));
    }

    @Test
    void onlyKeepsEntriesWhoseKeyIsListed() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        source.put("c", 3);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        expected.put("c", 3);
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        EnumerableMap<String, Integer> result = map.only(Arrays.asList("a", "c"));

        assertEquals(expected, result);
    }

    @Test
    void exceptDropsEntriesWhoseKeyIsListed() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        source.put("c", 3);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("b", 2);
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        EnumerableMap<String, Integer> result = map.except(Arrays.asList("a", "c"));

        assertEquals(expected, result);
    }

    @Test
    void filterKeepsEntriesTheTestAccepts() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        source.put("c", 3);
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        EnumerableMap<String, Integer> result =
                map.filter((key, value) -> key.equals("a") || value == 3);

        assertEquals(Arrays.asList("a", "c"), new ArrayList<>(result.keySet()));
    }

    @Test
    void mapWithKeysMergesEntriesReturnedByMapper() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a1", 1);
        expected.put("b2", 2);
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        EnumerableMap<String, Integer> result =
                map.mapWithKeys((key, value) -> Collections.singletonMap(key + value, value));

        assertEquals(expected, result);
    }

    @Test
    void keyByUsesFunctionResultAsKey() {
        Map<String, String> source = new LinkedHashMap<>();
        source.put("a", "x");
        source.put("b", "y");
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("x!", "x");
        expected.put("y!", "y");
        EnumerableMap<String, String> map = EnumerableMap.of(source);

        EnumerableMap<String, String> result = map.keyBy((key, value) -> value + "!");

        assertEquals(expected, result);
    }

    @Test
    void keyByCallsFunctionOncePerEntry() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        AtomicInteger calls = new AtomicInteger();
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        map.keyBy((key, value) -> {
            calls.incrementAndGet();
            return "k" + value;
        });

        assertEquals(2, calls.get());
    }

    @Test
    void groupByCollectsValuesInFirstSeenKeyOrder() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        source.put("c", 3);
        Map<String, EnumerableList<Integer>> expected = new LinkedHashMap<>();
        expected.put("odd", EnumerableList.of(Arrays.asList(1, 3)));
        expected.put("even", EnumerableList.of(Arrays.asList(2)));
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        EnumerableMap<String, EnumerableList<Integer>> result =
                map.groupBy((key, value) -> value % 2 == 0 ? "even" : "odd");

        assertEquals(expected, result);
    }

    @Test
    void countByCountsEqualElementsOfList() {
        Map<String, Long> expected = new LinkedHashMap<>();
        expected.put("a", 2L);
        expected.put("b", 1L);
        EnumerableList<String> list = EnumerableList.of(Arrays.asList("a", "b", "a"));

        EnumerableMap<String, Long> result = list.countBy();

        assertEquals(expected, result);
    }

    @Test
    void countByFunctionCountsResultKeysOfList() {
        Map<String, Long> expected = new LinkedHashMap<>();
        expected.put("odd", 2L);
        expected.put("even", 1L);
        EnumerableList<Integer> list = EnumerableList.of(Arrays.asList(1, 2, 3));

        EnumerableMap<String, Long> result = list.countBy(value -> value % 2 == 0 ? "even" : "odd");

        assertEquals(expected, result);
    }

    @Test
    void flipOnListMapsElementToIndex() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 0);
        expected.put("b", 1);
        EnumerableList<String> list = EnumerableList.of(Arrays.asList("a", "b"));

        EnumerableMap<String, Integer> result = list.flip();

        assertEquals(expected, result);
    }

    @Test
    void mapWithKeysOnListBuildsMapFromElements() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("A", 1);
        expected.put("BC", 2);
        EnumerableList<String> list = EnumerableList.of(Arrays.asList("a", "bc"));

        EnumerableMap<String, Integer> result =
                list.mapWithKeys(value -> Collections.singletonMap(value.toUpperCase(), value.length()));

        assertEquals(expected, result);
    }

    @Test
    void keyByOnListUsesFunctionResultAsKey() {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("a", "apple");
        expected.put("k", "kiwi");
        EnumerableList<String> list = EnumerableList.of(Arrays.asList("apple", "kiwi"));

        EnumerableMap<String, String> result = list.keyBy(value -> value.substring(0, 1));

        assertEquals(expected, result);
    }

    @Test
    void groupByOnListCollectsElementsPerKey() {
        Map<String, EnumerableList<String>> expected = new LinkedHashMap<>();
        expected.put("a", EnumerableList.of(Arrays.asList("apple", "avocado")));
        expected.put("k", EnumerableList.of(Arrays.asList("kiwi")));
        EnumerableList<String> list = EnumerableList.of(Arrays.asList("apple", "kiwi", "avocado"));

        EnumerableMap<String, EnumerableList<String>> result =
                list.groupBy(value -> value.substring(0, 1));

        assertEquals(expected, result);
    }
}
