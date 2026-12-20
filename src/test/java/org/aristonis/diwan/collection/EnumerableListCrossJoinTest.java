// --- about start ---
// desc: Tests EnumerableList.crossJoin(lists): row order, no lists, empty inputs, element
//   identity, read-only rows, one read of each input, null arguments and the row ceiling.
// outline: Huge, Counting and Changing list fixtures; plain, assertTooLarge; one test per
//   behavior
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.aristonis.diwan.collection.exception.DiwanCollectionsProductTooLargeException;
import org.junit.jupiter.api.Test;

class EnumerableListCrossJoinTest {

    /** A list that reports a size it does not hold and counts every read of an element. */
    private static final class HugeList extends AbstractList<Integer> {

        private final int declaredSize;
        private int getCalls;
        private int iteratorCalls;

        HugeList(int declaredSize) {
            this.declaredSize = declaredSize;
        }

        @Override
        public Integer get(int index) {
            getCalls++;
            throw new AssertionError("an element was read");
        }

        @Override
        public int size() {
            return declaredSize;
        }

        @Override
        public Iterator<Integer> iterator() {
            iteratorCalls++;
            throw new AssertionError("an element was read");
        }
    }

    /** A list that counts how often it is copied out. */
    private static final class CountingList<E> extends AbstractList<E> {

        private final List<E> items;
        private int toArrayCalls;

        CountingList(List<E> items) {
            this.items = items;
        }

        @Override
        public E get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        public Object[] toArray() {
            toArrayCalls++;
            return items.toArray();
        }
    }

    /** A list whose first size() answer is larger than what it holds from then on. */
    private static final class ChangingList<E> extends AbstractList<E> {

        private final List<E> items;
        private int sizeCalls;

        ChangingList(List<E> items) {
            this.items = items;
        }

        @Override
        public E get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            sizeCalls++;
            return sizeCalls == 1 ? items.size() + 1 : items.size();
        }

