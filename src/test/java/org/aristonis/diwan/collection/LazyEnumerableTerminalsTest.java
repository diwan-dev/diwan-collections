// --- about start ---
// desc: Tests that the lazy view's terminals give the eager results, copy and read once, refuse
//       mutation, and close the source once when their own callbacks fail.
// outline: eagerReadsOnce, eagerCopies, eagerIgnoresHooks, readOnlyResults, mutationKeepsSource,
//          lazyViewTerminals, throwingCallbacks, closeOnce, countKeepsNoCopy, nullElements,
//          resultsIgnoreLaterListChanges
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.aristonis.diwan.collection.list.ListBridge;
import org.junit.jupiter.api.Test;

class LazyEnumerableTerminalsTest {

    private static final int LARGE_SIZE = 20_000;

    private static List<Integer> oneToFive() {
        return Arrays.asList(1, 2, 3, 4, 5);
    }

    private static final class Bomb {

        private final Runnable onHash;

        Bomb(Runnable onHash) {
            this.onHash = onHash;
        }

        @Override
        public int hashCode() {
            onHash.run();
            throw new IllegalStateException("hash failed");
        }

        @Override
        public boolean equals(Object other) {
            return this == other;
        }
    }

    private static final class MutableCounting extends HookedListFixtures.Counting<Integer> {

        private final List<Integer> backing;

        MutableCounting(List<Integer> backing) {
            super(backing);
            this.backing = backing;
        }

        @Override
        public Integer get(int index) {
            return backing.get(index);
        }

        @Override
        public int size() {
            return backing.size();
        }
    }

    @Test
    void eagerReadsTheSourceOnceAndTheResultCanBeReadTwice() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(oneToFive());

        EnumerableList<Integer> result = LazyEnumerable.from(source).eager();
        List<Integer> firstRead = new ArrayList<>(result);
        List<Integer> secondRead = new ArrayList<>(result);

