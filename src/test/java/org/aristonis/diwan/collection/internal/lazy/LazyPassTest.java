// --- about start ---
// desc: Tests the terminal pass handle: result and one close, a body failure that keeps the
//   close failure suppressed, terminal mode against plain mode, one iterator only, and no pass
//   opened when the body never reads.
// outline: LazyPassTest, HasNextFailingSource
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.LazyEnumerable;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.junit.jupiter.api.Test;

/** Tests {@link LazyPass}. */
class LazyPassTest {

    private static final List<Integer> THREE = List.of(1, 2, 3);

    /** Reads every element and returns their sum. */
    private static int sumAll(Iterable<Integer> pass) {
        int sum = 0;
        for (Integer value : pass) {
            sum += value;
        }
        return sum;
    }

    /** Reads one element, then throws the given failure. */
    private static Function<Iterable<Integer>, Integer> readOneThenThrow(RuntimeException fail) {
        return pass -> {
            for (Integer ignored : pass) {
                throw fail;
            }
            return 0;
        };
    }

    @Test
    void returnsTheBodyResultAndClosesTheSourceOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE);

        int sum = LazyPass.run(LazyEnumerable.from(source), true, LazyPassTest::sumAll);

        assertEquals(6, sum);
        assertEquals(1, source.iteratorCalls());
        assertEquals(1, source.closeCount());
    }

    @Test
    void throwsTheBodyExceptionAndKeepsEachRawCloseFailureSuppressed() {
        Throwable[] closeFailures = {
            new IOException("io"), new AssertionError("assert"), new IllegalStateException("rt")};
        for (Throwable closeFailure : closeFailures) {
            CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE, closeFailure);
            DiwanCollectionsItemNotFoundException coded =
                    new DiwanCollectionsItemNotFoundException();

            Throwable thrown = assertThrows(Throwable.class, () -> LazyPass.run(
                    LazyEnumerable.from(source), true, readOneThenThrow(coded)));

            assertSame(coded, thrown);
            assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, coded.errorCode());
            assertEquals(1, source.closeCount());
            assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
        }
    }

    @Test
    void keepsTheCloseFailureSuppressedWhenTheBodyThrowsAfterReadingToTheEnd() {
        IOException closeFailure = new IOException("io");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE, closeFailure);
        DiwanCollectionsItemNotFoundException coded = new DiwanCollectionsItemNotFoundException();

        Throwable thrown = assertThrows(Throwable.class, () -> LazyPass.run(
                LazyEnumerable.from(source), true, pass -> {
                    sumAll(pass);
                    throw coded;
                }));

        assertSame(coded, thrown);
        assertEquals(1, source.closeCount());
        assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
    }

    @Test
    void wrapsACheckedCloseFailureInTerminalModeWhenTheBodyFindsItsItem() {
        IOException closeFailure = new IOException("io");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE, closeFailure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyPass.run(
                LazyEnumerable.from(source), true, pass -> {
                    for (Integer value : pass) {
                        return value;
                    }
                    return -1;
                }));

        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
        assertSame(closeFailure, error.getCause());
        assertEquals(1, source.closeCount());
    }

    @Test
    void throwsAnUncheckedCloseFailureRawInTerminalMode() {
        IllegalStateException closeFailure = new IllegalStateException("rt");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE, closeFailure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyPass.run(
                LazyEnumerable.from(source), true, LazyPassTest::sumAll));

        assertSame(closeFailure, thrown);
        assertEquals(1, source.closeCount());
    }

    @Test
    void letsTheLastHasNextThrowTheCloseFailureWhenTerminalModeIsOff() {
        IOException closeFailure = new IOException("io");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE, closeFailure);
        int[] read = {0};

        Throwable thrown = assertThrows(Throwable.class, () -> LazyPass.run(
                LazyEnumerable.from(source), false, pass -> {
                    for (Integer value : pass) {
                        read[0] += value;
                    }
                    return read[0];
                }));

        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertSame(closeFailure, error.getCause());
        assertEquals(6, read[0]);
        assertEquals(1, source.closeCount());
    }

    @Test
    void rethrowsAnErrorFromTheBodyAsTheSameObject() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE);
        AssertionError error = new AssertionError("boom");

        Throwable thrown = assertThrows(Throwable.class, () -> LazyPass.run(
                LazyEnumerable.from(source), true, pass -> {
                    for (Integer ignored : pass) {
                        throw error;
                    }
                    return 0;
                }));

        assertSame(error, thrown);
        assertEquals(1, source.closeCount());
    }

    @Test
    void refusesASecondIteratorCall() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE);

        assertThrows(IllegalStateException.class, () -> LazyPass.run(
                LazyEnumerable.from(source), true, pass -> {
                    pass.iterator();
                    return pass.iterator();
                }));

        assertEquals(1, source.iteratorCalls());
        assertEquals(1, source.closeCount());
    }

    @Test
    void opensAndClosesNothingWhenTheBodyNeverAsksForTheIterator() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE);
        IllegalArgumentException failure = new IllegalArgumentException("null callback");

        Throwable thrown = assertThrows(Throwable.class, () -> LazyPass.run(
                LazyEnumerable.from(source), true, pass -> {
                    throw failure;
                }));

        assertSame(failure, thrown);
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.closeCount());
    }

    @Test
    void neverClosesAKeepOpenView() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE);

        int sum = LazyPass.run(LazyEnumerable.from(source).keepOpen(), true,
                LazyPassTest::sumAll);

        assertEquals(6, sum);
        assertEquals(0, source.closeCount());
    }

    @Test
    void suppressesTheCloseFailureOnceWhenTheSourceHasNextThrows() {
        IOException closeFailure = new IOException("io");
        AssertionError hasNextFailure = new AssertionError("hasNext");
        HasNextFailingSource source = new HasNextFailingSource(hasNextFailure, closeFailure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyPass.run(
                LazyEnumerable.from(source), true, pass -> {
                    for (Integer ignored : pass) {
                        continue;
                    }
                    return 0;
                }));

        assertSame(hasNextFailure, thrown);
        assertEquals(1, source.closeCount);
        assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
    }

    /** A closeable source whose iterator fails in {@code hasNext()} at once. */
    private static final class HasNextFailingSource
            implements Iterable<Integer>, AutoCloseable {

        private final AssertionError hasNextFailure;
        private final IOException closeFailure;
        private int closeCount;

        HasNextFailingSource(AssertionError hasNextFailure, IOException closeFailure) {
            this.hasNextFailure = hasNextFailure;
            this.closeFailure = closeFailure;
        }

        @Override
        public Iterator<Integer> iterator() {
            return new Iterator<>() {
                @Override
                public boolean hasNext() {
                    throw hasNextFailure;
                }

                @Override
                public Integer next() {
                    throw new IllegalStateException("not reached");
                }
            };
        }

        @Override
        public void close() throws IOException {
            closeCount++;
            throw closeFailure;
        }
    }
}
