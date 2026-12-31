// --- about start ---
// desc: Tests EnumerableList.combine(values): pairing by position, size mismatch, duplicate and
//   null keys, one read of the values, read-only and owned result, null argument.
// outline: Counting and Skewed list fixtures; assertMismatch; assertReadOnly; one test per
//   behavior
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSizeMismatchException;
import org.junit.jupiter.api.Test;

class EnumerableListCombineValuesTest {

    /** A list that counts how often it is read, so a test can see how many times it was used. */
    private static final class CountingList<E> extends AbstractList<E> {

        private final List<E> items;
        private int getCalls;
        private int toArrayCalls;

        CountingList(List<E> items) {
            this.items = items;
        }

        @Override
        public E get(int index) {
            getCalls++;
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        public Object[] toArray() {
            toArrayCalls++;
            return super.toArray();
        }

        int reads() {
            return getCalls + toArrayCalls;
        }
    }

    /** A list whose size() differs from the number of elements its iterator and get give. */
    private static final class SkewedList<E> extends AbstractList<E> {

        private final List<E> items;
        private final int declaredSize;

        SkewedList(List<E> items, int declaredSize) {
            this.items = items;
            this.declaredSize = declaredSize;
        }

        @Override
        public E get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return declaredSize;
        }

        @Override
        public Iterator<E> iterator() {
            return items.iterator();
        }
    }

    private static <T> List<T> keysOf(EnumerableMap<T, ?> map) {
        return new ArrayList<>(map.keySet());
    }

    private static void assertMismatch(Runnable call, int keyCount, int valueCount) {
        DiwanCollectionsSizeMismatchException error =
                assertThrows(DiwanCollectionsSizeMismatchException.class, call::run);
        assertEquals(DiwanCollectionsErrorCode.SIZE_MISMATCH, error.errorCode());
        assertEquals(2, error.context().size());
        assertEquals(keyCount, error.context().get("keyCount"));
        assertEquals(valueCount, error.context().get("valueCount"));
    }

    private static void assertReadOnly(Map<String, Integer> map, Map<String, Integer> expected) {
        LazyFixtures.assertReadOnly(map);
        assertEquals(expected, map);
    }

    @Test
    void combinePairsNumbersByPosition() {
        EnumerableList<Integer> keys = EnumerableList.of(asList(1, 2, 3));

        EnumerableMap<Integer, Integer> result = keys.combine(asList(4, 5, 6));

        Map<Integer, Integer> expected = new LinkedHashMap<>();
        expected.put(1, 4);
        expected.put(2, 5);
        expected.put(3, 6);
        assertEquals(3, result.size());
        assertEquals(expected, result);
        assertEquals(asList(1, 2, 3), keysOf(result));
    }

    @Test
    void combinePairsNamesWithValuesAndAcceptsAnEnumerableListArgument() {
        EnumerableList<String> keys = EnumerableList.of(asList("name", "family"));

        EnumerableMap<String, String> result =
                keys.combine(EnumerableList.of(asList("taylor", "otwell")));

        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("name", "taylor");
        expected.put("family", "otwell");
        assertEquals(2, result.size());
        assertEquals(expected, result);
        assertEquals(asList("name", "family"), keysOf(result));
    }

    @Test
    void combineThrowsSizeMismatchWhenKeysAreMore() {
        EnumerableList<Integer> keys = EnumerableList.of(asList(1, 2));

        assertMismatch(() -> keys.combine(asList(3)), 2, 1);
    }

    @Test
    void combineThrowsSizeMismatchWhenValuesAreMore() {
        EnumerableList<Integer> keys = EnumerableList.of(asList(1));

        assertMismatch(() -> keys.combine(asList(3, 4)), 1, 2);
    }

    @Test
    void combineThrowsSizeMismatchForEmptyKeysAndOneValue() {
        EnumerableList<Integer> keys = EnumerableList.empty();

        assertMismatch(() -> keys.combine(asList(3)), 0, 1);
    }

    @Test
    void combineChecksTheSizesBeforeReadingAnyValue() {
        EnumerableList<Integer> keys = EnumerableList.of(asList(1, 2));
        CountingList<Integer> values = new CountingList<>(asList(3, 4, 5));

        assertMismatch(() -> keys.combine(values), 2, 3);

        assertEquals(0, values.reads());
    }

    @Test
    void combineKeepsFirstPositionAndTakesLaterValueForDuplicateKeys() {
        Map<String, Integer> once = new LinkedHashMap<>();
        once.put("a", 3);
        once.put("b", 2);
        Map<String, Integer> single = new LinkedHashMap<>();
        single.put("a", 3);
        Map<String, Integer> twice = new LinkedHashMap<>();
        twice.put("a", 3);
        twice.put("b", 4);

        EnumerableMap<String, Integer> aba =
                EnumerableList.of(asList("a", "b", "a")).combine(asList(1, 2, 3));
        EnumerableMap<String, Integer> aaa =
                EnumerableList.of(asList("a", "a", "a")).combine(asList(1, 2, 3));
        EnumerableMap<String, Integer> abab =
                EnumerableList.of(asList("a", "b", "a", "b")).combine(asList(1, 2, 3, 4));

        assertEquals(2, aba.size());
        assertEquals(once, aba);
        assertEquals(asList("a", "b"), keysOf(aba));
        assertEquals(1, aaa.size());
        assertEquals(single, aaa);
        assertEquals(2, abab.size());
        assertEquals(twice, abab);
        assertEquals(asList("a", "b"), keysOf(abab));
    }

