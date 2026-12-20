// --- about start ---
// desc: Tests the lazy chunk(size) step: cuts, null items, size below 1, exact read counts, no buffer from the size, read-only and independent lists, re-iteration, the iterator protocol, a failing source and closing.
// outline: cuts, nullItems, sizeTooSmall, readCounts, hugeSize, readOnlyAndIndependent, reIterate, iteratorProtocol, failingSource, closing
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.FailingPassSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableChunkTest {

    private static List<Integer> upTo(int last) {
        return IntStream.rangeClosed(1, last).boxed().collect(Collectors.toList());
    }

    private static void assertSizeTooSmall(DiwanCollectionsException error, int size) {
        assertEquals(DiwanCollectionsErrorCode.SIZE_TOO_SMALL, error.errorCode());
        assertEquals(java.util.Map.of("size", size), error.context());
        assertEquals(
                "diwan.collections.SIZE_TOO_SMALL: chunk size must be at least 1: " + size,
                error.getMessage());
    }

    @Test
    void chunkCutsListsOfTheGivenSizeWithAShorterLast() {
        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(upTo(7)).chunk(3).toList();

        assertEquals(3, chunks.size());
        assertEquals(asList(1, 2, 3), chunks.get(0));
        assertEquals(asList(4, 5, 6), chunks.get(1));
        assertEquals(asList(7), chunks.get(2));
    }

    @Test
    void chunkOfExactMultipleHasNoShortLast() {
        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(upTo(6)).chunk(3).toList();

        assertEquals(2, chunks.size());
        assertEquals(asList(1, 2, 3), chunks.get(0));
        assertEquals(asList(4, 5, 6), chunks.get(1));
    }

    @Test
    void chunkOfSizeEqualToTheSourceGivesOneList() {
        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(upTo(3)).chunk(3).toList();

        assertEquals(1, chunks.size());
        assertEquals(asList(1, 2, 3), chunks.get(0));
    }

    @Test
    void chunkOfAnEmptySourceGivesNoList() {
        LazyEnumerable<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(new ArrayList<Integer>()).chunk(3);

        assertEquals(0, chunks.toList().size());
        assertTrue(chunks.isEmpty());
    }

    @Test
    void chunkKeepsNullItems() {
        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(asList(null, 1)).chunk(1).toList();

        assertEquals(2, chunks.size());
        assertEquals(asList((Integer) null), chunks.get(0));
        assertEquals(asList(1), chunks.get(1));
    }

    @Test
    void chunkEqualsTheEagerChunkOfTheSameInput() {
        EnumerableList<EnumerableList<Integer>> lazy =
                LazyEnumerable.from(upTo(7)).chunk(3).eager();
        EnumerableList<EnumerableList<Integer>> eager =
                EnumerableList.of(upTo(7)).chunk(3);

        assertEquals(3, lazy.size());
        assertEquals(eager, lazy);
    }

    @Test
    void chunkOfSizeZeroThrowsSizeTooSmallAtBuildWithoutReading() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> view.chunk(0));

        assertSizeTooSmall(error, 0);
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.hasNextCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void chunkOfNegativeSizeThrowsSizeTooSmallAtBuildWithoutReading() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> view.chunk(-1));

        assertSizeTooSmall(error, -1);
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void chunkSizeErrorEqualsTheEagerChunkError() {
        EnumerableList<Integer> eagerList = EnumerableList.of(upTo(3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(upTo(3));

        DiwanCollectionsException eager =
                assertThrows(DiwanCollectionsException.class, () -> eagerList.chunk(0));
        DiwanCollectionsException lazy =
                assertThrows(DiwanCollectionsException.class, () -> view.chunk(0));

        assertEquals(eager.errorCode(), lazy.errorCode());
        assertEquals(eager.context(), lazy.context());
    }

    @Test
    void buildingChunkReadsNothing() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(100));

        LazyEnumerable<EnumerableList<Integer>> chunks = LazyEnumerable.from(source).chunk(3);

        assertNotNull(chunks);
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void chunkFiveTakeThreePullsFifteenItems() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(100));

        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(source).chunk(5).take(3).toList();

        assertEquals(3, chunks.size());
        assertEquals(asList(1, 2, 3, 4, 5), chunks.get(0));
        assertEquals(asList(6, 7, 8, 9, 10), chunks.get(1));
        assertEquals(asList(11, 12, 13, 14, 15), chunks.get(2));
        assertEquals(15, source.nextCalls());
    }

    @Test
    void chunkThreeReadToTheEndOfSevenPullsSevenItems() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(7));

        List<EnumerableList<Integer>> chunks = LazyEnumerable.from(source).chunk(3).toList();

        assertEquals(3, chunks.size());
        assertEquals(asList(7), chunks.get(2));
        assertEquals(7, source.nextCalls());
    }

    @Test
    void chunkThreeFindFirstPullsThreeItems() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(100));

        Optional<EnumerableList<Integer>> first =
                LazyEnumerable.from(source).chunk(3).findFirst();

        assertTrue(first.isPresent());
        assertEquals(asList(1, 2, 3), first.get());
        assertEquals(3, source.nextCalls());
    }

    @Test
    void chunkOfMaxIntSizeOverThreeItemsGivesOneList() {
        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(upTo(3)).chunk(Integer.MAX_VALUE).toList();

        assertEquals(1, chunks.size());
        assertEquals(asList(1, 2, 3), chunks.get(0));
    }

    @Test
    void chunkOfAnEndlessRangeWithTakeTwoStopsAfterTheTwoChunks() {
        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.times(Integer.MAX_VALUE, i -> i).chunk(3).take(2).toList();

        assertEquals(2, chunks.size());
        assertEquals(asList(1, 2, 3), chunks.get(0));
        assertEquals(asList(4, 5, 6), chunks.get(1));
    }

    @Test
    void everyChunkIsReadOnly() {
        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(upTo(6)).chunk(2).toList();

        assertEquals(3, chunks.size());
        for (EnumerableList<Integer> chunk : chunks) {
            assertEquals(2, chunk.size());
            LazyFixtures.assertReadOnly(chunk);
        }
    }

    @Test
    void aKeptChunkStaysTheSameWhenLaterChunksAreRead() {
        Iterator<EnumerableList<Integer>> pass = LazyEnumerable.from(upTo(6)).chunk(2).iterator();
        assertTrue(pass.hasNext());
        EnumerableList<Integer> first = pass.next();
        List<Integer> firstBefore = new ArrayList<>(first);
        assertEquals(asList(1, 2), firstBefore);

        EnumerableList<Integer> second = pass.next();
        EnumerableList<Integer> third = pass.next();

        assertEquals(asList(1, 2), first);
        assertEquals(firstBefore, first);
        assertEquals(asList(3, 4), second);
        assertEquals(asList(5, 6), third);
        assertFalse(pass.hasNext());
    }

    @Test
    void chunksAreDistinctObjects() {
        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(upTo(4)).chunk(2).toList();

        assertEquals(2, chunks.size());
        assertFalse(chunks.get(0) == chunks.get(1));
    }

    @Test
    void readingTwiceCallsIteratorTwiceAndGivesTheSameChunks() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(5));
        LazyEnumerable<EnumerableList<Integer>> chunks = LazyEnumerable.from(source).chunk(2);

        List<EnumerableList<Integer>> first = chunks.toList();
        List<EnumerableList<Integer>> second = chunks.toList();

        assertEquals(3, first.size());
        assertEquals(asList(5), first.get(2));
        assertEquals(first, second);
        assertEquals(2, source.iteratorCalls());
    }

    @Test
    void hasNextTwiceThenNextPullsOneChunk() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(5));
        Iterator<EnumerableList<Integer>> pass = LazyEnumerable.from(source).chunk(2).iterator();

        assertTrue(pass.hasNext());
        assertTrue(pass.hasNext());
        EnumerableList<Integer> chunk = pass.next();

        assertEquals(asList(1, 2), chunk);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void nextWithoutHasNextGivesTheChunk() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(5));
        Iterator<EnumerableList<Integer>> pass = LazyEnumerable.from(source).chunk(2).iterator();

        EnumerableList<Integer> chunk = pass.next();

        assertEquals(asList(1, 2), chunk);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void nextPastTheEndAfterAPartialLastChunkThrowsAndAsksTheSourceNoMore() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(3));
        Iterator<EnumerableList<Integer>> pass = LazyEnumerable.from(source).chunk(2).iterator();
        assertEquals(asList(1, 2), pass.next());
        assertEquals(asList(3), pass.next());
        int hasNextBefore = source.hasNextCalls();
        int nextBefore = source.nextCalls();
        assertEquals(3, nextBefore);

        assertThrows(NoSuchElementException.class, pass::next);

        assertEquals(hasNextBefore, source.hasNextCalls());
        assertEquals(nextBefore, source.nextCalls());
    }

    @Test
    void anEmptySourceIsCheckedOnceByHasNext() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(new ArrayList<>());
        Iterator<EnumerableList<Integer>> pass = LazyEnumerable.from(source).chunk(2).iterator();

        assertFalse(pass.hasNext());

        assertEquals(1, source.explicitHasNextCalls());
        assertEquals(0, source.explicitNextCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void anAssertionErrorFromTheSourceMidChunkIsRethrownAsTheSameObject() {
        AssertionError failure = new AssertionError("source failed");
        FailingPassSource<Integer> source =
                FailingPassSource.failingInNext(upTo(6), 4, failure);
        List<EnumerableList<Integer>> emitted = new ArrayList<>();
        LazyEnumerable<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(source).chunk(3).tapEach(emitted::add);

        AssertionError thrown = assertThrows(AssertionError.class, chunks::toList);

        assertSame(failure, thrown);
        assertEquals(1, emitted.size());
        assertEquals(asList(1, 2, 3), emitted.get(0));
    }

    @Test
    void anAssertionErrorFromHasNextMidChunkIsRethrownAsTheSameObject() {
        AssertionError failure = new AssertionError("source failed");
        FailingPassSource<Integer> source =
                FailingPassSource.failingInHasNext(upTo(6), 4, failure);
        List<EnumerableList<Integer>> emitted = new ArrayList<>();
        LazyEnumerable<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(source).chunk(3).tapEach(emitted::add);

        AssertionError thrown = assertThrows(AssertionError.class, chunks::toList);

        assertSame(failure, thrown);
        assertEquals(1, emitted.size());
        assertEquals(asList(1, 2, 3), emitted.get(0));
    }

    @Test
    void anAssertionErrorMidChunkClosesTheSourceOnceAndEmitsNoPartialChunk() {
        AssertionError failure = new AssertionError("callback failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(6));
        List<EnumerableList<Integer>> emitted = new ArrayList<>();
        LazyEnumerable<EnumerableList<Integer>> chunks = LazyEnumerable.from(source)
                .tapEach(x -> {
                    if (x == 2) {
                        throw failure;
                    }
                })
                .chunk(3)
                .tapEach(emitted::add);

        AssertionError thrown = assertThrows(AssertionError.class, chunks::toList);

        assertSame(failure, thrown);
        assertEquals(0, emitted.size());
        assertEquals(1, source.closeCount());
    }

    @Test
    void takeKClosesOnceAtTheKthChunk() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));
        List<Integer> closesSeen = new ArrayList<>();

        List<EnumerableList<Integer>> chunks = LazyEnumerable.from(source).chunk(2).take(3)
                .tapEach(chunk -> closesSeen.add(source.closeCount())).toList();

        assertEquals(3, chunks.size());
        assertEquals(asList(5, 6), chunks.get(2));
        assertEquals(asList(0, 0, 1), closesSeen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void findFirstClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));

        Optional<EnumerableList<Integer>> first = LazyEnumerable.from(source).chunk(3).findFirst();

        assertTrue(first.isPresent());
        assertEquals(asList(1, 2, 3), first.get());
        assertEquals(1, source.closeCount());
    }

    @Test
    void anEmptySourceClosesOnceAtTheEnd() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(new ArrayList<>());

        List<EnumerableList<Integer>> chunks = LazyEnumerable.from(source).chunk(3).toList();

        assertEquals(0, chunks.size());
        assertEquals(1, source.closeCount());
    }

    @Test
    void readingToTheEndClosesOncePerPass() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(5));
        LazyEnumerable<EnumerableList<Integer>> chunks = LazyEnumerable.from(source).chunk(2);

        assertEquals(3, chunks.toList().size());
        assertEquals(1, source.closeCount());
        assertEquals(3, chunks.count());
        assertEquals(2, source.closeCount());
    }
}
