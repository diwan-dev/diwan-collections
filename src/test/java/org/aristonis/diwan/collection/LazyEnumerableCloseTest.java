// --- about start ---
// desc: Tests when a lazy chain closes its AutoCloseable source: stops, source end, once per pass, never on build or pause, keepOpen, findFirst, isEmpty, take(0) and a failing iterator().
// outline: takeNStop, whileUntilStops, sourceEnd, perPass, buildAndPause, keepOpen, nonCloseable, findFirstIsEmpty, takeZero, failingIterator
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableCloseTest {

    private static final List<Integer> TWENTY =
            IntStream.rangeClosed(1, 20).boxed().collect(Collectors.toList());
    private static final List<String> THREE = List.of("a", "b", "c");

    @Test
    void takeFiveOfTwentyClosesOnceAtTheFifthItemBeforeItIsUsed() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(TWENTY);
        List<Integer> closesSeen = new ArrayList<>();

        List<Integer> read = LazyEnumerable.from(source).take(5)
                .tapEach(x -> closesSeen.add(source.closeCount())).toList();

        assertEquals(5, read.size());
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), read);
        assertEquals(Arrays.asList(0, 0, 0, 0, 1), closesSeen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void takeWhileStopClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(TWENTY);

        List<Integer> read = LazyEnumerable.from(source).takeWhile(x -> x < 4).toList();

        assertEquals(3, read.size());
        assertEquals(Arrays.asList(1, 2, 3), read);
        assertEquals(1, source.closeCount());
    }

    @Test
    void takeUntilStopClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(TWENTY);

        List<Integer> read = LazyEnumerable.from(source).takeUntil(x -> x == 4).toList();

        assertEquals(3, read.size());
        assertEquals(Arrays.asList(1, 2, 3), read);
        assertEquals(1, source.closeCount());
    }

    @Test
    void readingToTheSourceEndClosesOnce() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);

        List<String> read = LazyEnumerable.from(source).map(x -> x + "!").toList();

        assertEquals(3, read.size());
        assertEquals(Arrays.asList("a!", "b!", "c!"), read);
        assertEquals(1, source.closeCount());
    }

    @Test
    void twoPassesOverAReIterableSourceCloseOncePerPass() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);
        LazyEnumerable<String> chain = LazyEnumerable.from(source).filter(x -> !x.equals("b"));

        List<String> first = chain.toList();
        assertEquals(2, first.size());
        assertEquals(Arrays.asList("a", "c"), first);
        assertEquals(1, source.closeCount());

        List<String> second = chain.toList();
        assertEquals(2, second.size());
        assertEquals(Arrays.asList("a", "c"), second);
        assertEquals(2, source.closeCount());
    }

    @Test
    void aSourceWhoseSecondCloseThrowsStillGetsExactlyOneCloseCallPerPass() {
        CloseCountingSource<String> source = CloseCountingSource.failingCloseFrom(THREE, 2,
                new IllegalStateException("close again"));
        LazyEnumerable<String> chain = LazyEnumerable.from(source).map(x -> x + "?");

        List<String> first = chain.toList();
        assertEquals(3, first.size());
        assertEquals(Arrays.asList("a?", "b?", "c?"), first);
        assertEquals(1, source.closeCount());

        IllegalStateException failure = assertThrows(IllegalStateException.class, chain::toList);
        assertEquals("close again", failure.getMessage());
        assertEquals(2, source.closeCount());
    }

    @Test
    void buildingAChainClosesNothingAndTheSourceStaysReadable() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);

        LazyEnumerable<String> chain = LazyEnumerable.from(source).filter(x -> true)
                .map(x -> x + "1").take(2).takeWhile(x -> true);

        assertNotNull(chain);
        assertEquals(0, source.closeCount());
        List<String> read = new ArrayList<>();
        source.iterator().forEachRemaining(read::add);
        assertEquals(3, read.size());
        assertEquals(THREE, read);
    }

    @Test
    void aHalfReadPassLeftAloneClosesNothingAndTheSourceStaysReadable() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);
        Iterator<String> pass = LazyEnumerable.from(source).map(x -> x + "1").iterator();

        List<String> read = new ArrayList<>();
        read.add(pass.next());

        assertEquals(1, read.size());
        assertEquals(Arrays.asList("a1"), read);
        assertEquals(0, source.closeCount());
        List<String> again = new ArrayList<>();
        source.iterator().forEachRemaining(again::add);
        assertEquals(THREE, again);
    }

    @Test
    void keepOpenClosesNothingAtTheSourceEnd() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);

        List<String> read = LazyEnumerable.from(source).keepOpen().toList();

        assertEquals(3, read.size());
        assertEquals(THREE, read);
        assertEquals(0, source.closeCount());
    }

    @Test
    void keepOpenClosesNothingAtAnEarlyStop() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(TWENTY);

        List<Integer> read = LazyEnumerable.from(source).keepOpen().take(2).toList();

        assertEquals(2, read.size());
        assertEquals(Arrays.asList(1, 2), read);
        assertEquals(0, source.closeCount());
    }

    @Test
    void keepOpenClosesNothingWhenACallbackThrows() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);
        List<String> seen = new ArrayList<>();
        LazyEnumerable<String> chain = LazyEnumerable.from(source).keepOpen().tapEach(x -> {
            seen.add(x);
            if (x.equals("b")) {
                throw new IllegalStateException("boom");
            }
        });

        assertThrows(IllegalStateException.class, chain::toList);

        assertEquals(2, seen.size());
        assertEquals(Arrays.asList("a", "b"), seen);
        assertEquals(0, source.closeCount());
    }

    @Test
    void aSourceThatIsNotCloseableIsReadWithoutErrorAndNeverClosed() {
        PullCountingIterable<String> source = new PullCountingIterable<>(THREE);

        List<String> read = LazyEnumerable.from(source).take(2).toList();

        assertEquals(2, read.size());
        assertEquals(Arrays.asList("a", "b"), read);
        assertEquals(1, source.iteratorCalls());
    }

    @Test
    void aCloseableTypedAsIterableIsStillClosed() {
        CloseCountingSource<String> closeable = new CloseCountingSource<>(THREE);
        Iterable<String> source = closeable;

        List<String> read = LazyEnumerable.from(source).toList();

        assertEquals(3, read.size());
        assertEquals(THREE, read);
        assertEquals(1, closeable.closeCount());
    }

    @Test
    void findFirstClosesOnceAfterOneItem() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);

        Optional<String> first = LazyEnumerable.from(source).findFirst();

        assertTrue(first.isPresent());
        assertEquals("a", first.get());
        assertEquals(1, source.closeCount());
    }

    @Test
    void findFirstWithKeepOpenClosesNothing() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);

        Optional<String> first = LazyEnumerable.from(source).keepOpen().findFirst();

        assertTrue(first.isPresent());
        assertEquals("a", first.get());
        assertEquals(0, source.closeCount());
    }

    @Test
    void isEmptyOnANonEmptySourceIsFalseAndClosesOnce() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);

        boolean empty = LazyEnumerable.from(source).isEmpty();

        assertFalse(empty);
        assertEquals(1, source.closeCount());
    }

    @Test
    void isEmptyWithKeepOpenClosesNothing() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);

        boolean empty = LazyEnumerable.from(source).keepOpen().isEmpty();

        assertFalse(empty);
        assertEquals(0, source.closeCount());
    }

    @Test
    void isEmptyWhenTheFirstElementIsNullIsFalseAndClosesOnce() {
        CloseCountingSource<String> source = new CloseCountingSource<>(Arrays.asList(null, "x"));

        boolean empty = LazyEnumerable.from(source).isEmpty();

        assertFalse(empty);
        assertEquals(1, source.closeCount());
    }

    @Test
    void findFirstOnNullThenOneReturnsEmptyOptionalLikeEnumerableFindFirstAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(Arrays.asList(null, 1));

        Optional<Integer> first = LazyEnumerable.from(source).findFirst();

        assertFalse(first.isPresent());
        assertEquals(1, source.closeCount());
        assertEquals(1, source.iteratorCalls());
    }

    @Test
    void toListClosesOnceAtTheEnd() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);

        List<String> read = LazyEnumerable.from(source).toList();

        assertEquals(3, read.size());
        assertEquals(THREE, read);
        assertEquals(1, source.closeCount());
    }

    @Test
    void takeZeroNeverCallsIteratorAndClosesNothingForZero() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(TWENTY);
        LazyEnumerable<Integer> chain = LazyEnumerable.from(source).take(0);

        Iterator<Integer> pass = chain.iterator();
        List<Integer> read = chain.toList();

        assertNotNull(pass);
        assertTrue(read.isEmpty());
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.closeCount());
    }

    @Test
    void aSourceWhoseIteratorThrowsFailsUnwrappedAndClosesNothingForTheChain() {
        IllegalStateException failure = new IllegalStateException("no iterator");
        CloseCountingSource<String> source =
                CloseCountingSource.failingIterator(THREE, failure);
        LazyEnumerable<String> chain = LazyEnumerable.from(source).map(x -> x + "1").take(2);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> chain.iterator().hasNext());

        assertSame(failure, thrown);
        assertEquals(1, source.iteratorCalls());
        assertEquals(0, source.closeCount());
    }

    @Test
    void aSourceWhoseIteratorThrowsFailsUnwrappedInFindFirstAndClosesNothing() {
        IllegalStateException failure = new IllegalStateException("no iterator");
        CloseCountingSource<String> source =
                CloseCountingSource.failingIterator(THREE, failure);
        LazyEnumerable<String> chain = LazyEnumerable.from(source);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                chain::findFirst);

        assertSame(failure, thrown);
        assertEquals(1, source.iteratorCalls());
        assertEquals(0, source.closeCount());
    }

    @Test
    void aSourceWhoseIteratorThrowsFailsUnwrappedInToListAndClosesNothing() {
        IllegalStateException failure = new IllegalStateException("no iterator");
        CloseCountingSource<String> source =
                CloseCountingSource.failingIterator(THREE, failure);
        LazyEnumerable<String> chain = LazyEnumerable.from(source);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                chain::toList);

        assertSame(failure, thrown);
        assertEquals(1, source.iteratorCalls());
        assertEquals(0, source.closeCount());
    }
}
