// --- about start ---
// desc: Tests concat and zipAll; zip is in EnumerableListZipTest.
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import org.aristonis.diwan.collection.internal.ListCombining;
import org.junit.jupiter.api.Test;

class EnumerableListCombineTest {

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static EnumerableList<Integer> ints(Integer... items) {
        return EnumerableList.of(asList(items));
    }

    // concat(items)

    @Test
    void concatAppendsTheItemsAfterTheReceiver() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.concat(asList(4, 5, 6));

        assertEquals(asList(1, 2, 3, 4, 5, 6), result);
    }

    @Test
    void concatAcceptsASet() {
        EnumerableList<Integer> list = ints(1, 2);
        Set<Integer> set = new LinkedHashSet<>(asList(3, 4));

        EnumerableList<Integer> result = list.concat(set);

        assertEquals(asList(1, 2, 3, 4), result);
    }

    @Test
    void concatAcceptsAnotherEnumerableList() {
        EnumerableList<Integer> list = ints(1, 2);

        EnumerableList<Integer> result = list.concat(ints(3, 4));

        assertEquals(asList(1, 2, 3, 4), result);
    }

    @Test
    void concatAcceptsAPlainIterable() {
        EnumerableList<Integer> list = ints(1, 2);
        List<Integer> backing = asList(3, 4);
        Iterable<Integer> iterable = () -> {
            Iterator<Integer> inner = backing.iterator();
            return inner;
        };

        EnumerableList<Integer> result = list.concat(iterable);

        assertEquals(asList(1, 2, 3, 4), result);
    }

    @Test
    void concatKeepsANullElementFromTheItems() {
        EnumerableList<Integer> list = ints(1, 2);

        EnumerableList<Integer> result = list.concat(asList((Integer) null));

        assertEquals(asList(1, 2, null), result);
    }

    @Test
    void concatLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = ints(1, 2);

        list.concat(asList(3, 4));

        assertEquals(asList(1, 2), list);
    }

    @Test
    void concatReturnsANewInstance() {
        EnumerableList<Integer> list = ints(1, 2);

        EnumerableList<Integer> result = list.concat(asList(3));

        assertNotSame(list, result);
    }

    @Test
    void concatOnAnEmptyReceiverGivesTheItemsAsANewList() {
        EnumerableList<Integer> list = ints();
        List<Integer> items = new ArrayList<>(asList(7, 8));

        EnumerableList<Integer> result = list.concat(items);

        assertEquals(asList(7, 8), result);
        assertNotSame(items, result);
    }

    @Test
    void concatOfAnEmptyIterableGivesAnEqualCopy() {
        EnumerableList<Integer> list = ints(1, 2);

        EnumerableList<Integer> result = list.concat(new ArrayList<Integer>());

        assertEquals(asList(1, 2), result);
        assertNotSame(list, result);
    }

    @Test
    void concatOfTheListWithItselfDoublesIt() {
        EnumerableList<Integer> list = ints(1, 2);

        EnumerableList<Integer> result = list.concat(list);

        assertEquals(asList(1, 2, 1, 2), result);
        assertEquals(asList(1, 2), list);
    }

    @Test
    void concatRejectsNullItems() {
        EnumerableList<Integer> list = ints(1);
        Iterable<Integer> items = null;

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.concat(items));

        assertEquals("items", e.getMessage());
    }

    // zipAll(other, combiner)

    @Test
    void zipAllCombinesElementsPairwise() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<String> result = list.zipAll(asList(4, 5, 6), (a, b) -> a + ":" + b);

        assertEquals(asList("1:4", "2:5", "3:6"), result);
    }

    @Test
    void zipAllWithALongerOtherPassesNullForTheMissingReceiverElement() {
        EnumerableList<Integer> list = ints(1, 2, 3);
        List<String> seen = new ArrayList<>();

        EnumerableList<String> result = list.zipAll(asList(4, 5, 6, 7), (a, b) -> {
            seen.add(a + ":" + b);
            return a + ":" + b;
        });

        assertEquals(4, result.size());
        assertEquals(asList("1:4", "2:5", "3:6", "null:7"), seen);
    }

    @Test
    void zipAllWithAShorterOtherPassesNullForTheMissingOtherElement() {
        EnumerableList<Integer> list = ints(1, 2, 3);
        List<String> seen = new ArrayList<>();

        EnumerableList<String> result = list.zipAll(asList(4), (a, b) -> {
            seen.add(a + ":" + b);
            return a + ":" + b;
        });

        assertEquals(3, result.size());
        assertEquals(asList("1:4", "2:null", "3:null"), seen);
    }

    @Test
    void zipAllPassesANullReceiverElementAsNull() {
        EnumerableList<String> list = EnumerableList.of(asList("a", (String) null));
        List<String> seen = new ArrayList<>();

        list.zipAll(asList(1, 2), (a, b) -> {
            seen.add(a + ":" + b);
            return a;
        });

        assertEquals(asList("a:1", "null:2"), seen);
    }

    @Test
    void zipAllKeepsANullCombinerResult() {
        EnumerableList<Integer> list = ints(1, 2);

        EnumerableList<String> result = list.zipAll(asList(3, 4), (a, b) -> null);

        assertEquals(asList((String) null, null), result);
    }

    @Test
    void zipAllOfTwoEmptySidesGivesAnEmptyList() {
        EnumerableList<Integer> list = ints();
        List<String> other = new ArrayList<>();

        EnumerableList<String> result = list.zipAll(other, (a, b) -> a + b);

        assertTrue(result.isEmpty());
    }

    @Test
    void zipAllOnAnEmptyReceiverCallsTheCombinerWithNullAsFirstArgument() {
        EnumerableList<Integer> list = ints();
        List<Integer> firsts = new ArrayList<>();

        EnumerableList<String> result = list.zipAll(asList("x", "y"), (a, b) -> {
            firsts.add(a);
            return b;
        });

        assertEquals(asList(null, null), firsts);
        assertEquals(asList("x", "y"), result);
    }

    @Test
    void zipAllWithAnEmptyOtherCallsTheCombinerWithNullAsSecondArgument() {
        EnumerableList<Integer> list = ints(1, 2);
        List<String> seconds = new ArrayList<>();

        EnumerableList<Integer> result = list.zipAll(new ArrayList<String>(), (a, b) -> {
            seconds.add(b);
            return a;
        });

        assertEquals(asList(null, null), seconds);
        assertEquals(asList(1, 2), result);
    }

    @Test
    void zipAllAcceptsASetAsTheOtherSide() {
        EnumerableList<Integer> list = ints(1, 2);
        Set<String> set = new LinkedHashSet<>(asList("a", "b"));

        EnumerableList<String> result = list.zipAll(set, (a, b) -> a + b);

        assertEquals(asList("1a", "2b"), result);
    }

    @Test
    void zipAllMixesElementTypesAcrossTheReceiverTheOtherSideAndTheResult() {
        EnumerableList<Integer> list = ints(1, 2);
        EnumerableList<String> other = strings("a", "b");

        EnumerableList<String> result = list.zipAll(other, (n, s) -> s.repeat(n));

        assertEquals(asList("a", "bb"), result);
    }

    @Test
    void zipAllLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = ints(1, 2);

        list.zipAll(asList(3, 4), (a, b) -> a + b);

        assertEquals(asList(1, 2), list);
    }

    @Test
    void zipAllRejectsNullOther() {
        EnumerableList<Integer> list = ints(1);
        Iterable<Integer> other = null;

        NullPointerException e =
                assertThrows(NullPointerException.class, () -> list.zipAll(other, (a, b) -> a));

        assertEquals("other", e.getMessage());
    }

    @Test
    void zipAllRejectsNullCombiner() {
        EnumerableList<Integer> list = ints(1);
        BiFunction<Integer, Integer, Integer> combiner = null;

        NullPointerException e =
                assertThrows(NullPointerException.class, () -> list.zipAll(asList(1), combiner));

        assertEquals("combiner", e.getMessage());
    }

    @Test
    void zipAllWithBothArgumentsNullNamesTheOtherSideFirst() {
        EnumerableList<Integer> list = ints(1);
        Iterable<Integer> other = null;
        BiFunction<Integer, Integer, Integer> combiner = null;

        NullPointerException e =
                assertThrows(NullPointerException.class, () -> list.zipAll(other, combiner));

        assertEquals("other", e.getMessage());
    }

    // zipAll(other, combiner): how often each side is asked

    /** A list whose iterator is the counting iterable's, so the receiver side can be counted. */
    private static final class CountedList<T> extends AbstractList<T> {

        private final List<T> items;
        private final LazyFixtures.PullCountingIterable<T> counting;

        CountedList(LazyFixtures.PullCountingIterable<T> counting, List<T> items) {
            this.counting = counting;
            this.items = items;
        }

        @Override
        public Iterator<T> iterator() {
            return counting.iterator();
        }

        @Override
        public T get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    private static void assertNothingAfterTheEnd(List<String> log) {
        int end = log.indexOf("hasNext:false");
        assertEquals(end, log.lastIndexOf("hasNext:false"));
        assertEquals(log.size() - 1, end);
    }

    @Test
    void zipAllAsksAShorterReceiverThreeTimesAndALongerOtherFiveTimes() {
        List<Integer> a = asList(1, 2);
        LazyFixtures.PullCountingIterable<Integer> left =
                new LazyFixtures.PullCountingIterable<>(a);
        LazyFixtures.PullCountingIterable<Integer> right =
                new LazyFixtures.PullCountingIterable<>(asList(10, 20, 30, 40));

        List<String> result = ListCombining.zipAll(new CountedList<>(left, a), right,
                (x, y) -> x + "," + y);

        assertEquals(asList("1,10", "2,20", "null,30", "null,40"), result);
        assertEquals(3, left.explicitHasNextCalls());
        assertEquals(2, left.explicitNextCalls());
        assertEquals(5, right.explicitHasNextCalls());
        assertEquals(4, right.explicitNextCalls());
        assertEquals(asList("hasNext:true", "next", "hasNext:true", "next", "hasNext:false"),
                left.callLog());
        assertNothingAfterTheEnd(left.callLog());
        assertNothingAfterTheEnd(right.callLog());
    }

    @Test
    void zipAllAsksALongerReceiverFiveTimesAndAShorterOtherThreeTimes() {
        List<Integer> a = asList(10, 20, 30, 40);
        LazyFixtures.PullCountingIterable<Integer> left =
                new LazyFixtures.PullCountingIterable<>(a);
        LazyFixtures.PullCountingIterable<Integer> right =
                new LazyFixtures.PullCountingIterable<>(asList(1, 2));

        List<String> result = ListCombining.zipAll(new CountedList<>(left, a), right,
                (x, y) -> x + "," + y);

        assertEquals(asList("10,1", "20,2", "30,null", "40,null"), result);
        assertEquals(5, left.explicitHasNextCalls());
        assertEquals(4, left.explicitNextCalls());
        assertEquals(3, right.explicitHasNextCalls());
        assertEquals(2, right.explicitNextCalls());
        assertNothingAfterTheEnd(left.callLog());
        assertNothingAfterTheEnd(right.callLog());
    }

    @Test
    void zipAllOfEqualLengthSidesAsksEachSideThreeTimesForTwoRounds() {
        List<Integer> a = asList(1, 2);
        LazyFixtures.PullCountingIterable<Integer> left =
                new LazyFixtures.PullCountingIterable<>(a);
        LazyFixtures.PullCountingIterable<Integer> right =
                new LazyFixtures.PullCountingIterable<>(asList(3, 4));

        List<String> result = ListCombining.zipAll(new CountedList<>(left, a), right,
                (x, y) -> x + "," + y);

        assertEquals(asList("1,3", "2,4"), result);
        assertEquals(3, left.explicitHasNextCalls());
        assertEquals(3, right.explicitHasNextCalls());
        assertNothingAfterTheEnd(left.callLog());
        assertNothingAfterTheEnd(right.callLog());
    }

    @Test
    void zipAllOfTwoEmptyCountedSidesAsksEachSideOnce() {
        List<Integer> a = new ArrayList<>();
        LazyFixtures.PullCountingIterable<Integer> left =
                new LazyFixtures.PullCountingIterable<>(a);
        LazyFixtures.PullCountingIterable<Integer> right =
                new LazyFixtures.PullCountingIterable<>(new ArrayList<Integer>());

        List<String> result = ListCombining.zipAll(new CountedList<>(left, a), right,
                (x, y) -> x + "," + y);

        assertEquals(new ArrayList<String>(), result);
        assertEquals(asList("hasNext:false"), left.callLog());
        assertEquals(asList("hasNext:false"), right.callLog());
    }

    @Test
    void zipAllPadsCountedSidesThatHoldNullItems() {
        List<Integer> a = asList(null, 2);
        LazyFixtures.PullCountingIterable<Integer> left =
                new LazyFixtures.PullCountingIterable<>(a);
        LazyFixtures.PullCountingIterable<Integer> right =
                new LazyFixtures.PullCountingIterable<>(asList(10, null, 30));

        List<String> result = ListCombining.zipAll(new CountedList<>(left, a), right,
                (x, y) -> x + "," + y);

        assertEquals(asList("null,10", "2,null", "null,30"), result);
        assertNothingAfterTheEnd(left.callLog());
        assertNothingAfterTheEnd(right.callLog());
    }

    @Test
    void zipAllEndsALazyOtherPassWhenTheCombinerThrows() {
        LazyFixtures.CloseCountingSource<Integer> source =
                new LazyFixtures.CloseCountingSource<>(asList(10, 20, 30));
        IllegalStateException boom = new IllegalStateException("boom");
        int[] calls = {0};

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> ints(1, 2, 3).zipAll(LazyEnumerable.from(source), (x, y) -> {
                    if (++calls[0] == 2) {
                        throw boom;
                    }
                    return x + y;
                }));

        assertSame(boom, thrown);
        assertEquals(1, source.closeCount());
    }

    @Test
    void zipAllLeavesARawAutoCloseableOtherOpen() {
        LazyFixtures.CloseCountingSource<Integer> source =
                new LazyFixtures.CloseCountingSource<>(asList(10, 20, 30));
        IllegalStateException boom = new IllegalStateException("boom");

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> ints(1, 2, 3).zipAll(source, (x, y) -> {
                    throw boom;
                }));

        assertSame(boom, thrown);
        assertEquals(0, source.closeCount());
    }

    @Test
    void zipAllWithALazyOtherGivesTheSameResultAsAList() {
        LazyFixtures.CloseCountingSource<Integer> source =
                new LazyFixtures.CloseCountingSource<>(asList(10, 20));

        List<Integer> result = ints(1, 2, 3).zipAll(LazyEnumerable.from(source),
                (x, y) -> x + (y == null ? 0 : y));

        assertEquals(asList(11, 22, 3), result);
    }
}
