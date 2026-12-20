// --- about start ---
// desc: Tests of the chunk and sliding pipes: groups, pull counts, build errors, long counters,
//   read-only independent lists, iterator protocol and close timing.
// outline: chunk tests, sliding tests, argument error tests, protocol tests, close tests;
//   Source helper
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.aristonis.diwan.collection.LazyFixtures.assertReadOnly;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSizeTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsStepTooSmallException;
import org.aristonis.diwan.collection.internal.ListChunking;
import org.junit.jupiter.api.Test;

class LazyChunkingTest {

    /** A source that counts iterator calls, availability checks, pulled items and closes. */
    private static final class Source<T> implements Pipe<T>, AutoCloseable {

        private final List<T> items;
        int opens;
        int checks;
        int pulls;
        int closes;

        Source(List<T> items) {
            this.items = items;
        }

        @SafeVarargs
        static <T> Source<T> of(T... items) {
            List<T> copy = new ArrayList<>();
            for (T item : items) {
                copy.add(item);
            }
            return new Source<>(copy);
        }

        static Source<Integer> range(int size) {
            List<Integer> items = new ArrayList<>();
            for (int i = 1; i <= size; i++) {
                items.add(i);
            }
            return new Source<>(items);
        }

        @Override
        public void close() {
            closes++;
        }

        @Override
        public PullIterator<T> open(PassGuard guard) {
            guard.markStarted();
            opens++;
            return new PullIterator<>(guard) {
                private int index;

                @Override
                boolean advance() {
                    checks++;
                    if (index >= items.size()) {
                        return false;
                    }
                    pulls++;
                    setNext(items.get(index++));
                    return true;
                }
            };
        }
    }

    private static <T> PullIterator<EnumerableList<T>> open(Pipe<EnumerableList<T>> pipe,
            Source<T> source) {
        return pipe.open(new PassGuard(source));
    }

    private static <T> List<List<T>> drain(Pipe<EnumerableList<T>> pipe, Source<T> source) {
        PullIterator<EnumerableList<T>> it = open(pipe, source);
        List<List<T>> out = new ArrayList<>();
        while (it.hasNext()) {
            out.add(new ArrayList<>(it.next()));
        }
        return out;
    }