    @Test
    void combineKeepsRepeatedNullKeyAsOneEntryWithTheLaterValue() {
        EnumerableMap<String, Integer> result =
                EnumerableList.of(asList((String) null, null)).combine(asList(1, 2));

        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put(null, 2);
        assertEquals(1, result.size());
        assertEquals(expected, result);
    }

    @Test
    void combineKeepsKeysOfDifferentTypesAndSignsAsSeparateEntries() {
        EnumerableList<Object> keys = EnumerableList.of(asList((Object) 1, 1L, "1"));

        EnumerableMap<Object, String> result = keys.combine(asList("int", "long", "string"));

        Map<Object, String> expected = new LinkedHashMap<>();
        expected.put(1, "int");
        expected.put(1L, "long");
        expected.put("1", "string");
        assertEquals(3, result.size());
        assertEquals(expected, result);
        assertEquals(asList((Object) 1, 1L, "1"), keysOf(result));
    }

    @Test
    void combineKeepsListOrderForNumericKeys() {
        EnumerableMap<Integer, String> result =
                EnumerableList.of(asList(10, 2, 1, 0)).combine(asList("w", "x", "y", "z"));

        assertEquals(4, result.size());
        assertEquals(asList(10, 2, 1, 0), keysOf(result));
        assertEquals(asList("w", "x", "y", "z"), new ArrayList<>(result.values()));
    }

    @Test
    void combineTreatsNullKeyAndNullValueAsOrdinaryEntry() {
        EnumerableMap<String, String> result =
                EnumerableList.of(asList((String) null)).combine(asList((String) null));

        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(null, null);
        assertEquals(1, result.size());
        assertEquals(expected, result);
        assertTrue(result.containsKey(null));
    }

    @Test
    void combineOfTwoEmptyListsIsEmpty() {
        EnumerableMap<String, Integer> result =
                EnumerableList.<String>empty().combine(new ArrayList<Integer>());

        assertEquals(0, result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void combineOfOneAndOneGivesOneEntry() {
        EnumerableMap<String, Integer> result =
                EnumerableList.of(asList("a")).combine(asList(1));

        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        assertEquals(1, result.size());
        assertEquals(expected, result);
    }

    @Test
    void combineReadsTheValuesOnce() {
        EnumerableList<String> keys = EnumerableList.of(asList("a", "b", "c"));
        CountingList<Integer> values = new CountingList<>(new ArrayList<>(asList(1, 2, 3)));

        EnumerableMap<String, Integer> result = keys.combine(values);

        assertEquals(1, values.toArrayCalls);
        assertEquals(3, values.getCalls);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        expected.put("b", 2);
        expected.put("c", 3);
        assertEquals(expected, result);
        values.items.set(0, 99);
        assertEquals(expected, result);
        assertEquals(3, values.getCalls);
    }

    @Test
    void combineIsNotChangedByLaterChangesToTheValuesList() {
        List<Integer> values = new ArrayList<>(asList(1, 2));
        EnumerableMap<String, Integer> result =
                EnumerableList.of(asList("a", "b")).combine(values);

        values.set(0, 50);
        values.add(60);

        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        expected.put("b", 2);
        assertEquals(2, result.size());
        assertEquals(expected, result);
    }

    @Test
    void combineDecidesOnTheCopyWhenSizeIsMoreThanTheElementsGiven() {
        EnumerableList<Integer> keys = EnumerableList.of(asList(1, 2, 3));
        SkewedList<Integer> values = new SkewedList<>(asList(7, 8), 3);

        assertMismatch(() -> keys.combine(values), 3, 2);
    }

    @Test
    void combineDecidesOnTheCopyWhenSizeIsLessThanTheElementsGiven() {
        EnumerableList<Integer> keys = EnumerableList.of(asList(1, 2));
        SkewedList<Integer> values = new SkewedList<>(asList(7, 8, 9), 2);

        assertMismatch(() -> keys.combine(values), 2, 3);
    }

    @Test
    void combineResultIsReadOnlyAndNotChangedByLaterChangesToTheKeys() {
        List<String> backing = new ArrayList<>(asList("a", "b"));
        EnumerableList<String> keys = EnumerableList.adopt(backing);
        List<Integer> values = new ArrayList<>(asList(1, 2));
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        expected.put("b", 2);

        EnumerableMap<String, Integer> result = keys.combine(values);
        Map<String, Integer> before = new LinkedHashMap<>(result);

        assertEquals(2, result.size());
        assertEquals(expected, result);
        assertEquals(asList("a", "b"), keysOf(result));
        assertReadOnly(result, expected);
        backing.set(0, "zz");
        backing.add("c");
        values.set(1, 77);
        assertEquals(before, result);
        assertEquals(expected, result);
    }

    @Test
    void combineWithNullValuesThrowsNamedNullPointerException() {
        EnumerableList<String> full = EnumerableList.of(asList("a", "b"));
        EnumerableList<String> empty = EnumerableList.empty();

        NullPointerException onFull =
                assertThrows(NullPointerException.class, () -> full.combine(null));
        NullPointerException onEmpty =
                assertThrows(NullPointerException.class, () -> empty.combine(null));

        assertEquals("values", onFull.getMessage());
        assertEquals("values", onEmpty.getMessage());
    }

    @Test
    void combineResultIsOwnedSoOfAndAdoptGiveTheSameInstance() {
        EnumerableMap<String, Integer> result =
                EnumerableList.of(asList("a", "b")).combine(asList(1, 2));

        assertSame(result, EnumerableMap.of(result));
        assertSame(result, EnumerableMap.adopt(result));
        assertNotSame(result, EnumerableList.of(asList("a", "b")).combine(asList(1, 2)));
    }
}
