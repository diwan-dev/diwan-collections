// --- about start ---
// desc: Tests of the lazy finders: the item found, null and falsy items, the coded errors,
//   exact pull counts, the position as a long, and the close rules when a close fails.
// outline: LazyFindersTest (firstOrFail, sole, search, close failure tests)
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalLong;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.LazyEnumerable;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.junit.jupiter.api.Test;

/** Tests {@link LazyFinders}. */
class LazyFindersTest {

    private static final List<Integer> FOUR = List.of(4, 5, 6, 7);

    // ---- firstOrFail ----

    @Test
    void firstOrFailReturnsTheFirstItemAfterOnePull() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(5, 6));

        Integer first = LazyFinders.firstOrFail(LazyEnumerable.from(source));

        assertEquals(5, first);
        assertEquals(1, source.nextCalls());
    }

    @Test
    void firstOrFailFindsAStoredNull() {
        assertNull(LazyFinders.firstOrFail(LazyEnumerable.from(Arrays.asList((Integer) null))));
    }

    @Test
    void firstOrFailReturnsFalsyItems() {
        assertEquals(0, LazyFinders.firstOrFail(LazyEnumerable.from(List.of(0, 1))));
        assertEquals("", LazyFinders.firstOrFail(LazyEnumerable.from(List.of("", "a"))));
        assertEquals(false, LazyFinders.firstOrFail(LazyEnumerable.from(List.of(false, true))));
    }

    @Test
    void firstOrFailOnAnEmptyViewThrowsItemNotFoundAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of());

        DiwanCollectionsItemNotFoundException error = assertThrows(
                DiwanCollectionsItemNotFoundException.class,
                () -> LazyFinders.firstOrFail(LazyEnumerable.from(source)));

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, error.errorCode());
        assertEquals(1, source.closeCount());
    }

    @Test
    void firstOrFailStopsAtTheMatchAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR);

        Integer first = LazyFinders.firstOrFail(
                LazyEnumerable.from(source).filter(x -> x == 5));

        assertEquals(5, first);
        assertEquals(1, source.iteratorCalls());
        assertEquals(1, source.closeCount());
    }

    @Test
    void firstOrFailOnNoMatchThrowsItemNotFoundAfterAFullRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(FOUR);

        assertThrows(DiwanCollectionsItemNotFoundException.class,
                () -> LazyFinders.firstOrFail(LazyEnumerable.from(source).filter(x -> x > 100)));

        assertEquals(4, source.nextCalls());
    }

    @Test
    void firstOrFailMakesNoCallAfterTheMatch() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(FOUR);

        LazyFinders.firstOrFail(LazyEnumerable.from(source));

        assertEquals(List.of("hasNext:true", "next"), source.callLog());
    }

    // ---- sole ----

    @Test
    void soleReturnsTheOnlyItemAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(7));

        Integer only = LazyFinders.sole(LazyEnumerable.from(source));

        assertEquals(7, only);
        assertEquals(1, source.closeCount());
    }

    @Test
    void soleReturnsAStoredNullAndFalsyItems() {
        assertNull(LazyFinders.sole(LazyEnumerable.from(Arrays.asList((Integer) null))));
        assertEquals(0, LazyFinders.sole(LazyEnumerable.from(List.of(0))));
        assertEquals("", LazyFinders.sole(LazyEnumerable.from(List.of(""))));
    }

    @Test
    void soleOnAnEmptyViewThrowsItemNotFound() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of());

        DiwanCollectionsItemNotFoundException error = assertThrows(
                DiwanCollectionsItemNotFoundException.class,
                () -> LazyFinders.sole(LazyEnumerable.from(source)));

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, error.errorCode());
        assertEquals(1, source.closeCount());
    }

    @Test
    void soleOnASecondItemReportsCountTwoAfterTwoPullsAndClosesOnce() {
        PullCountingIterable<Integer> pulls = new PullCountingIterable<>(List.of(1, 2, 3));
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));

        DiwanCollectionsMultipleItemsFoundException error = assertThrows(
                DiwanCollectionsMultipleItemsFoundException.class,
                () -> LazyFinders.sole(LazyEnumerable.from(source)));
        assertThrows(DiwanCollectionsMultipleItemsFoundException.class,
                () -> LazyFinders.sole(LazyEnumerable.from(pulls)));

        assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, error.errorCode());
        assertEquals(2, error.getCount());
        assertEquals(1, source.closeCount());
        assertEquals(2, pulls.explicitNextCalls());
        assertEquals(List.of("hasNext:true", "next", "hasNext:true", "next"), pulls.callLog());
    }

    @Test
    void soleOnTwoNullsReportsCountTwo() {
        DiwanCollectionsMultipleItemsFoundException error = assertThrows(
                DiwanCollectionsMultipleItemsFoundException.class,
                () -> LazyFinders.sole(LazyEnumerable.from(Arrays.asList(null, null))));

        assertEquals(2, error.getCount());
    }

    // ---- search ----

    @Test
    void searchGivesThePositionAsALongAfterPositionPlusOnePulls() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(FOUR);

        OptionalLong found = LazyFinders.search(LazyEnumerable.from(source), x -> x == 7);
        OptionalLong third = LazyFinders.search(LazyEnumerable.from(source), x -> x == 6);

        assertEquals(3L, found.getAsLong());
        assertEquals(2L, third.getAsLong());
        assertEquals(List.of(4, 3), source.pullsPerPass());
    }

    @Test
    void searchAtPositionZeroIsPresent() {
        OptionalLong found = LazyFinders.search(LazyEnumerable.from(FOUR), x -> x == 4);

        assertTrue(found.isPresent());
        assertEquals(0L, found.getAsLong());
    }

    @Test
    void searchWithNoMatchIsEmptyAfterAFullRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(FOUR);

        OptionalLong found = LazyFinders.search(LazyEnumerable.from(source), x -> x > 100);

        assertFalse(found.isPresent());
        assertEquals(4, source.nextCalls());
    }

    @Test
    void searchCountsANullElementBeforeTheMatch() {
        List<Integer> items = Arrays.asList(null, 9, 8);

        OptionalLong found = LazyFinders.search(LazyEnumerable.from(items),
                x -> x != null && x == 8);

        assertEquals(2L, found.getAsLong());
    }

    @Test
    void searchCountsPositionInTheViewNotInTheSource() {
        OptionalLong found = LazyFinders.search(
                LazyEnumerable.from(List.of(1, 2, 3, 4)).filter(x -> x % 2 == 0), x -> x == 4);

        assertEquals(1L, found.getAsLong());
    }

    @Test
    void searchWithANullTestThrowsBeforeTheSourceIsOpened() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(FOUR);

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyFinders.search(LazyEnumerable.from(source), null));

        assertEquals("test", error.getMessage());
        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void searchClosesOnceAtTheMatch() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR);

        LazyFinders.search(LazyEnumerable.from(source), x -> x == 5);

        assertEquals(1, source.closeCount());
    }

    // ---- close failures ----

    @Test
    void firstOrFailKeepsTheRawCloseFailureSuppressedUnderItemNotFound() {
        Throwable[] closeFailures = {new IOException("io"), new AssertionError("assert")};
        for (Throwable closeFailure : closeFailures) {
            CloseCountingSource<Integer> source =
                    new CloseCountingSource<>(List.of(), closeFailure);

            Throwable thrown = assertThrows(DiwanCollectionsItemNotFoundException.class,
                    () -> LazyFinders.firstOrFail(LazyEnumerable.from(source)));

            assertEquals(1, source.closeCount());
            assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
        }
    }

    @Test
    void soleKeepsTheRawCloseFailureSuppressedUnderMultipleItemsFound() {
        Throwable[] closeFailures = {new IOException("io"), new AssertionError("assert")};
        for (Throwable closeFailure : closeFailures) {
            CloseCountingSource<Integer> source =
                    new CloseCountingSource<>(List.of(1, 2), closeFailure);

            Throwable thrown = assertThrows(DiwanCollectionsMultipleItemsFoundException.class,
                    () -> LazyFinders.sole(LazyEnumerable.from(source)));

            assertEquals(1, source.closeCount());
            assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
        }
    }

    @Test
    void firstOrFailOnNoMatchKeepsTheCloseFailureSuppressed() {
        IOException closeFailure = new IOException("io");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, closeFailure);

        Throwable thrown = assertThrows(DiwanCollectionsItemNotFoundException.class,
                () -> LazyFinders.firstOrFail(LazyEnumerable.from(source).filter(x -> x > 100)));

        assertEquals(1, source.closeCount());
        assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
    }

    @Test
    void aFoundItemWithACheckedCloseFailureGivesSourceCloseFailedWithTheCause() {
        IOException closeFailure = new IOException("io");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, closeFailure);

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyFinders.firstOrFail(LazyEnumerable.from(source)));

        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
        assertSame(closeFailure, error.getCause());
        assertEquals(1, source.closeCount());
    }

    @Test
    void aFoundPositionWithACheckedCloseFailureGivesSourceCloseFailed() {
        IOException closeFailure = new IOException("io");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, closeFailure);

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyFinders.search(LazyEnumerable.from(source), x -> x == 5));

        assertSame(closeFailure,
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown)
                        .getCause());
    }

    @Test
    void aHasNextFailureInsideAFinderClosesOnceAndKeepsTheCloseFailureSuppressed() {
        IllegalStateException failure = new IllegalStateException("hasNext failed");
        IOException closeFailure = new IOException("io");
        HasNextFailingSource source = new HasNextFailingSource(failure, closeFailure);

        Throwable thrown = assertThrows(IllegalStateException.class,
                () -> LazyFinders.sole(LazyEnumerable.from(source)));

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount);
        assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
    }

    /** A source whose iterator returns one item, then throws from hasNext; close fails. */
    private static final class HasNextFailingSource
            implements Iterable<Integer>, AutoCloseable {

        private final RuntimeException hasNextFailure;
        private final IOException closeFailure;
        private int closeCount;

        HasNextFailingSource(RuntimeException hasNextFailure, IOException closeFailure) {
            this.hasNextFailure = hasNextFailure;
            this.closeFailure = closeFailure;
        }

        @Override
        public java.util.Iterator<Integer> iterator() {
            return new java.util.Iterator<>() {
                private boolean given;

                @Override
                public boolean hasNext() {
                    if (given) {
                        throw hasNextFailure;
                    }
                    return true;
                }

                @Override
                public Integer next() {
                    given = true;
                    return 1;
                }
            };
        }

        @Override
        public void close() throws IOException {
            closeCount++;
            throw closeFailure;
        }
    }

    @Test
    void aKeepOpenViewIsNeverClosed() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR);
        LazyEnumerable<Integer> view = LazyEnumerable.from(source).keepOpen();

        LazyFinders.firstOrFail(view);
        LazyFinders.search(view, x -> x == 6);
        assertThrows(DiwanCollectionsMultipleItemsFoundException.class,
                () -> LazyFinders.sole(view));

        assertEquals(0, source.closeCount());
    }
}