    private static <T> List<List<T>> take(int count, Pipe<EnumerableList<T>> pipe,
            Source<T> source) {
        PullIterator<EnumerableList<T>> it = open(pipe, source);
        List<List<T>> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(new ArrayList<>(it.next()));
        }
        return out;
    }

    private static List<Integer> ints(int... values) {
        List<Integer> out = new ArrayList<>();
        for (int value : values) {
            out.add(value);
        }
        return out;
    }

    // chunk

    @Test
    void chunkCutsIntoListsAndYieldsPartialLast() {
        Source<String> source = Source.of("a", "b", "c", "d", "e");

        List<List<String>> result = drain(LazyChunking.chunk(source, 2), source);

        assertEquals(List.of(List.of("a", "b"), List.of("c", "d"), List.of("e")), result);
        assertEquals(5, source.pulls);
    }

    @Test
    void chunkOfEmptySourceGivesNoneAndChecksOnce() {
        Source<String> source = Source.of();

        List<List<String>> result = drain(LazyChunking.chunk(source, 3), source);

        assertTrue(result.isEmpty());
        assertEquals(1, source.opens);
        assertEquals(1, source.checks);
        assertEquals(0, source.pulls);
    }

    @Test
    void chunkOfSizeOneWrapsEachItemAndKeepsNull() {
        Source<String> source = Source.of("a", null, "c");

        List<List<String>> result = drain(LazyChunking.chunk(source, 1), source);

        assertEquals(3, result.size());
        assertEquals(Arrays.asList(Arrays.asList("a"), Arrays.asList((String) null),
                Arrays.asList("c")), result);
    }

    @Test
    void chunkOfWholeSourceExactSizeGivesOneListAndNoLookAhead() {
        Source<Integer> source = Source.range(3);

        List<List<Integer>> result = take(1, LazyChunking.chunk(source, 3), source);

        assertEquals(List.of(ints(1, 2, 3)), result);
        assertEquals(3, source.pulls);
        assertEquals(3, source.checks);
    }

    @Test
    void chunkIsBuiltWithoutReadingAndReadsSizeItemsPerChunk() {
        Source<Integer> source = Source.range(100);
        Pipe<EnumerableList<Integer>> pipe = LazyChunking.chunk(source, 5);

        assertEquals(0, source.opens);
        List<List<Integer>> result = take(3, pipe, source);

        assertEquals(List.of(ints(1, 2, 3, 4, 5), ints(6, 7, 8, 9, 10),
                ints(11, 12, 13, 14, 15)), result);
        assertEquals(15, source.pulls);
        assertEquals(15, source.checks);
    }

    @Test
    void chunkOverSevenItemsPullsSevenAndAsksNothingAfterTheEnd() {
        Source<Integer> source = Source.range(7);
        PullIterator<EnumerableList<Integer>> it = open(LazyChunking.chunk(source, 3), source);

        List<List<Integer>> result = new ArrayList<>();
        while (it.hasNext()) {
            result.add(new ArrayList<>(it.next()));
        }
        int checksAtEnd = source.checks;

        assertEquals(List.of(ints(1, 2, 3), ints(4, 5, 6), ints(7)), result);
        assertEquals(7, source.pulls);
        assertFalse(it.hasNext());
        assertEquals(checksAtEnd, source.checks);
    }

    @Test
    void chunkOfMaxValueSizeHoldsOnlyTheRealItems() {
        Source<Integer> source = Source.range(3);

        List<List<Integer>> result = drain(LazyChunking.chunk(source, Integer.MAX_VALUE),
                source);

        assertEquals(List.of(ints(1, 2, 3)), result);
        assertEquals(3, source.pulls);
    }

    // sliding

    @Test
    void slidingOfTwoGivesFullWindowsOnly() {
        Source<String> source = Source.of("a", "b", "c", "d");

        List<List<String>> result = drain(LazySlidingHelper.sliding(source, 2), source);

        assertEquals(List.of(List.of("a", "b"), List.of("b", "c"), List.of("c", "d")), result);
    }

    @Test
    void slidingWithStepTwoAndThreeGiveSkippedStarts() {
        Source<Integer> twoByTwo = Source.range(5);
        Source<Integer> twoByThree = Source.range(8);

        assertEquals(List.of(ints(1, 2), ints(3, 4)),
                drain(LazyChunking.sliding(twoByTwo, 2, 2), twoByTwo));
        assertEquals(List.of(ints(1, 2), ints(4, 5), ints(7, 8)),
                drain(LazyChunking.sliding(twoByThree, 2, 3), twoByThree));
    }

    @Test
    void slidingOfThreeOverFiveGivesThreeWindows() {
        Source<Integer> source = Source.range(5);

        List<List<Integer>> result = drain(LazySlidingHelper.sliding(source, 3), source);

        assertEquals(List.of(ints(1, 2, 3), ints(2, 3, 4), ints(3, 4, 5)), result);
    }

    @Test
    void slidingOverFewerThanSizeItemsGivesNoWindow() {
        Source<Integer> shortSource = Source.range(2);
        Source<Integer> emptySource = Source.range(0);

        assertTrue(drain(LazySlidingHelper.sliding(shortSource, 3), shortSource).isEmpty());
        assertEquals(2, shortSource.pulls);
        assertTrue(drain(LazySlidingHelper.sliding(emptySource, 1), emptySource).isEmpty());
        assertEquals(1, emptySource.checks);
    }

    @Test
    void slidingKeepsNullItems() {
        Source<String> source = Source.of("a", null, "c");

        List<List<String>> result = drain(LazySlidingHelper.sliding(source, 2), source);

        assertEquals(Arrays.asList(Arrays.asList("a", null), Arrays.asList(null, "c")), result);
    }

    @Test
    void slidingPullsOnlyWhatTheWindowsNeed() {
        Source<Integer> source = Source.range(100);
        Pipe<EnumerableList<Integer>> pipe = LazySlidingHelper.sliding(source, 2);

        assertEquals(0, source.opens);
        assertEquals(List.of(ints(1, 2)), take(1, pipe, source));
        assertEquals(2, source.pulls);

        Source<Integer> second = Source.range(100);
        assertEquals(List.of(ints(1, 2), ints(2, 3)),
                take(2, LazySlidingHelper.sliding(second, 2), second));
        assertEquals(3, second.pulls);
    }

    @Test
    void slidingStepAboveSizeSkipsOnTheNextPullAndPullsThirteen() {
        Source<Integer> source = Source.range(100);

        List<List<Integer>> result = take(3, LazyChunking.sliding(source, 3, 5), source);

        assertEquals(List.of(ints(1, 2, 3), ints(6, 7, 8), ints(11, 12, 13)), result);
        assertEquals(13, source.pulls);
    }

    @Test
    void slidingStepAboveSizeDoesNotSkipBeforeTheNextPull() {
        Source<Integer> source = Source.range(100);

        List<List<Integer>> result = take(1, LazyChunking.sliding(source, 3, 5), source);

        assertEquals(List.of(ints(1, 2, 3)), result);
        assertEquals(3, source.pulls);
    }

    @Test
    void slidingWithMaxValueCountersFillsAndEndsWithoutWrap() {
        Source<Integer> source = Source.range(3);
        Source<Integer> control = Source.range(3);

        assertTrue(drain(LazyChunking.sliding(source, Integer.MAX_VALUE, Integer.MAX_VALUE),
                source).isEmpty());
        assertEquals(3, source.pulls);
        assertEquals(List.of(ints(1, 2), ints(2, 3)),
                drain(LazyChunking.sliding(control, 2, 1), control));
    }

    @Test
    void slidingWithMaxValueStepGivesOnlyTheFirstWindow() {
        Source<Integer> twoOfThree = Source.range(3);
        Source<Integer> threeOfThree = Source.range(3);
        Source<Integer> threeOfFive = Source.range(5);

        assertEquals(List.of(ints(1, 2)),
                drain(LazyChunking.sliding(twoOfThree, 2, Integer.MAX_VALUE), twoOfThree));
        assertEquals(List.of(ints(1, 2, 3)),
                drain(LazyChunking.sliding(threeOfThree, 3, Integer.MAX_VALUE), threeOfThree));
        assertEquals(List.of(ints(1, 2, 3)),
                drain(LazyChunking.sliding(threeOfFive, 3, Integer.MAX_VALUE), threeOfFive));
        assertEquals(5, threeOfFive.pulls);
    }

    // build errors

    @Test
    void chunkBelowOneThrowsAtBuildWithoutReading() {
        Source<Integer> source = Source.range(3);

        DiwanCollectionsSizeTooSmallException zero = assertThrows(
                DiwanCollectionsSizeTooSmallException.class, () -> LazyChunking.chunk(source, 0));
        DiwanCollectionsSizeTooSmallException negative = assertThrows(
                DiwanCollectionsSizeTooSmallException.class, () -> LazyChunking.chunk(source, -1));

        assertEquals("diwan.collections.SIZE_TOO_SMALL: chunk size must be at least 1: 0",
                zero.getMessage());
        assertEquals(Map.of("size", -1), negative.context());
        assertEquals(0, source.opens);
    }

    @Test
    void slidingBelowOneThrowsAtBuildAndChecksSizeBeforeStep() {
        Source<Integer> source = Source.range(3);

        DiwanCollectionsSizeTooSmallException size = assertThrows(
                DiwanCollectionsSizeTooSmallException.class,
                () -> LazyChunking.sliding(source, 0, 1));
        DiwanCollectionsStepTooSmallException step = assertThrows(
                DiwanCollectionsStepTooSmallException.class,
                () -> LazyChunking.sliding(source, 2, 0));
        DiwanCollectionsSizeTooSmallException both = assertThrows(
                DiwanCollectionsSizeTooSmallException.class,
                () -> LazyChunking.sliding(source, 0, 0));

        assertEquals(DiwanCollectionsErrorCode.SIZE_TOO_SMALL, size.errorCode());
        assertEquals(DiwanCollectionsErrorCode.STEP_TOO_SMALL, step.errorCode());
        assertEquals(DiwanCollectionsErrorCode.SIZE_TOO_SMALL, both.errorCode());
        assertEquals(0, source.opens);
    }

    @Test
    void requireSizeAndRequireStepThrowTheExactCodeAndValue() {
        DiwanCollectionsException size = assertThrows(DiwanCollectionsException.class,
                () -> ListChunking.requireSize("chunk", 0));
        DiwanCollectionsException step = assertThrows(DiwanCollectionsException.class,
                () -> ListChunking.requireStep("sliding", -1));

        assertEquals(DiwanCollectionsErrorCode.SIZE_TOO_SMALL, size.errorCode());
        assertEquals(Map.of("size", 0), size.context());
        assertEquals("diwan.collections.SIZE_TOO_SMALL: chunk size must be at least 1: 0",
                size.getMessage());
        assertEquals(DiwanCollectionsErrorCode.STEP_TOO_SMALL, step.errorCode());
        assertEquals(Map.of("step", -1), step.context());
        assertEquals("diwan.collections.STEP_TOO_SMALL: sliding step must be at least 1: -1",
                step.getMessage());
    }

    // read-only and independent lists

    @Test
    void chunkAndSlidingListsAreReadOnly() {
        Source<Integer> chunkSource = Source.range(4);
        Source<Integer> slidingSource = Source.range(4);
        PullIterator<EnumerableList<Integer>> chunks = open(LazyChunking.chunk(chunkSource, 2),
                chunkSource);
        PullIterator<EnumerableList<Integer>> windows = open(LazySlidingHelper.sliding(
                slidingSource, 2), slidingSource);

        EnumerableList<Integer> chunk = chunks.next();
        EnumerableList<Integer> window = windows.next();

        assertEquals(ints(1, 2), chunk);
        assertEquals(ints(1, 2), window);
        assertReadOnly(chunk);
        assertReadOnly(window);
    }

    @Test
    void keptWindowsAndChunksStayUnchangedAfterMorePulls() {
        Source<Integer> slidingSource = Source.range(4);
        Source<Integer> chunkSource = Source.range(4);
        PullIterator<EnumerableList<Integer>> windows = open(LazySlidingHelper.sliding(
                slidingSource, 2), slidingSource);
        PullIterator<EnumerableList<Integer>> chunks = open(LazyChunking.chunk(chunkSource, 2),
                chunkSource);

        EnumerableList<Integer> window1 = windows.next();
        EnumerableList<Integer> chunk1 = chunks.next();
        EnumerableList<Integer> window2 = windows.next();
        EnumerableList<Integer> window3 = windows.next();
        chunks.next();

        assertEquals(ints(1, 2), window1);
        assertEquals(ints(2, 3), window2);
        assertEquals(ints(3, 4), window3);
        assertEquals(ints(1, 2), chunk1);
    }

    // iterator protocol

    private static List<Function<Source<Integer>, Pipe<EnumerableList<Integer>>>> shapes() {
        return List.of(
                source -> LazyChunking.chunk(source, 2),
                source -> LazyChunking.sliding(source, 2, 1),
                source -> LazyChunking.sliding(source, 2, 2));
    }

    @Test
    void hasNextTwiceThenNextPullsOneGroupOnly() {
        for (Function<Source<Integer>, Pipe<EnumerableList<Integer>>> shape : shapes()) {
            Source<Integer> source = Source.range(10);
            PullIterator<EnumerableList<Integer>> it = open(shape.apply(source), source);

            assertTrue(it.hasNext());
            assertTrue(it.hasNext());
            EnumerableList<Integer> first = it.next();

            assertEquals(ints(1, 2), first);
            assertEquals(2, source.pulls);
            assertEquals(2, source.checks);
        }
    }

    @Test
    void nextWithoutHasNextDeliversTheGroup() {
        for (Function<Source<Integer>, Pipe<EnumerableList<Integer>>> shape : shapes()) {
            Source<Integer> source = Source.range(10);
            PullIterator<EnumerableList<Integer>> it = open(shape.apply(source), source);

            EnumerableList<Integer> first = it.next();

            assertEquals(ints(1, 2), first);
            assertEquals(2, source.pulls);
        }
    }

    @Test
    void nextPastTheEndThrowsAndAsksTheSourceNoMore() {
        for (Function<Source<Integer>, Pipe<EnumerableList<Integer>>> shape : shapes()) {
            Source<Integer> source = Source.range(3);
            PullIterator<EnumerableList<Integer>> it = open(shape.apply(source), source);
            assertTrue(it.hasNext());
            while (it.hasNext()) {
                it.next();
            }
            int checksAtEnd = source.checks;

            assertThrows(NoSuchElementException.class, it::next);
            assertEquals(checksAtEnd, source.checks);
            assertEquals(3, source.pulls);
        }
    }

    @Test
    void nextPastAPartialLastChunkThrowsWithoutAskingTheSource() {
        Source<Integer> source = Source.range(3);
        PullIterator<EnumerableList<Integer>> it = open(LazyChunking.chunk(source, 2), source);

        assertEquals(ints(1, 2), it.next());
        assertEquals(ints(3), it.next());
        int checksAtEnd = source.checks;

        assertThrows(NoSuchElementException.class, it::next);
        assertEquals(checksAtEnd, source.checks);
    }

    @Test
    void emptySourceCostsOneCheckForEveryShape() {
        for (Function<Source<Integer>, Pipe<EnumerableList<Integer>>> shape : shapes()) {
            Source<Integer> source = Source.range(0);
            PullIterator<EnumerableList<Integer>> it = open(shape.apply(source), source);

            assertFalse(it.hasNext());
            assertFalse(it.hasNext());

            assertEquals(1, source.opens);
            assertEquals(1, source.checks);
            assertEquals(0, source.pulls);
        }
    }

    // close

    @Test
    void closeRunsOnceAtTheKthGroup() {
        Source<Integer> chunkSource = Source.range(100);
        Source<Integer> slidingSource = Source.range(100);
        PullIterator<EnumerableList<Integer>> chunks = open(LazyChunking.chunk(chunkSource, 3),
                chunkSource);
        PullIterator<EnumerableList<Integer>> windows = open(LazySlidingHelper.sliding(
                slidingSource, 3), slidingSource);

        chunks.next();
        chunks.next();
        windows.next();
        windows.next();
        assertEquals(0, chunkSource.closes);
        assertEquals(0, slidingSource.closes);
        chunks.close();
        windows.close();

        assertEquals(1, chunkSource.closes);
        assertEquals(1, slidingSource.closes);
    }

    @Test
    void closeRunsOnceWhenTheEndIsReachedAndOnEmptySource() {
        Source<Integer> full = Source.range(3);
        Source<Integer> empty = Source.range(0);

        assertEquals(List.of(ints(1, 2), ints(3)), drain(LazyChunking.chunk(full, 2), full));
        assertTrue(drain(LazySlidingHelper.sliding(empty, 2), empty).isEmpty());

        assertEquals(1, full.closes);
        assertEquals(1, empty.closes);
    }

    /** The one-argument sliding, which is sliding with step 1. */
    private static final class LazySlidingHelper {

        private LazySlidingHelper() {
        }

        static <T> Pipe<EnumerableList<T>> sliding(Pipe<T> parent, int size) {
            return LazyChunking.sliding(parent, size, 1);
        }
    }
}