        assertEquals(5, source.nextCalls());
        assertEquals(1, source.iteratorCalls());
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), firstRead);
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), secondRead);
        assertEquals(1, source.iteratorCalls());
        assertEquals(5, source.nextCalls());
    }

    @Test
    void eagerOverAdoptedViewDoesNotSeeLaterChangesToTheBackingList() {
        List<Integer> backing = new ArrayList<>(oneToFive());
        EnumerableList<Integer> view = EnumerableList.adopt(backing);

        EnumerableList<Integer> result = view.lazy().map(x -> x).eager();
        backing.add(6);
        backing.set(0, 99);

        assertEquals(Arrays.asList(1, 2, 3, 4, 5), new ArrayList<>(result));
        assertEquals(5, result.size());
        assertEquals(6, backing.size());
    }

    @Test
    void eagerOverHookSubclassIsCopiedWithoutHookCallsAndIgnoresLaterChanges() {
        List<Integer> backing = new ArrayList<>(oneToFive());
        MutableCounting source = new MutableCounting(backing);

        EnumerableList<Integer> result = source.lazy().filter(x -> x > 1).eager();
        backing.add(6);
        backing.set(1, 99);

        assertTrue(ListBridge.isCopied(result));
        assertEquals(0, source.newListCalls());
        assertEquals(0, source.received().size());
        assertEquals(Arrays.asList(2, 3, 4, 5), new ArrayList<>(result));
        assertEquals(Arrays.asList(1, 99, 3, 4, 5, 6), new ArrayList<>(backing));
    }

    @Test
    void everyResultOfANonEmptyChainRefusesMutation() {
        List<String> expected = Arrays.asList("a", "bb", "cc", "ddd");
        LazyEnumerable<String> chain = LazyEnumerable.from(expected).filter(x -> true);

        assertEquals(4, chain.toList().size());
        LazyFixtures.assertReadOnly(chain.eager());
        LazyFixtures.assertReadOnly(chain.toList());
        LazyFixtures.assertReadOnly(chain.toSet());
        LazyFixtures.assertReadOnly(chain.toMap(x -> x));
        LazyFixtures.assertReadOnly(chain.toMap(x -> x, String::length));
        EnumerableMap<Integer, EnumerableList<String>> groups = chain.groupBy(String::length);
        assertEquals(3, groups.size());
        assertEquals(Arrays.asList("bb", "cc"), new ArrayList<>(groups.get(2)));
    }

    @Test
    void groupedResultWithTwoElementGroupsPassesTheReadOnlyKit() {
        LazyEnumerable<Integer> chain = LazyEnumerable.from(oneToFive()).map(x -> x * 1);

        EnumerableMap<Boolean, EnumerableList<Integer>> groups = chain.groupBy(x -> x < 3);

        assertEquals(Arrays.asList(1, 2), new ArrayList<>(groups.get(true)));
        assertEquals(Arrays.asList(3, 4, 5), new ArrayList<>(groups.get(false)));
        LazyFixtures.assertReadOnly(groups);
    }

    @Test
    void mutatingResultsNeverChangesAReReadOfTheSource() {
        List<Integer> backing = new ArrayList<>(oneToFive());
        EnumerableList<Integer> source = EnumerableList.adopt(backing);
        LazyEnumerable<Integer> chain = source.lazy().filter(x -> x != 3);

        List<Integer> list = chain.toList();
        Set<Integer> set = chain.toSet();
        EnumerableList<Integer> eager = chain.eager();
        LazyFixtures.assertReadOnly(list);
        assertThrows(UnsupportedOperationException.class, () -> set.add(7));
        assertThrows(UnsupportedOperationException.class, () -> eager.set(0, 7));
        assertThrows(UnsupportedOperationException.class, () -> eager.add(7));

        assertEquals(Arrays.asList(1, 2, 4, 5), chain.toList());
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), new ArrayList<>(source));
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), backing);
    }

    @Test
    void nullElementsPassThroughEveryTerminal() {
        LazyEnumerable<String> chain = LazyEnumerable.from(Arrays.asList(null, "a", null));
        Map<String, String> expectedMap = new LinkedHashMap<>();
        expectedMap.put("n", null);
        expectedMap.put("a", "a");

        assertEquals(3L, chain.count());
        assertEquals(Arrays.asList(null, "a", null), chain.toList());
        assertEquals(Arrays.asList(null, "a", null), new ArrayList<>(chain.eager()));
        Set<String> set = chain.toSet();
        assertEquals(2, set.size());
        assertTrue(set.contains(null));
        assertTrue(set.contains("a"));
        assertEquals(expectedMap, chain.toMap(x -> x == null ? "n" : x));
        EnumerableMap<Boolean, EnumerableList<String>> groups = chain.groupBy(x -> x == null);
        assertEquals(2, groups.size());
        assertEquals(Arrays.asList(null, null), new ArrayList<>(groups.get(true)));
        assertEquals(Arrays.asList("a"), new ArrayList<>(groups.get(false)));
    }

    @Test
    void resultsDoNotChangeWhenTheCallersListChangesAfterwards() {
        List<Integer> backing = new ArrayList<>(oneToFive());
        LazyEnumerable<Integer> chain = LazyEnumerable.from(backing);

        List<Integer> list = chain.toList();
        Set<Integer> set = chain.toSet();
        Map<Integer, Integer> map = chain.toMap(x -> x);
        backing.add(6);
        backing.set(0, 99);

        Set<Integer> expectedSet = new LinkedHashSet<>(oneToFive());
        Map<Integer, Integer> expectedMap = new LinkedHashMap<>();
        for (int i = 1; i <= 5; i++) {
            expectedMap.put(i, i);
        }
        assertEquals(oneToFive(), list);
        assertEquals(expectedSet, set);
        assertEquals(expectedMap, map);
    }

    @Test
    void lazyFilterTerminalsGiveTheEagerResultsAndPullOnlyWhatTheyNeed() {
        List<Integer> expectedOdd = Arrays.asList(1, 3, 5);
        PullCountingIterable<Integer> source = new PullCountingIterable<>(oneToFive());
        LazyEnumerable<Integer> odd = LazyEnumerable.from(source).filter(x -> x % 2 == 1);

        assertEquals(3, expectedOdd.size());
        assertEquals(expectedOdd, odd.toList());
        assertEquals(5, source.nextCalls());
        assertEquals(3, odd.count());
        assertEquals(10, source.nextCalls());
        assertFalse(odd.isEmpty());
        assertEquals(11, source.nextCalls());
        assertEquals(Optional.of(1), odd.findFirst());
        assertEquals(12, source.nextCalls());
        assertEquals(Arrays.asList(5, 5, 1, 1), source.pullsPerPass());
    }

    @Test
    void lazyStreamGivesTheEagerElementsAndReadsTheWholeChain() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(oneToFive());
        LazyEnumerable<Integer> odd = LazyEnumerable.from(source).filter(x -> x % 2 == 1);

        List<Integer> streamed;
        try (Stream<Integer> stream = odd.stream()) {
            streamed = stream.toList();
        }

        assertEquals(Arrays.asList(1, 3, 5), streamed);
        assertEquals(5, source.nextCalls());
        assertEquals(1, source.iteratorCalls());
    }

    @Test
    void lazyToSetToMapAndGroupByGiveTheEagerResults() {
        LazyEnumerable<String> chain = LazyEnumerable.from(Arrays.asList("a", "bb", "cc", "ddd"));
        Set<String> expectedSet = new LinkedHashSet<>(Arrays.asList("a", "bb", "cc", "ddd"));
        Map<Integer, String> expectedByLength = new LinkedHashMap<>();
        expectedByLength.put(1, "a");
        expectedByLength.put(2, "cc");
        expectedByLength.put(3, "ddd");
        Map<String, Integer> expectedLengths = new LinkedHashMap<>();
        expectedLengths.put("a", 1);
        expectedLengths.put("bb", 2);
        expectedLengths.put("cc", 2);
        expectedLengths.put("ddd", 3);

        assertEquals(4, expectedSet.size());
        assertEquals(expectedSet, chain.toSet());
        assertEquals(expectedByLength, chain.toMap(String::length));
        assertEquals(expectedLengths, chain.toMap(x -> x, String::length));
        EnumerableMap<Integer, EnumerableList<String>> groups = chain.groupBy(String::length);
        assertEquals(Arrays.asList("a"), new ArrayList<>(groups.get(1)));
        assertEquals(Arrays.asList("bb", "cc"), new ArrayList<>(groups.get(2)));
        assertEquals(Arrays.asList("ddd"), new ArrayList<>(groups.get(3)));
    }

    @Test
    void findFirstOverNullThenOneIsEmptyNotEmptyAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(Arrays.asList(null, 1));

        LazyEnumerable<Integer> chain = LazyEnumerable.from(source);
        Optional<Integer> first = chain.findFirst();

        assertEquals(Optional.empty(), first);
        assertEquals(1, source.closeCount());
        CloseCountingSource<Integer> other = new CloseCountingSource<>(Arrays.asList(null, 1));
        assertFalse(LazyEnumerable.from(other).isEmpty());
        assertEquals(1, other.closeCount());
    }

    @Test
    void toMapWithAKeyThatThrowsOnTheThirdElementRethrowsAndClosesOnce() {
        CloseCountingSource<String> source = new CloseCountingSource<>(
                Arrays.asList("a", "b", "c", "d", "e"));
        List<String> read = new ArrayList<>();
        List<String> keyed = new ArrayList<>();
        List<Integer> closedAtKey = new ArrayList<>();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(source).tapEach(read::add).toMap(x -> {
                    closedAtKey.add(source.closeCount());
                    keyed.add(x);
                    if (keyed.size() == 3) {
                        throw new IllegalStateException("key failed");
                    }
                    return x;
                }));

        assertEquals("key failed", thrown.getMessage());
        assertEquals(Arrays.asList(1, 1, 1), closedAtKey);
        assertEquals(Arrays.asList("a", "b", "c", "d", "e"), read);
        assertEquals(Arrays.asList("a", "b", "c"), keyed);
        assertEquals(1, source.closeCount());
    }

    @Test
    void toMapWithValueThatThrowsRethrowsAndClosesOnce() {
        CloseCountingSource<String> source = new CloseCountingSource<>(
                Arrays.asList("a", "b", "c"));
        List<String> read = new ArrayList<>();

        assertThrows(IllegalArgumentException.class,
                () -> LazyEnumerable.from(source).tapEach(read::add).toMap(x -> x, x -> {
                    if (x.equals("c")) {
                        throw new IllegalArgumentException("value failed");
                    }
                    return x;
                }));

        assertEquals(Arrays.asList("a", "b", "c"), read);
        assertEquals(1, source.closeCount());
    }

    @Test
    void groupByWithAKeyThatThrowsOnTheThirdElementRethrowsAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(oneToFive());
        List<Integer> read = new ArrayList<>();
        List<Integer> keyed = new ArrayList<>();
        List<Integer> closedAtKey = new ArrayList<>();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(source).tapEach(read::add).groupBy(x -> {
                    closedAtKey.add(source.closeCount());
                    keyed.add(x);
                    if (keyed.size() == 3) {
                        throw new IllegalStateException("group failed");
                    }
                    return x % 2;
                }));

        assertEquals("group failed", thrown.getMessage());
        assertEquals(Arrays.asList(1, 1, 1), closedAtKey);
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), read);
        assertEquals(Arrays.asList(1, 2, 3), keyed);
        assertEquals(1, source.closeCount());
    }

    @Test
    void toSetOverElementsWhoseHashCodeThrowsRethrowsAndClosesOnce() {
        List<Integer> closedAtHash = new ArrayList<>();
        List<CloseCountingSource<Bomb>> holder = new ArrayList<>();
        Runnable recordClose = () -> closedAtHash.add(holder.get(0).closeCount());
        Bomb first = new Bomb(recordClose);
        Bomb second = new Bomb(recordClose);
        CloseCountingSource<Bomb> source = new CloseCountingSource<>(Arrays.asList(first, second));
        holder.add(source);
        List<Bomb> read = new ArrayList<>();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(source).tapEach(read::add).toSet());

        assertEquals("hash failed", thrown.getMessage());
        assertFalse(closedAtHash.isEmpty());
        assertTrue(closedAtHash.stream().allMatch(count -> count == 1));
        assertEquals(2, read.size());
        assertSame(first, read.get(0));
        assertSame(second, read.get(1));
        assertEquals(1, source.closeCount());
    }

    @Test
    void anErrorFromACallbackIsRethrownAndTheSourceClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(oneToFive());
        List<Integer> read = new ArrayList<>();

        AssertionError thrown = assertThrows(AssertionError.class,
                () -> LazyEnumerable.from(source).tapEach(read::add).groupBy(x -> {
                    throw new AssertionError("fatal key");
                }));

        assertEquals("fatal key", thrown.getMessage());
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), read);
        assertEquals(1, source.closeCount());
    }

    @Test
    void anErrorWhileReadingClosesTheSourceOnceForToListAndEager() {
        CloseCountingSource<Integer> toListSource = new CloseCountingSource<>(oneToFive());
        CloseCountingSource<Integer> eagerSource = new CloseCountingSource<>(oneToFive());
        List<Integer> toListRead = new ArrayList<>();
        List<Integer> eagerRead = new ArrayList<>();

        assertThrows(OutOfMemoryError.class, () -> LazyEnumerable.from(toListSource)
                .tapEach(x -> {
                    toListRead.add(x);
                    if (x == 4) {
                        throw new OutOfMemoryError("pass failed");
                    }
                }).toList());
        assertThrows(OutOfMemoryError.class, () -> LazyEnumerable.from(eagerSource)
                .tapEach(x -> {
                    eagerRead.add(x);
                    if (x == 2) {
                        throw new OutOfMemoryError("pass failed");
                    }
                }).eager());

        assertEquals(Arrays.asList(1, 2, 3, 4), toListRead);
        assertEquals(Arrays.asList(1, 2), eagerRead);
        assertEquals(1, toListSource.closeCount());
        assertEquals(1, eagerSource.closeCount());
    }

    @Test
    void normalToMapClosesOnceAtTheEndAndTheMapIsCorrect() {
        CloseCountingSource<String> source = new CloseCountingSource<>(
                Arrays.asList("a", "bb", "ccc"));
        List<String> read = new ArrayList<>();
        Map<Integer, String> expected = new LinkedHashMap<>();
        expected.put(1, "a");
        expected.put(2, "bb");
        expected.put(3, "ccc");

        Map<Integer, String> result = LazyEnumerable.from(source).tapEach(read::add)
                .toMap(String::length);

        assertEquals(3, expected.size());
        assertEquals(expected, result);
        assertEquals(Arrays.asList("a", "bb", "ccc"), read);
        assertEquals(1, source.closeCount());
    }

    @Test
    void countOverALargeSourceOnlyPullsAndKeepsNoCopy() {
        List<Integer> items = new ArrayList<>();
        for (int i = 0; i < LARGE_SIZE; i++) {
            items.add(i);
        }
        PullCountingIterable<Integer> source = new PullCountingIterable<>(items);

        long count = LazyEnumerable.from(source).count();

        assertEquals(20_000, count);
        assertEquals(20_000, source.nextCalls());
        assertEquals(1, source.iteratorCalls());
    }

    @Test
    void countClosesTheSourceAtTheEndAndWhenAStepFails() {
        CloseCountingSource<Integer> endSource = new CloseCountingSource<>(oneToFive());
        CloseCountingSource<Integer> failSource = new CloseCountingSource<>(oneToFive());
        List<Integer> read = new ArrayList<>();

        long count = LazyEnumerable.from(endSource).count();
        assertThrows(IllegalStateException.class, () -> LazyEnumerable.from(failSource)
                .tapEach(x -> {
                    read.add(x);
                    if (x == 3) {
                        throw new IllegalStateException("step failed");
                    }
                }).count());

        assertEquals(5, count);
        assertEquals(1, endSource.closeCount());
        assertEquals(Arrays.asList(1, 2, 3), read);
        assertEquals(1, failSource.closeCount());
    }
}
