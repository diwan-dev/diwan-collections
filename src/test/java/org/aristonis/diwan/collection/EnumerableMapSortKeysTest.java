// --- about start ---
// desc: Tests EnumerableMap sortKeys: order, direction, null keys and incomparable keys.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.MapFixtures.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
                assertThrows(NullPointerException.class, () -> map.sortKeys(null));

        assertEquals("direction", e.getMessage());
    }

    @Test
    void sortKeysRejectsANullDirectionOnAnEmptyMap() {
        EnumerableMap<String, Integer> map = EnumerableMap.empty();

        NullPointerException e =
                assertThrows(NullPointerException.class, () -> map.sortKeys(null));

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
}
