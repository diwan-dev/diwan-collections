// --- about start ---
// desc: Tests that a coded terminal error stays primary when the close failure comes from an inner Diwan view (zip split, concat, flatMap, a view as chain source, nested zip), that two failing closes keep both failures, and that every source closes exactly once.
// outline: zip*, concat*, flatMap*, viewAsChainSource*, bothZipSides*, nestedZip*
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.junit.jupiter.api.Test;

class LazyEnumerableCodedErrorInnerTest {

    private static final List<Integer> TWO = List.of(1, 2);
    private static final List<Integer> THREE = List.of(1, 2, 3);

    private static CloseCountingSource<Integer> failing(List<Integer> items, String message) {
        return new CloseCountingSource<>(items, new IllegalStateException(message));
    }

    private static boolean reachable(Throwable from, Throwable target) {
        if (from == null) {
            return false;
        }
        if (from == target) {
            return true;
        }
        for (Throwable suppressed : from.getSuppressed()) {
            if (reachable(suppressed, target)) {
                return true;
            }
        }
        return reachable(from.getCause(), target);
    }

    private static void assertCodedWithBothKept(DiwanCollectionsErrorCode code, Throwable thrown,
            Throwable first, Throwable second) {
        DiwanCollectionsException error =
                assertInstanceOf(DiwanCollectionsException.class, thrown);
        assertEquals(code, error.errorCode());
        assertTrue(reachable(thrown, first));
        assertTrue(reachable(thrown, second));
    }

    private static void assertCodedWithFailure(DiwanCollectionsErrorCode code, Throwable thrown,
            Throwable failure) {
        DiwanCollectionsException error =
                assertInstanceOf(DiwanCollectionsException.class, thrown);
        assertEquals(code, error.errorCode());
        assertEquals(1, thrown.getSuppressed().length);
        assertTrue(reachable(thrown.getSuppressed()[0], failure));
    }

    // ---- zip split ----

    @Test
    void zipRightSideCloseFailureIsSuppressedUnderFirstOrFailNoMatch() {
        CloseCountingSource<Integer> a = new CloseCountingSource<>(TWO);
        IllegalStateException failure = new IllegalStateException("b close");
        CloseCountingSource<Integer> b = new CloseCountingSource<>(TWO, failure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), Integer::sum).firstOrFail(x -> x > 100));

        assertCodedWithFailure(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown, failure);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void zipLeftSideCloseFailureIsSuppressedUnderFirstOrFailNoMatch() {
        IllegalStateException failure = new IllegalStateException("a close");
        CloseCountingSource<Integer> a = new CloseCountingSource<>(TWO, failure);
        CloseCountingSource<Integer> b = new CloseCountingSource<>(TWO);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), Integer::sum).firstOrFail(x -> x > 100));

        assertCodedWithFailure(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown, failure);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    // ---- concat with an inner view ----

    @Test
    void concatInnerViewCloseFailureIsSuppressedUnderSoleNoMatch() {
        CloseCountingSource<Integer> a = new CloseCountingSource<>(TWO);
        IllegalStateException failure = new IllegalStateException("b close");
        CloseCountingSource<Integer> b = new CloseCountingSource<>(THREE, failure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable.from(a)
                .concat(LazyEnumerable.from(b)).sole(x -> x > 100));

        assertCodedWithFailure(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown, failure);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void concatInnerViewCloseFailureIsSuppressedUnderSumOverflow() {
        CloseCountingSource<Long> a = new CloseCountingSource<>(List.of(Long.MAX_VALUE));
        IllegalStateException failure = new IllegalStateException("b close");
        CloseCountingSource<Long> b = new CloseCountingSource<>(List.of(1L, 2L), failure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable.from(a)
                .concat(LazyEnumerable.from(b)).sum(Long::longValue));

        assertCodedWithFailure(DiwanCollectionsErrorCode.SUM_OVERFLOW, thrown, failure);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    // ---- flatMap returning a Diwan view ----

    @Test
    void flatMapInnerViewCloseFailureIsSuppressedUnderFirstOrFailNoMatch() {
        CloseCountingSource<Integer> outer = new CloseCountingSource<>(TWO);
        IllegalStateException failure = new IllegalStateException("inner close");
        CloseCountingSource<Integer> inner = new CloseCountingSource<>(THREE, failure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable.from(outer)
                .flatMap(x -> LazyEnumerable.from(inner)).firstOrFail(x -> x > 100));

        DiwanCollectionsException error =
                assertInstanceOf(DiwanCollectionsException.class, thrown);
        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, error.errorCode());
        assertTrue(reachable(thrown, failure));
        assertEquals(1, outer.closeCount());
        assertEquals(2, inner.closeCount(), "one inner pass per outer element, each closed once");
    }

    // ---- a Diwan view as the chain source ----

    @Test
    void viewAsChainSourceCloseFailureIsSuppressedUnderFirstOrFailNoMatch() {
        IllegalStateException failure = new IllegalStateException("source close");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE, failure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable
                .from(LazyEnumerable.from(source)).firstOrFail(x -> x > 100));

        assertCodedWithFailure(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown, failure);
        assertEquals(1, source.closeCount());
    }

    // ---- both zip sides fail to close ----

    @Test
    void bothZipSidesCloseFailuresAreKeptUnderFirstOrFailNoMatch() {
        IllegalStateException left = new IllegalStateException("a close");
        IllegalStateException right = new IllegalStateException("b close");
        CloseCountingSource<Integer> a = new CloseCountingSource<>(TWO, left);
        CloseCountingSource<Integer> b = new CloseCountingSource<>(TWO, right);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), Integer::sum).firstOrFail(x -> x > 100));

        assertCodedWithBothKept(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown, left, right);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void bothZipSidesCloseFailuresKeepFirstAsPrimaryWhenNothingIsPending() {
        IOException left = new IOException("a close");
        IOException right = new IOException("b close");
        CloseCountingSource<Integer> a = new CloseCountingSource<>(TWO, left);
        CloseCountingSource<Integer> b = new CloseCountingSource<>(TWO, right);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), Integer::sum).toList());

        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
        Throwable cause = error.getCause();
        assertTrue(cause == left || cause == right);
        Throwable other = cause == left ? right : left;
        assertNotSame(cause, other);
        assertEquals(1, thrown.getSuppressed().length);
        assertTrue(reachable(thrown.getSuppressed()[0], other));
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void zipSideCloseFailureWithNothingPendingPropagatesOnce() {
        IOException cause = new IOException("a close");
        CloseCountingSource<Integer> a = new CloseCountingSource<>(TWO, cause);
        CloseCountingSource<Integer> b = new CloseCountingSource<>(TWO);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), Integer::sum).toList());

        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertSame(cause, error.getCause());
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    // ---- nested zip ----

    @Test
    void nestedZipLeftCloseFailureIsSuppressedUnderFirstOrFailNoMatch() {
        IllegalStateException failure = new IllegalStateException("a close");
        CloseCountingSource<Integer> a = new CloseCountingSource<>(TWO, failure);
        CloseCountingSource<Integer> b = new CloseCountingSource<>(TWO);
        CloseCountingSource<Integer> c = new CloseCountingSource<>(TWO);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), Integer::sum)
                .zipAll(LazyEnumerable.from(c), Integer::sum).firstOrFail(x -> x > 100));

        assertCodedWithFailure(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown, failure);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
        assertEquals(1, c.closeCount());
    }
}
