// --- about start ---
// desc: Tests the lazy chunkBy(key) step: runs by equal adjacent keys, equality rules, parity with the list form, per-pass state, one key call per element, one look-ahead and exact read counts, null key, the iterator protocol, a failing key or source, closing, and read-only independent runs.
// outline: runs, keyEquality, parity, perPassState, keyCalls, readCounts, nullKey, iteratorProtocol, failures, closing, readOnlyAndIndependent
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Function;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.OneShotSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableChunkByTest {

    private static final Function<Object, Object> SELF = x -> x;

    private static List<Integer> sevenNumbers() {
        return asList(1, 1, 2, 2, 3, 3, 3);
    }

    private static void assertPassFinished(Iterator<?> pass) {
        assertFalse(pass.hasNext());
        assertThrows(NoSuchElementException.class, pass::next);
    }

    private static <T> void assertSameAsTheListForm(List<T> source, Function<? super T, ?> key) {
        EnumerableList<EnumerableList<T>> eager = EnumerableList.of(source).chunkBy(key);

        List<EnumerableList<T>> lazy = LazyEnumerable.from(source).chunkBy(key).toList();

        assertEquals(eager.size(), lazy.size());
        assertEquals(eager, lazy);
    }

    /** A key whose equals is true when two values are at most one apart; it is not transitive. */
    private static final class Near {

        private final int value;

        Near(int value) {
            this.value = value;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Near near && Math.abs(near.value - value) <= 1;
        }

        @Override
        public int hashCode() {
            return 0;
        }
    }

    private record Row(String parent, int number) {
    }

    private record Address(String city) {
    }

    private record Person(String name, Address address) {
    }

    @Test
    void chunkByGroupsAdjacentElementsWithEqualKeys() {
        List<EnumerableList<Integer>> runs =
                LazyEnumerable.from(sevenNumbers()).chunkBy(x -> x).toList();

        assertEquals(3, runs.size());
        assertEquals(asList(1, 1), runs.get(0));
        assertEquals(asList(2, 2), runs.get(1));
        assertEquals(asList(3, 3, 3), runs.get(2));
    }

    @Test
    void chunkByStartsANewRunWhereEqualKeysAreNotAdjacent() {
        List<Row> rows = asList(new Row("a", 1), new Row("a", 2), new Row("b", 3),
                new Row("b", 4), new Row("a", 5));

        List<EnumerableList<Row>> runs = LazyEnumerable.from(rows).chunkBy(Row::parent).toList();

        assertEquals(3, runs.size());
        assertEquals(asList(rows.get(0), rows.get(1)), runs.get(0));
        assertEquals(asList(rows.get(2), rows.get(3)), runs.get(1));
        assertEquals(asList(rows.get(4)), runs.get(2));
    }

    @Test
    void chunkByKeepsTheSameElementObjectsWhenTheKeyIsANestedField() {
        Person first = new Person("r1", new Address("NY"));
        Person second = new Person("r2", new Address("NY"));
        Person third = new Person("r3", new Address("LA"));

        List<EnumerableList<Person>> runs = LazyEnumerable.from(asList(first, second, third))
                .chunkBy(person -> person.address().city()).toList();

        assertEquals(2, runs.size());
        assertEquals(2, runs.get(0).size());
        assertSame(first, runs.get(0).get(0));
        assertSame(second, runs.get(0).get(1));
        assertEquals(1, runs.get(1).size());
        assertSame(third, runs.get(1).get(0));
    }

    @Test
    void chunkByOfAnEmptySourceGivesNoRunAndNeverCallsTheKey() {
        List<Object> calls = new ArrayList<>();
        CloseCountingSource<Integer> source = new CloseCountingSource<>(new ArrayList<>());

        List<EnumerableList<Integer>> runs = LazyEnumerable.from(source)
                .chunkBy(x -> calls.add(x)).toList();

        assertEquals(0, runs.size());
        assertEquals(0, calls.size());
        assertEquals(1, source.closeCount());
    }

    @Test
    void chunkByOfOneElementGivesOneRunAndCallsTheKeyOnce() {
        List<Object> calls = new ArrayList<>();

        List<EnumerableList<String>> runs = LazyEnumerable.from(asList("A"))
                .chunkBy(x -> calls.add(x)).toList();

        assertEquals(1, runs.size());
        assertEquals(asList("A"), runs.get(0));
        assertEquals(asList("A"), calls);
    }

    @Test
    void aLastOneElementRunAfterACarryIsGiven() {
        List<EnumerableList<String>> runs =
                LazyEnumerable.from(asList("A", "A", "B")).chunkBy(x -> x).toList();

        assertEquals(2, runs.size());
        assertEquals(asList("A", "A"), runs.get(0));
        assertEquals(asList("B"), runs.get(1));
    }

    @Test
    void falsyKeysAreRealKeysAndEqualOnesShareARun() {
        List<Object> source = asList(0, 0, "", "", false, false, new ArrayList<>(),
                new ArrayList<>(), null, null);

        List<EnumerableList<Object>> runs = LazyEnumerable.from(source).chunkBy(SELF).toList();

        assertEquals(5, runs.size());
        for (EnumerableList<Object> run : runs) {
            assertEquals(2, run.size());
        }
        assertEquals(asList(null, null), runs.get(4));
    }

    @Test
    void aNullKeyIsNotEqualToTheTextNull() {
        List<EnumerableList<Object>> runs = LazyEnumerable.from(asList((Object) null, "null"))
                .chunkBy(SELF).toList();

        assertEquals(2, runs.size());
        assertEquals(asList((Object) null), runs.get(0));
        assertEquals(asList("null"), runs.get(1));
    }

    @Test
    void keysOfDifferentTypesAreDifferentKeys() {
        List<Object> source = asList(1, 1, 1L, "1", 1.0, true);

        List<EnumerableList<Object>> runs = LazyEnumerable.from(source).chunkBy(SELF).toList();

        assertEquals(5, runs.size());
        assertEquals(asList(1, 1), runs.get(0));
        assertEquals(asList(1L), runs.get(1));
        assertEquals(asList("1"), runs.get(2));
        assertEquals(asList(1.0), runs.get(3));
        assertEquals(asList(true), runs.get(4));
    }

    @Test
    void nanKeysAreEqualZerosOfDifferentSignDifferAndDecimalScalesDiffer() {
        BigDecimal scaleOne = new BigDecimal("1.0");
        BigDecimal scaleTwo = new BigDecimal("1.00");
        List<Object> source = asList(Double.NaN, Double.NaN, 0.0, -0.0, scaleOne, scaleTwo,
                1.0, 1.0);

        List<EnumerableList<Object>> runs = LazyEnumerable.from(source).chunkBy(SELF).toList();

        assertEquals(6, runs.size());
        assertEquals(asList(Double.NaN, Double.NaN), runs.get(0));
        assertEquals(asList(0.0), runs.get(1));
        assertEquals(asList(-0.0), runs.get(2));
        assertEquals(asList(scaleOne), runs.get(3));
        assertEquals(asList(scaleTwo), runs.get(4));
        assertEquals(asList(1.0, 1.0), runs.get(5));
    }

    @Test
    void nullElementsWithANullSafeKeyAreGroupedAndAKeyReturningNullGivesOneRun() {
        List<String> source = asList(null, null, "a");

        List<EnumerableList<String>> byNull = LazyEnumerable.from(source)
                .chunkBy(x -> x == null).toList();
        List<EnumerableList<String>> allNull = LazyEnumerable.from(source)
                .chunkBy(x -> null).toList();

        assertEquals(2, byNull.size());
        assertEquals(asList(null, null), byNull.get(0));
        assertEquals(asList("a"), byNull.get(1));
        assertEquals(1, allNull.size());
        assertEquals(asList(null, null, "a"), allNull.get(0));
    }

    @Test
    void aKeyThatThrowsOnANullElementPropagatesTheSameInstance() {
        IllegalStateException failure = new IllegalStateException("null element");
        LazyEnumerable<EnumerableList<String>> runs = LazyEnumerable.from(asList("a", null))
                .chunkBy(x -> {
                    if (x == null) {
                        throw failure;
                    }
                    return x;
                });

        IllegalStateException thrown = assertThrows(IllegalStateException.class, runs::toList);

        assertSame(failure, thrown);
    }

    @Test
    void aKeyThatIsNotTransitiveIsComparedWithTheKeyOfThePreviousElement() {
        List<EnumerableList<Integer>> runs = LazyEnumerable.from(asList(1, 2, 3, 4))
                .chunkBy(Near::new).toList();

        assertEquals(1, runs.size());
        assertEquals(asList(1, 2, 3, 4), runs.get(0));
    }

    @Test
    void chunkByGivesTheSameRunsAsTheListForm() {
        List<Object> falsy = asList(0, 0, "", "", false, false, null, null);
        List<Object> mixed = asList(1, 1L, "1", 1.0, true, 1);
        List<Object> special = asList(Double.NaN, Double.NaN, 0.0, -0.0);

        assertSameAsTheListForm(sevenNumbers(), x -> x);
        assertSameAsTheListForm(asList(new Row("a", 1), new Row("a", 2), new Row("b", 3),
                new Row("a", 5)), Row::parent);
        assertSameAsTheListForm(falsy, SELF);
        assertSameAsTheListForm(mixed, SELF);
        assertSameAsTheListForm(special, SELF);
        assertSameAsTheListForm(asList(null, null, "a"), x -> x == null);
        assertSameAsTheListForm(asList(1, 2, 3, 4), Near::new);
        assertSameAsTheListForm(asList(new Person("r1", new Address("NY")),
                new Person("r2", new Address("NY")), new Person("r3", new Address("LA"))),
                person -> person.address().city());
    }

    @Test
    void twoFullPassesGiveEqualRunsAndCallTheKeyOncePerElementEachTime() {
        List<Integer> calls = new ArrayList<>();
        LazyEnumerable<EnumerableList<Integer>> runs = LazyEnumerable.from(sevenNumbers())
                .chunkBy(x -> {
                    calls.add(x);
                    return x;
                });

        List<EnumerableList<Integer>> first = runs.toList();
        List<EnumerableList<Integer>> second = runs.toList();

        assertEquals(3, first.size());
        assertEquals(first, second);
        assertEquals(14, calls.size());
    }

    @Test
    void anEarlyStoppedPassLeavesNoStateForTheNextPass() {
        List<Integer> calls = new ArrayList<>();
        LazyEnumerable<EnumerableList<Integer>> runs = LazyEnumerable.from(sevenNumbers())
                .chunkBy(x -> {
                    calls.add(x);
                    return x;
                });

        List<EnumerableList<Integer>> early = runs.take(1).toList();
        List<EnumerableList<Integer>> full = runs.toList();

        assertEquals(1, early.size());
        assertEquals(asList(1, 1), early.get(0));
        assertEquals(3, full.size());
        assertEquals(asList(1, 1), full.get(0));
        assertEquals(asList(2, 2), full.get(1));
        assertEquals(asList(3, 3, 3), full.get(2));
        assertEquals(10, calls.size());
    }

    @Test
    void twoInterleavedIteratorsOnOneViewKeepTheirOwnState() {
        LazyEnumerable<EnumerableList<Integer>> runs =
                LazyEnumerable.from(sevenNumbers()).chunkBy(x -> x);
        Iterator<EnumerableList<Integer>> one = runs.iterator();
        Iterator<EnumerableList<Integer>> two = runs.iterator();

        assertEquals(asList(1, 1), one.next());
        assertEquals(asList(1, 1), two.next());
        assertEquals(asList(2, 2), one.next());
        assertEquals(asList(3, 3, 3), one.next());
        assertEquals(asList(2, 2), two.next());
        assertEquals(asList(3, 3, 3), two.next());
        assertPassFinished(one);
        assertPassFinished(two);
    }

    @Test
    void aOneShotSourceFailsOnTheSecondPassAndNothingIsCached() {
        List<Integer> calls = new ArrayList<>();
        OneShotSource<Integer> source = new OneShotSource<>(sevenNumbers());
        LazyEnumerable<EnumerableList<Integer>> runs = LazyEnumerable.from(source)
                .chunkBy(x -> {
                    calls.add(x);
                    return x;
                });

        List<EnumerableList<Integer>> first = runs.toList();
        IllegalStateException failure = assertThrows(IllegalStateException.class, runs::toList);

        assertEquals(3, first.size());
        assertEquals("one-shot source was already read", failure.getMessage());
        assertEquals(7, calls.size());
    }

    @Test
    void theKeyIsCalledOncePerElementInSourceOrder() {
        List<Integer> calls = new ArrayList<>();

        LazyEnumerable.from(sevenNumbers()).chunkBy(x -> {
            calls.add(x);
            return x;
        }).toList();

        assertEquals(sevenNumbers(), calls);
    }

    @Test
    void takeOnePullsThreeItemsAndCallsTheKeyThreeTimes() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(sevenNumbers());
        int[] calls = {0};

        List<EnumerableList<Integer>> runs = LazyEnumerable.from(source)
                .chunkBy(x -> {
                    calls[0]++;
                    return x;
                }).take(1).toList();

        assertEquals(1, runs.size());
        assertEquals(asList(1, 1), runs.get(0));
        assertEquals(3, source.nextCalls());
        assertEquals(3, calls[0]);
    }

    @Test
    void takeTwoPullsFiveItems() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(sevenNumbers());

        List<EnumerableList<Integer>> runs =
                LazyEnumerable.from(source).chunkBy(x -> x).take(2).toList();

        assertEquals(2, runs.size());
        assertEquals(asList(2, 2), runs.get(1));
        assertEquals(5, source.nextCalls());
    }

    @Test
    void buildingAndOpeningTheIteratorReadNothing() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(sevenNumbers());

        LazyEnumerable<EnumerableList<Integer>> runs = LazyEnumerable.from(source).chunkBy(x -> x);
        assertEquals(0, source.iteratorCalls());
        Iterator<EnumerableList<Integer>> pass = runs.iterator();

        assertFalse(pass == null);
        assertEquals(0, source.nextCalls());
    }

    @Test
    void readingToTheEndPullsSevenItemsAndCallsTheKeySevenTimes() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(sevenNumbers());
        int[] calls = {0};

        List<EnumerableList<Integer>> runs = LazyEnumerable.from(source)
                .chunkBy(x -> {
                    calls[0]++;
                    return x;
                }).toList();

        assertEquals(3, runs.size());
        assertEquals(7, source.nextCalls());
        assertEquals(asList(7), source.pullsPerPass());
        assertEquals(7, calls[0]);
    }

    @Test
    void hasNextTwiceThenNextPullsOneRun() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(sevenNumbers());
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).chunkBy(x -> x).iterator();

        assertTrue(pass.hasNext());
        assertTrue(pass.hasNext());
        EnumerableList<Integer> run = pass.next();

        assertEquals(asList(1, 1), run);
        assertEquals(3, source.nextCalls());
    }

    @Test
    void nextWithoutHasNextGivesTheRun() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(sevenNumbers());
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).chunkBy(x -> x).iterator();

        EnumerableList<Integer> run = pass.next();

        assertEquals(asList(1, 1), run);
        assertEquals(3, source.nextCalls());
    }

    @Test
    void theLastRunNeedsNoExtraKeyCall() {
        int[] calls = {0};
        Iterator<EnumerableList<Integer>> pass = LazyEnumerable.from(asList(1, 1, 2))
                .chunkBy(x -> {
                    calls[0]++;
                    return x;
                }).iterator();
        assertEquals(asList(1, 1), pass.next());
        assertEquals(3, calls[0]);

        assertEquals(asList(2), pass.next());

        assertEquals(3, calls[0]);
        assertPassFinished(pass);
    }

    @Test
    void afterTheEndNextThrowsAndTheSourceIsAskedNoMore() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(asList(1, 1, 2));
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).chunkBy(x -> x).iterator();
        assertEquals(asList(1, 1), pass.next());
        assertEquals(asList(2), pass.next());
        int hasNextBefore = source.hasNextCalls();
        int nextBefore = source.nextCalls();
        assertEquals(3, nextBefore);

        assertThrows(NoSuchElementException.class, pass::next);
        assertFalse(pass.hasNext());
        assertFalse(pass.hasNext());

        assertEquals(hasNextBefore, source.hasNextCalls());
        assertEquals(nextBefore, source.nextCalls());
    }

    @Test
    void anEmptySourceIsCheckedOnceByHasNextEvenWhenAskedTwice() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(new ArrayList<>());
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).chunkBy(x -> x).iterator();

        assertFalse(pass.hasNext());
        assertFalse(pass.hasNext());

        assertEquals(1, source.hasNextCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void aNullKeyThrowsNamingKeyAtBuildWithoutReading() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(sevenNumbers());
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> view.chunkBy(null));

        assertEquals("key", error.getMessage());
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.hasNextCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void aThrowingKeyIsRethrownAsTheSameObjectClosesOnceAndEmitsNoPartialRun() {
        IllegalStateException failure = new IllegalStateException("key failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(sevenNumbers());
        List<EnumerableList<Integer>> emitted = new ArrayList<>();
        int[] calls = {0};
        Iterator<EnumerableList<Integer>> pass = LazyEnumerable.from(source)
                .chunkBy(x -> {
                    if (++calls[0] == 3) {
                        throw failure;
                    }
                    return x;
                })
                .tapEach(emitted::add).iterator();

        IllegalStateException thrown = assertThrows(IllegalStateException.class, pass::hasNext);

        assertSame(failure, thrown);
        assertEquals(3, calls[0]);
        assertEquals(0, emitted.size());
        assertEquals(1, source.closeCount());
        assertPassFinished(pass);
    }

    @Test
    void anAssertionErrorFromTheKeyIsRethrownAsTheSameObjectAndClosesOnce() {
        AssertionError failure = new AssertionError("key failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(sevenNumbers());

        AssertionError thrown = assertThrows(AssertionError.class, () -> LazyEnumerable
                .from(source).chunkBy(x -> {
                    throw failure;
                }).toList());

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
    }

    @Test
    void takeKClosesOnceAtTheKthRun() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(sevenNumbers());
        List<Integer> closesSeen = new ArrayList<>();

        List<EnumerableList<Integer>> runs = LazyEnumerable.from(source)
                .chunkBy(x -> x).take(2)
                .tapEach(run -> closesSeen.add(source.closeCount())).toList();

        assertEquals(2, runs.size());
        assertEquals(asList(2, 2), runs.get(1));
        assertEquals(asList(0, 1), closesSeen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void findFirstClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(sevenNumbers());

        Optional<EnumerableList<Integer>> first =
                LazyEnumerable.from(source).chunkBy(x -> x).findFirst();

        assertTrue(first.isPresent());
        assertEquals(asList(1, 1), first.get());
        assertEquals(1, source.closeCount());
    }

    @Test
    void readingToTheEndClosesOncePerPass() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(sevenNumbers());
        LazyEnumerable<EnumerableList<Integer>> runs =
                LazyEnumerable.from(source).chunkBy(x -> x);

        assertEquals(3, runs.toList().size());
        assertEquals(1, source.closeCount());
        assertEquals(3, runs.count());
        assertEquals(2, source.closeCount());
    }

    @Test
    void aSingleElementSourceClosesOnceAndCallsTheKeyOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(asList(7));
        int[] calls = {0};

        List<EnumerableList<Integer>> runs = LazyEnumerable.from(source)
                .chunkBy(x -> {
                    calls[0]++;
                    return x;
                }).toList();

        assertEquals(1, runs.size());
        assertEquals(asList(7), runs.get(0));
        assertEquals(1, calls[0]);
        assertEquals(1, source.closeCount());
    }

    @Test
    void everyRunIsReadOnlyAndKeepsItsContentWhenLaterRunsAreRead() {
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(sevenNumbers()).chunkBy(x -> x).iterator();
        EnumerableList<Integer> first = pass.next();
        assertEquals(asList(1, 1), first);

        EnumerableList<Integer> second = pass.next();
        EnumerableList<Integer> third = pass.next();

        assertEquals(asList(1, 1), first);
        assertEquals(asList(2, 2), second);
        assertEquals(asList(3, 3, 3), third);
        assertNotSame(first, second);
        assertNotSame(second, third);
        assertFalse(pass.hasNext());
        LazyFixtures.assertReadOnly(first);
        LazyFixtures.assertReadOnly(second);
        LazyFixtures.assertReadOnly(third);
    }
}