        @Override
        public Iterator<E> iterator() {
            return items.iterator();
        }
    }

    private static <T> List<List<T>> plain(EnumerableList<EnumerableList<T>> rows) {
        List<List<T>> out = new ArrayList<>();
        for (EnumerableList<T> row : rows) {
            out.add(new ArrayList<>(row));
        }
        return out;
    }

    private static void assertTooLarge(Runnable call, List<Integer> sizes) {
        DiwanCollectionsProductTooLargeException error =
                assertThrows(DiwanCollectionsProductTooLargeException.class, call::run);
        assertEquals(DiwanCollectionsErrorCode.PRODUCT_TOO_LARGE, error.errorCode());
        assertEquals(1, error.context().size());
        assertEquals(sizes, error.context().get("sizes"));
    }

    private static List<List<Object>> expectedRows(List<?>... rows) {
        List<List<Object>> out = new ArrayList<>();
        for (List<?> row : rows) {
            out.add(new ArrayList<Object>(row));
        }
        return out;
    }

    @Test
    void crossJoinTwoListsVariesTheReceiverSlowest() {
        EnumerableList<Object> source = EnumerableList.of(asList((Object) 1, 2));
        List<List<String>> lists = List.of(asList("a", "b"));

        List<List<Object>> actual = plain(source.crossJoin(lists));

        assertEquals(expectedRows(asList(1, "a"), asList(1, "b"), asList(2, "a"),
                asList(2, "b")), actual);
    }

    @Test
    void crossJoinSingleItemReceiverGivesOneRowPerInputItem() {
        EnumerableList<String> source = EnumerableList.of(asList("1"));

        List<List<String>> actual = plain(source.crossJoin(List.of(asList("a", "b", "c"))));

        assertEquals(asList(asList("1", "a"), asList("1", "b"), asList("1", "c")), actual);
    }

    @Test
    void crossJoinTwoByThreeGivesSixRows() {
        EnumerableList<String> source = EnumerableList.of(asList("1", "2"));

        List<List<String>> actual = plain(source.crossJoin(List.of(asList("a", "b", "c"))));

        assertEquals(asList(asList("1", "a"), asList("1", "b"), asList("1", "c"),
                asList("2", "a"), asList("2", "b"), asList("2", "c")), actual);
    }

    @Test
    void crossJoinThreeListsGivesTwelveRowsFirstListSlowest() {
        EnumerableList<String> source = EnumerableList.of(asList("1", "2"));
        List<List<String>> lists = asList(asList("a", "b"), asList("I", "II", "III"));

        List<List<String>> actual = plain(source.crossJoin(lists));

        assertEquals(asList(
                asList("1", "a", "I"), asList("1", "a", "II"), asList("1", "a", "III"),
                asList("1", "b", "I"), asList("1", "b", "II"), asList("1", "b", "III"),
                asList("2", "a", "I"), asList("2", "a", "II"), asList("2", "a", "III"),
                asList("2", "b", "I"), asList("2", "b", "II"), asList("2", "b", "III")),
                actual);
    }

    @Test
    void crossJoinKeepsTheInputOrderAndAcceptsAnEnumerableListInput() {
        EnumerableList<Integer> source = EnumerableList.of(asList(10, 2, 1, 0));
        EnumerableList<Integer> other = EnumerableList.of(asList(7));

        List<List<Integer>> actual = plain(source.crossJoin(List.of(other)));

        assertEquals(asList(asList(10, 7), asList(2, 7), asList(1, 7), asList(0, 7)), actual);
    }

    @Test
    void crossJoinEmptyInputGivesAnEmptyResultWhereverItSits() {
        EnumerableList<Integer> full = EnumerableList.of(asList(1, 2));
        EnumerableList<Integer> none = EnumerableList.of(new ArrayList<Integer>());
        List<Integer> empty = new ArrayList<>();
        List<Integer> two = asList(3, 4);

        assertTrue(none.crossJoin(List.of(two)).isEmpty());
        assertTrue(full.crossJoin(asList(two, empty)).isEmpty());
        assertTrue(full.crossJoin(asList(empty, two)).isEmpty());
        assertTrue(none.crossJoin(asList(empty, empty)).isEmpty());
        assertTrue(full.crossJoin(List.of(empty)).isEmpty());
    }

    @Test
    void crossJoinEmptyInputWinsOverHugeSizesAndReadsNoElement() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1));
        HugeList first = new HugeList(Integer.MAX_VALUE);
        HugeList second = new HugeList(Integer.MAX_VALUE);

        EnumerableList<EnumerableList<Integer>> result =
                source.crossJoin(asList(first, second, new ArrayList<Integer>()));

        assertTrue(result.isEmpty());
        assertEquals(0, first.getCalls + second.getCalls);
        assertEquals(0, first.iteratorCalls + second.iteratorCalls);
    }

    @Test
    void crossJoinWithNoListsGivesOneOneItemRowPerItem() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2));

        List<List<Integer>> actual =
                plain(source.crossJoin(new ArrayList<List<Integer>>()));

        assertEquals(asList(asList(1), asList(2)), actual);
    }

    @Test
    void crossJoinKeepsEqualLookingElementsOfDifferentTypesSeparate() {
        EnumerableList<Object> source = EnumerableList.of(asList((Object) 1, "1"));

        List<List<Object>> actual = plain(source.crossJoin(List.of(asList((Object) 1L))));

        assertEquals(2, actual.size());
        assertEquals(Integer.valueOf(1), actual.get(0).get(0));
        assertEquals("1", actual.get(1).get(0));
        assertEquals(Long.valueOf(1L), actual.get(0).get(1));
        assertTrue(actual.get(0).get(0) instanceof Integer);
        assertTrue(actual.get(1).get(0) instanceof String);
    }

    @Test
    void crossJoinRowsHoldTheSameElementObjects() {
        StringBuilder left = new StringBuilder("left");
        StringBuilder right = new StringBuilder("right");
        EnumerableList<StringBuilder> source = EnumerableList.of(asList(left));

        EnumerableList<EnumerableList<StringBuilder>> result =
                source.crossJoin(List.of(asList(right)));

        assertSame(left, result.get(0).get(0));
        assertSame(right, result.get(0).get(1));
    }

    @Test
    void crossJoinResultAndEveryRowAreReadOnlyAndShareNoBacking() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2, 3));
        List<List<Integer>> lists = asList(asList(4, 5, 6), asList(7, 8, 9));

        EnumerableList<EnumerableList<Integer>> result = source.crossJoin(lists);

        assertEquals(27, result.size());
        assertEquals(asList(1, 4, 7), new ArrayList<>(result.get(0)));
        assertEquals(asList(3, 6, 9), new ArrayList<>(result.get(26)));
        List<List<Integer>> rowCopies = new ArrayList<>();
        for (EnumerableList<Integer> row : result) {
            rowCopies.add(new ArrayList<>(row));
        }
        LazyFixtures.assertReadOnly(result);
        for (EnumerableList<Integer> row : result) {
            LazyFixtures.assertReadOnly(row);
        }
        for (int index = 0; index < rowCopies.size(); index++) {
            assertEquals(rowCopies.get(index), new ArrayList<>(result.get(index)));
        }
        assertNotSame(result.get(0), result.get(1));
        assertEquals(asList(1, 4, 7), new ArrayList<>(result.get(0)));
        assertEquals(asList(1, 4, 8), new ArrayList<>(result.get(1)));
    }

    @Test
    void crossJoinCopiesEachInputOnceAndIgnoresLaterChanges() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2));
        CountingList<Integer> counted = new CountingList<>(new ArrayList<>(asList(3, 4)));
        List<Integer> mutable = new ArrayList<>(asList(5, 6));
        List<List<Integer>> expected = asList(
                asList(1, 3, 5), asList(1, 3, 6), asList(1, 4, 5), asList(1, 4, 6),
                asList(2, 3, 5), asList(2, 3, 6), asList(2, 4, 5), asList(2, 4, 6));

        EnumerableList<EnumerableList<Integer>> result =
                source.crossJoin(asList(counted, mutable));
        mutable.clear();
        counted.items.clear();

        assertEquals(1, counted.toArrayCalls);
        assertEquals(expected, plain(result));
    }

    @Test
    void crossJoinKeepsNullItems() {
        EnumerableList<String> source = EnumerableList.of(asList((String) null, "x"));

        List<List<String>> actual = plain(source.crossJoin(List.of(asList((String) null))));

        assertEquals(asList(asList((String) null, (String) null),
                asList("x", (String) null)), actual);
        assertNull(actual.get(0).get(0));
    }

    @Test
    void crossJoinNullListsThrowsNullPointerNamingLists() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2));
        EnumerableList<Integer> none = EnumerableList.of(new ArrayList<Integer>());

        NullPointerException full =
                assertThrows(NullPointerException.class, () -> source.crossJoin(null));
        NullPointerException empty =
                assertThrows(NullPointerException.class, () -> none.crossJoin(null));

        assertEquals("lists", full.getMessage());
        assertEquals("lists", empty.getMessage());
    }

    @Test
    void crossJoinNullInnerListThrowsNullPointer() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2));
        List<List<Integer>> lists = asList(asList(3), null);

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> source.crossJoin(lists));

        assertEquals("lists element", error.getMessage());
    }

    @Test
    void crossJoinProductAboveTheCeilingThrowsAndReadsNoElement() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2));
        HugeList huge = new HugeList(Integer.MAX_VALUE / 2 + 1);

        assertTooLarge(() -> source.crossJoin(List.of(huge)),
                asList(2, Integer.MAX_VALUE / 2 + 1));
        assertEquals(0, huge.getCalls);
        assertEquals(0, huge.iteratorCalls);
    }

    @Test
    void crossJoinProductExactlyOneAboveTheCeilingThrows() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2));
        HugeList half = new HugeList((Integer.MAX_VALUE - 8 + 1) / 2);

        assertTooLarge(() -> source.crossJoin(List.of(half)),
                asList(2, (Integer.MAX_VALUE - 8 + 1) / 2));
        assertEquals(0, half.getCalls + half.iteratorCalls);
    }

    @Test
    void crossJoinOverflowInTheFirstMultiplyThrowsTypedErrorWithInputSizes() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1, 2, 3));
        HugeList first = new HugeList(Integer.MAX_VALUE);
        HugeList second = new HugeList(Integer.MAX_VALUE);

        assertTooLarge(() -> source.crossJoin(asList(first, second)),
                asList(3, Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertEquals(0, first.getCalls + second.getCalls);
    }

    @Test
    void crossJoinOverflowInALaterMultiplyThrowsTypedErrorWithInputSizes() {
        EnumerableList<Integer> source = EnumerableList.of(asList(1));
        HugeList first = new HugeList(46340);
        HugeList second = new HugeList(46340);
        HugeList third = new HugeList(2);

        assertTooLarge(() -> source.crossJoin(asList(first, second, third)),
                asList(1, 46340, 46340, 2));
        assertEquals(0, first.getCalls + second.getCalls + third.getCalls);
    }

    @Test
    void crossJoinDecidesOnTheCopyWhenSizeChangesBetweenCalls() {
        EnumerableList<Object> source = EnumerableList.of(asList((Object) 1, 2));
        ChangingList<String> changing = new ChangingList<>(asList("a", "b"));

        List<List<Object>> actual = plain(source.crossJoin(List.of(changing)));

        assertEquals(expectedRows(asList(1, "a"), asList(1, "b"), asList(2, "a"),
                asList(2, "b")), actual);
    }
}
