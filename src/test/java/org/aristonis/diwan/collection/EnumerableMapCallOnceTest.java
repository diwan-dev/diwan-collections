// --- about start ---
// desc: Tests that keyed operations run each function once per element and read keys once.
// outline: map functions, filter test, list functions, only and except key reads
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import org.aristonis.diwan.collection.MapFixtures.CountingIterable;
import org.aristonis.diwan.collection.MapFixtures.Counter;
import org.junit.jupiter.api.Test;

class EnumerableMapCallOnceTest {

    private static final int SIZE = 1000;

    private static EnumerableMap<Integer, String> mapOfSize(int size) {
        LinkedHashMap<Integer, String> source = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            source.put(i, "v" + i);
        }
        return EnumerableMap.of(source);
    }

    private static EnumerableList<String> listOfSize(int size) {
        List<String> source = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            source.add("v" + i);
        }
        return EnumerableList.of(source);
    }

    private static List<Object> mapArguments(int size) {
        List<Object> expected = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            expected.add(i);
            expected.add("v" + i);
        }
        return expected;
    }

    private static List<Object> listArguments(int size) {
        List<Object> expected = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            expected.add("v" + i);
        }
        return expected;
    }

    private static List<Integer> keysUpTo(int size) {
        List<Integer> keys = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            keys.add(i);
        }
        return keys;
    }

    // keyed form: mapWithKeys

    @Test
    void mapWithKeysOnAMapRunsTheFunctionOncePerEntry() {
        Counter counter = new Counter();

        mapOfSize(SIZE).mapWithKeys(MapFixtures.counted(counter,
                (Integer k, String v) -> Collections.singletonMap(v, k)));

        assertEquals(SIZE, counter.count);
    }

    @Test
    void mapWithKeysOnAMapRunsTheFunctionInIterationOrder() {
        Counter counter = new Counter();

        mapOfSize(SIZE).mapWithKeys(MapFixtures.counted(counter,
                (Integer k, String v) -> Collections.singletonMap(v, k)));

        assertEquals(mapArguments(SIZE), counter.arguments);
    }

    @Test
    void mapWithKeysOnAnEmptyMapNeverRunsTheFunction() {
        Counter counter = new Counter();

        mapOfSize(0).mapWithKeys(MapFixtures.counted(counter,
                (Integer k, String v) -> Collections.singletonMap(v, k)));

        assertEquals(0, counter.count);
    }

    // keyed form: keyBy

    @Test
    void keyByOnAMapRunsTheFunctionOncePerEntry() {
        Counter counter = new Counter();

        mapOfSize(SIZE).keyBy(MapFixtures.counted(counter, (Integer k, String v) -> v));

        assertEquals(SIZE, counter.count);
    }

    @Test
    void keyByOnAMapRunsTheFunctionInIterationOrder() {
        Counter counter = new Counter();

        mapOfSize(SIZE).keyBy(MapFixtures.counted(counter, (Integer k, String v) -> v));

        assertEquals(mapArguments(SIZE), counter.arguments);
    }

    @Test
    void keyByOnAnEmptyMapNeverRunsTheFunction() {
        Counter counter = new Counter();

        mapOfSize(0).keyBy(MapFixtures.counted(counter, (Integer k, String v) -> v));

        assertEquals(0, counter.count);
    }

    // keyed form: groupBy

    @Test
    void groupByOnAMapRunsTheFunctionOncePerEntry() {
        Counter counter = new Counter();

        mapOfSize(SIZE).groupBy(MapFixtures.counted(counter, (Integer k, String v) -> k % 10));

        assertEquals(SIZE, counter.count);
    }

    @Test
    void groupByOnAMapRunsTheFunctionInIterationOrder() {
        Counter counter = new Counter();

        mapOfSize(SIZE).groupBy(MapFixtures.counted(counter, (Integer k, String v) -> k % 10));

        assertEquals(mapArguments(SIZE), counter.arguments);
    }

    @Test
    void groupByOnAnEmptyMapNeverRunsTheFunction() {
        Counter counter = new Counter();

        mapOfSize(0).groupBy(MapFixtures.counted(counter, (Integer k, String v) -> k % 10));

        assertEquals(0, counter.count);
    }

    // keyed form: countBy

    @Test
    void countByOnAMapRunsTheFunctionOncePerEntry() {
        Counter counter = new Counter();

        mapOfSize(SIZE).countBy(MapFixtures.counted(counter, (Integer k, String v) -> k % 10));

        assertEquals(SIZE, counter.count);
    }

    @Test
    void countByOnAMapRunsTheFunctionInIterationOrder() {
        Counter counter = new Counter();

        mapOfSize(SIZE).countBy(MapFixtures.counted(counter, (Integer k, String v) -> k % 10));

        assertEquals(mapArguments(SIZE), counter.arguments);
    }

    @Test
    void countByOnAnEmptyMapNeverRunsTheFunction() {
        Counter counter = new Counter();

        mapOfSize(0).countBy(MapFixtures.counted(counter, (Integer k, String v) -> k % 10));

        assertEquals(0, counter.count);
    }

    // keyed form: filter

    @Test
    void filterRunsTheTestOncePerEntryInIterationOrderWithTheKeyFirst() {
        Counter counter = new Counter();
        BiFunction<Integer, String, Boolean> everyOther =
                MapFixtures.counted(counter, (Integer k, String v) -> k % 2 == 0);

        mapOfSize(SIZE).filter(everyOther::apply);

        assertEquals(SIZE, counter.count);
        assertEquals(mapArguments(SIZE), counter.arguments);
    }

    @Test
    void filterOnAnEmptyMapNeverRunsTheTest() {
        Counter counter = new Counter();
        BiFunction<Integer, String, Boolean> all =
                MapFixtures.counted(counter, (Integer k, String v) -> true);

        mapOfSize(0).filter(all::apply);

        assertEquals(0, counter.count);
    }

    // list form

    @Test
    void mapWithKeysOnAListRunsTheFunctionOncePerElement() {
        Counter counter = new Counter();

        listOfSize(SIZE).mapWithKeys(MapFixtures.counted(counter,
                (String v) -> Collections.singletonMap(v, 1)));

        assertEquals(SIZE, counter.count);
    }

    @Test
    void mapWithKeysOnAListRunsTheFunctionInElementOrder() {
        Counter counter = new Counter();

        listOfSize(SIZE).mapWithKeys(MapFixtures.counted(counter,
                (String v) -> Collections.singletonMap(v, 1)));

        assertEquals(listArguments(SIZE), counter.arguments);
    }

    @Test
    void mapWithKeysOnAnEmptyListNeverRunsTheFunction() {
        Counter counter = new Counter();

        listOfSize(0).mapWithKeys(MapFixtures.counted(counter,
                (String v) -> Collections.singletonMap(v, 1)));

        assertEquals(0, counter.count);
    }

    @Test
    void keyByOnAListRunsTheFunctionOncePerElement() {
        Counter counter = new Counter();

        listOfSize(SIZE).keyBy(MapFixtures.counted(counter, (String v) -> v));

        assertEquals(SIZE, counter.count);
    }

    @Test
    void keyByOnAListRunsTheFunctionInElementOrder() {
        Counter counter = new Counter();

        listOfSize(SIZE).keyBy(MapFixtures.counted(counter, (String v) -> v));

        assertEquals(listArguments(SIZE), counter.arguments);
    }

    @Test
    void keyByOnAnEmptyListNeverRunsTheFunction() {
        Counter counter = new Counter();

        listOfSize(0).keyBy(MapFixtures.counted(counter, (String v) -> v));

        assertEquals(0, counter.count);
    }

    @Test
    void groupByOnAListRunsTheFunctionOncePerElement() {
        Counter counter = new Counter();

        listOfSize(SIZE).groupBy(MapFixtures.counted(counter, (String v) -> v.length()));

        assertEquals(SIZE, counter.count);
    }

    @Test
    void groupByOnAListRunsTheFunctionInElementOrder() {
        Counter counter = new Counter();

        listOfSize(SIZE).groupBy(MapFixtures.counted(counter, (String v) -> v.length()));

        assertEquals(listArguments(SIZE), counter.arguments);
    }

    @Test
    void groupByOnAnEmptyListNeverRunsTheFunction() {
        Counter counter = new Counter();

        listOfSize(0).groupBy(MapFixtures.counted(counter, (String v) -> v.length()));

        assertEquals(0, counter.count);
    }

    @Test
    void countByFunctionOnAListRunsTheFunctionOncePerElement() {
        Counter counter = new Counter();

        listOfSize(SIZE).countBy(MapFixtures.counted(counter, (String v) -> v.length()));

        assertEquals(SIZE, counter.count);
    }

    @Test
    void countByFunctionOnAListRunsTheFunctionInElementOrder() {
        Counter counter = new Counter();

        listOfSize(SIZE).countBy(MapFixtures.counted(counter, (String v) -> v.length()));

        assertEquals(listArguments(SIZE), counter.arguments);
    }

    @Test
    void countByFunctionOnAnEmptyListNeverRunsTheFunction() {
        Counter counter = new Counter();

        listOfSize(0).countBy(MapFixtures.counted(counter, (String v) -> v.length()));

        assertEquals(0, counter.count);
    }

    // only and except read the key iterable once

    @Test
    void onlyReadsTheKeyIterableOnceForAThousandEntries() {
        CountingIterable<Integer> keys = new CountingIterable<>(Arrays.asList(1, 2, 3));

        Map<Integer, String> result = mapOfSize(SIZE).only(keys);

        assertEquals(1, keys.iteratorCalls);
        assertEquals(3, result.size());
    }

    @Test
    void exceptReadsTheKeyIterableOnceForAThousandEntries() {
        CountingIterable<Integer> keys = new CountingIterable<>(keysUpTo(10));

        Map<Integer, String> result = mapOfSize(SIZE).except(keys);

        assertEquals(1, keys.iteratorCalls);
        assertEquals(SIZE - 10, result.size());
    }

    @Test
    void onlyReadsTheKeyIterableOnceOnAnEmptyMap() {
        CountingIterable<Integer> keys = new CountingIterable<>(Arrays.asList(1, 2, 3));

        mapOfSize(0).only(keys);

        assertEquals(1, keys.iteratorCalls);
    }

    @Test
    void exceptReadsTheKeyIterableOnceOnAnEmptyMap() {
        CountingIterable<Integer> keys = new CountingIterable<>(Arrays.asList(1, 2, 3));

        mapOfSize(0).except(keys);

        assertEquals(1, keys.iteratorCalls);
    }
}
