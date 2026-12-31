// --- about start ---
// desc: Tests EnumerableMap sortKeys: order, direction, comparator, null keys and incomparable
//   keys.
// outline: ascending and descending key order; null and incomparable keys; comparator form with
//   ties, null keys, failures, distinct keys, receiver safety, falsy values, single read of the
//   receiver, copies of single-key and empty maps and comparator variance.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.MapFixtures.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.aristonis.diwan.collection.MapFixtures.Counter;
import org.aristonis.diwan.collection.MapFixtures.EntrySetCountingMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class EnumerableMapSortKeysTest {

    private static <K, V> EnumerableMap<K, V> mapFrom(Object... keysAndValues) {
        LinkedHashMap<K, V> source = mapOf(keysAndValues);
        return EnumerableMap.of(source);
    }

    private static <K> List<K> keysOf(Map<K, ?> map) {
        return new ArrayList<>(map.keySet());
    }

    // Each call gets a fresh adopted map: the read-only view caches its entry and key sets after
    // the first call, so a reused map would hide later reads of the source.
    private static void assertReadsReceiverOnce(
            Function<EnumerableMap<String, Integer>, EnumerableMap<String, Integer>> sort) {
        EntrySetCountingMap<String, Integer> source =
                new EntrySetCountingMap<>(mapOf("c", 3, "a", 1, "b", 2));
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(source);
        source.entrySetCalls = 0;
        source.otherReads = 0;

        sort.apply(map);

        assertEquals(1, source.entrySetCalls);
        assertEquals(0, source.otherReads);
    }

    private static void assertNullSortKey(Executable sort, int index) {
        DiwanCollectionsException e = assertThrows(DiwanCollectionsException.class, sort);
        assertEquals(
                "diwan.collections.NULL_SORT_KEY: sortKeys key is null at index " + index,
                e.getMessage());
        assertEquals(DiwanCollectionsErrorCode.NULL_SORT_KEY, e.errorCode());
        assertEquals(Map.of("index", index), e.context());
    }

    @Test
    void sortKeysOrdersKeysAscending() {
        EnumerableMap<String, Integer> map = mapFrom("c", 3, "a", 1, "b", 2);

        EnumerableMap<String, Integer> result = map.sortKeys();

        assertEquals(asList("a", "b", "c"), keysOf(result));
    }

    @Test
    void sortKeysKeepsEachValueWithItsKey() {
        EnumerableMap<String, Integer> map = mapFrom("c", 3, "a", 1, "b", 2);

        EnumerableMap<String, Integer> result = map.sortKeys();

        assertEquals(mapOf("a", 1, "b", 2, "c", 3), result);
    }

    @Test
    void sortKeysAscDirectionGivesTheSameOrderAsTheDefault() {
        EnumerableMap<String, Integer> map = mapFrom("c", 3, "a", 1, "b", 2);

        EnumerableMap<String, Integer> result = map.sortKeys(SortDirection.ASC);

        assertEquals(asList("a", "b", "c"), keysOf(result));
    }

    @Test
    void sortKeysDescOrdersKeysDescendingWithValuesStayingWithTheirKeys() {
        EnumerableMap<String, Integer> map = mapFrom("c", 3, "a", 1, "b", 2);

        EnumerableMap<String, Integer> result = map.sortKeys(SortDirection.DESC);

        assertEquals(asList("c", "b", "a"), keysOf(result));
        assertEquals(mapOf("c", 3, "b", 2, "a", 1), result);
    }

    @Test
    void sortKeysSortsIntegerKeysNumerically() {
        EnumerableMap<Integer, String> map = mapFrom(10, "ten", 9, "nine", 2, "two");

        EnumerableMap<Integer, String> result = map.sortKeys();

        assertEquals(asList(2, 9, 10), keysOf(result));
    }

    @Test
    void sortKeysAscKeepsReceiverOrderForKeysThatCompareEqual() {
        BigDecimal first = new BigDecimal("1.0");
        BigDecimal second = new BigDecimal("1.00");
        EnumerableMap<BigDecimal, String> map = mapFrom(first, "x", second, "y");

        EnumerableMap<BigDecimal, String> result = map.sortKeys(SortDirection.ASC);

        List<BigDecimal> keys = keysOf(result);
        assertSame(first, keys.get(0));
        assertSame(second, keys.get(1));
    }

    @Test
    void sortKeysDescKeepsReceiverOrderForKeysThatCompareEqual() {
        BigDecimal first = new BigDecimal("1.0");
        BigDecimal second = new BigDecimal("1.00");
        EnumerableMap<BigDecimal, String> map = mapFrom(first, "x", second, "y");

        EnumerableMap<BigDecimal, String> result = map.sortKeys(SortDirection.DESC);

        List<BigDecimal> keys = keysOf(result);
        assertSame(first, keys.get(0));
        assertSame(second, keys.get(1));
    }

    @Test
    void sortKeysLeavesTheReceiverUnchangedAndReturnsANewInstance() {
        EnumerableMap<String, Integer> map = mapFrom("c", 3, "a", 1, "b", 2);

        EnumerableMap<String, Integer> result = map.sortKeys();

        assertNotSame(map, result);
        assertEquals(asList("c", "a", "b"), keysOf(map));
    }

    @Test
    void sortKeysThrowsNullSortKeyWhenTheFirstKeyIsNull() {
        EnumerableMap<String, Integer> map = mapFrom(null, 1, "a", 2);

        assertNullSortKey(map::sortKeys, 0);
    }

    @Test
    void sortKeysThrowsNullSortKeyNamingTheIndexOfTheNullKey() {
        EnumerableMap<String, Integer> map = mapFrom("b", 1, "a", 2, null, 3);

        assertNullSortKey(map::sortKeys, 2);
    }

    @Test
    void sortKeysChecksEveryKeyForNullBeforeComparingAnything() {
        EnumerableMap<Object, Integer> map = mapFrom(1, 1, "a", 2, null, 3);

        assertNullSortKey(map::sortKeys, 2);
    }

    @Test
    void sortKeysWithDirectionThrowsNullSortKeyWhenAKeyIsNull() {
        EnumerableMap<String, Integer> map = mapFrom("b", 1, null, 2, "a", 3);

        assertNullSortKey(() -> map.sortKeys(SortDirection.DESC), 1);
    }

    @Test
    void sortKeysRejectsANullDirection() {
        EnumerableMap<String, Integer> map = mapFrom("a", 1);

        NullPointerException e =
                assertThrows(NullPointerException.class, () -> map.sortKeys((SortDirection) null));

        assertEquals("direction", e.getMessage());
    }

    @Test
    void sortKeysRejectsANullDirectionOnAnEmptyMap() {
        EnumerableMap<String, Integer> map = EnumerableMap.empty();

        NullPointerException e =
                assertThrows(NullPointerException.class, () -> map.sortKeys((SortDirection) null));

        assertEquals("direction", e.getMessage());
    }

    @Test
    void sortKeysThrowsClassCastExceptionForKeysThatCannotBeCompared() {
        EnumerableMap<Object, Integer> map = mapFrom(1, 1, "a", 2);

        assertThrows(ClassCastException.class, map::sortKeys);
    }

    @Test
    void sortKeysDescThrowsClassCastExceptionForKeysThatCannotBeCompared() {
        EnumerableMap<Object, Integer> map = mapFrom(1, 1, "a", 2);

        assertThrows(ClassCastException.class, () -> map.sortKeys(SortDirection.DESC));
    }

    @Test
    void sortKeysDoesNotThrowForASingleKeyThatCannotBeCompared() {
        Object key = new Object();
        EnumerableMap<Object, Integer> map = mapFrom(key, 1);

        EnumerableMap<Object, Integer> result = map.sortKeys();

        assertEquals(1, result.size());
        assertSame(key, keysOf(result).get(0));
    }

    @Test
    void sortKeysOfAnEmptyMapIsEmpty() {
        EnumerableMap<String, Integer> map = EnumerableMap.empty();

        EnumerableMap<String, Integer> result = map.sortKeys();

        assertTrue(result.isEmpty());
    }

    @Test
    void sortKeysResultIsReadOnly() {
        EnumerableMap<String, Integer> map = mapFrom("b", 2, "a", 1);

        EnumerableMap<String, Integer> result = map.sortKeys();

        assertThrows(UnsupportedOperationException.class, () -> result.put("z", 26));
        assertThrows(UnsupportedOperationException.class, () -> result.remove("a"));
        assertThrows(UnsupportedOperationException.class, result::clear);
    }

    @Test
    void sortKeysResultPassedToOfIsTheSameInstance() {
        EnumerableMap<String, Integer> map = mapFrom("b", 2, "a", 1);

        EnumerableMap<String, Integer> result = map.sortKeys();

        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void sortKeysComparatorOrdersKeysIgnoringCase() {
        EnumerableMap<String, Integer> map = mapFrom("B", 2, "a", 1);

        EnumerableMap<String, Integer> result = map.sortKeys(String.CASE_INSENSITIVE_ORDER);

        assertEquals(asList("a", "B"), keysOf(result));
        assertEquals(mapOf("a", 1, "B", 2), result);
    }

    @Test
    void sortKeysComparatorUsesPlainOrderNotNaturalOrder() {
        EnumerableMap<String, Integer> map = mapFrom("2", 2, "10", 10);

        EnumerableMap<String, Integer> result = map.sortKeys(String.CASE_INSENSITIVE_ORDER);

        assertEquals(asList("10", "2"), keysOf(result));
    }

    @Test
    void sortKeysComparatorKeepsEveryKeyTheComparatorTiesInReceiverOrder() {
        EnumerableMap<String, Integer> map = mapFrom("bb", 1, "aa", 2, "c", 3, "dd", 4);

        Comparator<String> byLength = Comparator.comparingInt(String::length);

        EnumerableMap<String, Integer> result = map.sortKeys(byLength);

        assertEquals(asList("c", "bb", "aa", "dd"), keysOf(result));
        assertEquals(4, result.size());
    }

    @Test
    void sortKeysComparatorLeavesANullKeyToNullsFirst() {
        EnumerableMap<String, Integer> map = mapFrom("b", 1, null, 2, "a", 3);

        EnumerableMap<String, Integer> result =
                map.sortKeys(Comparator.nullsFirst(Comparator.<String>naturalOrder()));

        assertEquals(asList(null, "a", "b"), keysOf(result));
        assertEquals(2, result.get(null));
    }

    @Test
    void sortKeysComparatorPropagatesTheNullFailureOfAPlainNaturalOrder() {
        EnumerableMap<String, Integer> map = mapFrom("b", 1, null, 2, "a", 3);
        Comparator<String> natural = Comparator.naturalOrder();

        assertThrows(NullPointerException.class, () -> map.sortKeys(natural));
    }

    @Test
    void sortKeysComparatorRejectsANullComparator() {
        EnumerableMap<String, Integer> map = mapFrom("a", 1, "b", 2);

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> map.sortKeys((Comparator<String>) null));

        assertEquals("order", e.getMessage());
    }

    @Test
    void sortKeysComparatorRejectsANullComparatorOnAnEmptyMap() {
        EnumerableMap<String, Integer> map = EnumerableMap.empty();

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> map.sortKeys((Comparator<String>) null));

        assertEquals("order", e.getMessage());
    }

    @Test
    void sortKeysComparatorPropagatesAThrownFailureAndLeavesTheReceiverUnchanged() {
        EnumerableMap<String, Integer> map = mapFrom("b", 2, "a", 1);
        LinkedHashMap<String, Integer> before = new LinkedHashMap<>(map);
        IllegalStateException failure = new IllegalStateException("boom");
        Comparator<String> failing = (left, right) -> {
            throw failure;
        };

        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, () -> map.sortKeys(failing));

        assertSame(failure, thrown);
        assertEquals(before, new LinkedHashMap<>(map));
        assertEquals(asList("b", "a"), keysOf(map));
    }

    @Test
    void sortKeysComparatorKeepsAnIntegerKeyAndAStringKeyDistinct() {
        EnumerableMap<Object, Integer> map = mapFrom(1, 1, "1", 2);
        Comparator<Object> byText = Comparator.comparing(Object::toString);

        EnumerableMap<Object, Integer> result = map.sortKeys(byText);

        assertEquals(2, result.size());
        assertEquals(1, result.get(1));
        assertEquals(2, result.get("1"));
    }

    @Test
    void sortKeysComparatorReturnsANewMapAndLeavesTheReceiverAndItsSourceUnchanged() {
        LinkedHashMap<String, Integer> source = mapOf("b", 2, "a", 1);
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(source);
        LinkedHashMap<String, Integer> before = new LinkedHashMap<>(source);

        EnumerableMap<String, Integer> result = map.sortKeys(Comparator.<String>naturalOrder());
        source.put("z", 26);

        assertNotSame(map, result);
        assertEquals(asList("a", "b"), keysOf(result));
        assertFalse(result.containsKey("z"));
        source.remove("z");
        assertEquals(before, new LinkedHashMap<>(map));
        assertEquals(before, source);
        assertEquals(asList("b", "a"), keysOf(map));
        assertEquals(asList("b", "a"), keysOf(source));
    }

    @Test
    void sortKeysComparatorOnAnEmptyMapIsEmptyAndNeverCompares() {
        Counter counter = new Counter();
        Comparator<String> comparator = (left, right) -> {
            counter.count++;
            return left.compareTo(right);
        };
        EnumerableMap<String, Integer> empty = EnumerableMap.empty();

        EnumerableMap<String, Integer> result = empty.sortKeys(comparator);

        assertTrue(result.isEmpty());
        assertEquals(0, counter.count);
    }

    @Test
    void sortKeysComparatorOnASingleKeyMapNeverCompares() {
        Counter counter = new Counter();
        Comparator<String> comparator = (left, right) -> {
            counter.count++;
            return left.compareTo(right);
        };
        EnumerableMap<String, Integer> map = mapFrom("a", 1);

        EnumerableMap<String, Integer> result = map.sortKeys(comparator);

        assertEquals(mapOf("a", 1), result);
        assertEquals(0, counter.count);
    }

    @Test
    void sortKeysComparatorReturnsTheSameKeyObjects() {
        String first = new String("b");
        String second = new String("a");
        EnumerableMap<String, Integer> map = mapFrom(first, 2, second, 1);

        EnumerableMap<String, Integer> result = map.sortKeys(Comparator.<String>naturalOrder());

        List<String> keys = keysOf(result);
        assertSame(second, keys.get(0));
        assertSame(first, keys.get(1));
    }

    @Test
    void sortKeysComparatorInconsistentOrderKeepsTheReceiverSafe() {
        LinkedHashMap<Integer, Integer> source = new LinkedHashMap<>();
        for (int i = 0; i < 64; i++) {
            source.put(i, i);
        }
        EnumerableMap<Integer, Integer> map = EnumerableMap.adopt(source);
        LinkedHashMap<Integer, Integer> before = new LinkedHashMap<>(source);
        Comparator<Integer> always = (left, right) -> -1;

        try {
            EnumerableMap<Integer, Integer> result = map.sortKeys(always);
            assertEquals(before.keySet(), new HashSet<>(result.keySet()));
            assertEquals(64, result.size());
        } catch (IllegalArgumentException e) {
            assertEquals(IllegalArgumentException.class, e.getClass());
        }

        assertEquals(before, new LinkedHashMap<>(map));
        assertEquals(before, source);
        assertEquals(new ArrayList<>(before.keySet()), keysOf(map));
        assertEquals(new ArrayList<>(before.keySet()), keysOf(source));
    }

    @Test
    void sortKeysComparatorKeepsNullAndFalsyValues() {
        EnumerableMap<String, Object> map = mapFrom("d", false, "c", "", "b", 0, "a", null);

        EnumerableMap<String, Object> result = map.sortKeys(Comparator.<String>naturalOrder());

        assertEquals(asList("a", "b", "c", "d"), keysOf(result));
        assertEquals(mapOf("a", null, "b", 0, "c", "", "d", false), result);
        assertTrue(result.containsKey("a"));
    }

    @Test
    void sortKeysReadsTheReceiverOnce() {
        assertReadsReceiverOnce(map -> map.sortKeys());
        assertReadsReceiverOnce(map -> map.sortKeys(SortDirection.DESC));
        assertReadsReceiverOnce(map -> map.sortKeys(Comparator.<String>naturalOrder()));
    }

    @Test
    void sortKeysOfAnAdoptedSingleKeyMapIsACopyThatLaterChangesDoNotReach() {
        LinkedHashMap<String, Integer> source = mapOf("a", 1);
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(source);

        EnumerableMap<String, Integer> result = map.sortKeys();
        source.put("z", 26);

        assertNotSame(map, result);
        assertEquals(mapOf("a", 1), result);
    }

    @Test
    void sortKeysOfAnAdoptedEmptyMapIsACopyThatLaterChangesDoNotReach() {
        LinkedHashMap<String, Integer> source = new LinkedHashMap<>();
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(source);

        EnumerableMap<String, Integer> result = map.sortKeys();
        source.put("z", 26);

        assertNotSame(map, result);
        assertTrue(result.isEmpty());
    }

    @Test
    void sortKeysComparatorAcceptsAComparatorOfASuperTypeOfTheKeys() {
        EnumerableMap<String, Integer> map = mapFrom("b", 2, "a", 1);
        Comparator<Object> byText = Comparator.comparing(Object::toString);

        EnumerableMap<String, Integer> result = map.sortKeys(byText);

        assertEquals(asList("a", "b"), keysOf(result));
    }
}
