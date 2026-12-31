// --- about start ---
// desc: Tests the lazy fold terminals: each fold's value, falsy values, empty chains, the
//   argument checks before the source opens, one pass and one close, and where a close
//   failure goes.
// outline: LazyFoldsTest
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.LazyEnumerable;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.junit.jupiter.api.Test;

/** Tests {@link LazyFolds}. */
class LazyFoldsTest {

    private static final List<Integer> THREE = List.of(1, 2, 3);

    private static LazyEnumerable<Integer> view(List<Integer> items) {
        return LazyEnumerable.from(items);
    }

    private static Object codeOf(Throwable thrown) {
        return assertInstanceOf(DiwanCollectionsException.class, thrown).errorCode();
    }

    @Test
    void sumAddsTheLongValues() {
        assertEquals(6L, LazyFolds.sum(view(THREE), Integer::longValue));
    }

    @Test
    void sumOfAnEmptyChainIsZero() {
        assertEquals(0L, LazyFolds.sum(view(List.of()), Integer::longValue));
    }

    @Test
    void sumDoubleAddsTheDoubleValues() {
        assertEquals(3.75, LazyFolds.sumDouble(view(List.of(1, 2)), v -> v + 0.25 * v));
        assertEquals(0.0, LazyFolds.sumDouble(view(List.of()), Integer::doubleValue));
    }

    @Test
    void sumDecimalRoundsHalfUpByDefault() {
        BigDecimal total = LazyFolds.sumDecimal(
                view(List.of(1, 2)), v -> new BigDecimal("0.125"), 2);

        assertEquals(new BigDecimal("0.25"), total);
        assertEquals(new BigDecimal("0.13"), LazyFolds.sumDecimal(
                view(List.of(1)), v -> new BigDecimal("0.125"), 2));
    }

    @Test
    void sumDecimalUsesTheGivenMode() {
        BigDecimal total = LazyFolds.sumDecimal(
                view(List.of(1)), v -> new BigDecimal("0.125"), 2, RoundingMode.DOWN);

        assertEquals(new BigDecimal("0.12"), total);
        assertEquals(new BigDecimal("0.00"), LazyFolds.sumDecimal(
                view(List.of()), v -> BigDecimal.ONE, 2, RoundingMode.DOWN));
    }

    @Test
    void sumDecimalKeepsTheJdkArithmeticExceptionForUnnecessary() {
        assertThrows(ArithmeticException.class, () -> LazyFolds.sumDecimal(
                view(List.of(1)), v -> new BigDecimal("0.125"), 2, RoundingMode.UNNECESSARY));
    }

    @Test
    void avgOfASingleZeroIsPresent() {
        OptionalDouble average = LazyFolds.avg(view(List.of(0)), Integer::doubleValue);

        assertTrue(average.isPresent());
        assertEquals(0.0, average.getAsDouble());
    }

    @Test
    void avgDividesTheSumByTheCount() {
        assertEquals(2.0, LazyFolds.avg(view(THREE), Integer::doubleValue).getAsDouble());
        assertTrue(LazyFolds.avg(view(List.of()), Integer::doubleValue).isEmpty());
    }

    @Test
    void minAndMaxKeepAZeroKey() {
        List<Integer> items = List.of(0, 5, 3);

        assertEquals(Optional.of(0), LazyFolds.min(view(items), v -> v));
        assertEquals(Optional.of(5), LazyFolds.max(view(items), v -> v));
        assertEquals(Optional.of(0), LazyFolds.max(view(List.of(-2, 0, -7)), v -> v));
    }

    @Test
    void minAndMaxOfAnEmptyChainAreEmpty() {
        assertTrue(LazyFolds.min(view(List.of()), v -> v).isEmpty());
        assertTrue(LazyFolds.max(view(List.of()), v -> v).isEmpty());
    }

    @Test
    void reduceCarriesAZeroResultOn() {
        int result = LazyFolds.reduce(view(THREE), 9, (carry, v) -> v == 2 ? 0 : carry + v);

        assertEquals(3, result);
        assertEquals(7, LazyFolds.reduce(view(List.of()), 7, (carry, v) -> carry + v));
    }

    @Test
    void implodeKeepsFalsyValuesAsText() {
        LazyEnumerable<Object> falsy = LazyEnumerable.from(List.of(0, "", false));

        assertEquals("0, , false", LazyFolds.implode(falsy, ", "));
    }

    @Test
    void implodeWithATextFunctionAndJoinHoldTheLastItemBack() {
        assertEquals("a1-a2-a3", LazyFolds.implode(view(THREE), v -> "a" + v, "-"));
        assertEquals("1, 2 and 3", LazyFolds.join(view(THREE), ", ", " and "));
        assertEquals("", LazyFolds.implode(view(List.of()), ", "));
        assertEquals("", LazyFolds.join(view(List.of()), ", ", " and "));
        assertEquals("1", LazyFolds.join(view(List.of(1)), ", ", " and "));
    }

    @Test
    void everyFoldReadsOneIteratorAndOnePullPerElement() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(THREE);

        assertEquals(6L, LazyFolds.sum(LazyEnumerable.from(source), Integer::longValue));

        assertEquals(1, source.iteratorCalls());
        assertEquals(3, source.nextCalls());
    }

    @Test
    void reduceAndJoinAlsoReadOnePassWithOnePullPerElement() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(THREE);

        assertEquals("1, 2 and 3", LazyFolds.join(LazyEnumerable.from(source), ", ", " and "));

        assertEquals(1, source.iteratorCalls());
        assertEquals(3, source.nextCalls());
    }

    @Test
    void aNullCallbackThrowsBeforeTheSourceOpens() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE);
        LazyEnumerable<Integer> chain = LazyEnumerable.from(source);

        assertThrows(NullPointerException.class, () -> LazyFolds.sum(chain, null));
        assertThrows(NullPointerException.class, () -> LazyFolds.sumDouble(chain, null));
        assertThrows(NullPointerException.class, () -> LazyFolds.avg(chain, null));
        assertThrows(NullPointerException.class, () -> LazyFolds.min(chain, null));
        assertThrows(NullPointerException.class, () -> LazyFolds.max(chain, null));
        assertThrows(NullPointerException.class, () -> LazyFolds.reduce(chain, 0, null));
        assertThrows(NullPointerException.class, () -> LazyFolds.implode(chain, null));
        assertThrows(NullPointerException.class,
                () -> LazyFolds.implode(chain, v -> "x", null));
        assertThrows(NullPointerException.class, () -> LazyFolds.join(chain, ", ", null));
        assertThrows(NullPointerException.class, () -> LazyFolds.sumDecimal(
                chain, v -> BigDecimal.ONE, 2, null));
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.closeCount());
    }

    @Test
    void aScaleBelowZeroThrowsBeforeTheSourceOpens() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyFolds.sumDecimal(
                LazyEnumerable.from(source), v -> BigDecimal.ONE, -1));

        assertEquals(DiwanCollectionsErrorCode.SCALE_TOO_SMALL, codeOf(thrown));
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.closeCount());
    }

    @Test
    void aNullDecimalResultThrowsNullCallbackResult() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyFolds.sumDecimal(
                LazyEnumerable.from(source), v -> null, 2));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, codeOf(thrown));
        assertEquals(1, source.iteratorCalls());
        assertEquals(1, source.closeCount());
    }

    @Test
    void sumOverflowIsThrownAfterTheFullReadWithTheCloseFailureSuppressed() {
        IOException closeFailure = new IOException("io");
        CloseCountingSource<Long> source = new CloseCountingSource<>(
                List.of(Long.MAX_VALUE, 1L), closeFailure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyFolds.sum(
                LazyEnumerable.from(source), Long::longValue));

        assertEquals(DiwanCollectionsErrorCode.SUM_OVERFLOW, codeOf(thrown));
        assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
        assertEquals(1, source.iteratorCalls());
        assertEquals(1, source.closeCount());
    }

    @Test
    void aFirstCallbackThatThrowsPullsOnceAndClosesOnce() {
        CloseCountingSource<Integer> closing = new CloseCountingSource<>(THREE);
        PullCountingIterable<Integer> pulling = new PullCountingIterable<>(THREE);
        IllegalStateException failure = new IllegalStateException("boom");

        Throwable first = assertThrows(Throwable.class, () -> LazyFolds.sumDouble(
                LazyEnumerable.from(closing), v -> {
                    throw failure;
                }));
        assertThrows(IllegalStateException.class, () -> LazyFolds.sumDouble(
                LazyEnumerable.from(pulling), v -> {
                    throw failure;
                }));

        assertSame(failure, first);
        assertEquals(1, closing.closeCount());
        assertEquals(1, pulling.iteratorCalls());
        assertEquals(1, pulling.nextCalls());
    }

    @Test
    void aCodedErrorStaysPrimaryAndTheCloseFailureIsSuppressed() {
        IOException closeFailure = new IOException("io");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE, closeFailure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyFolds.sumDecimal(
                LazyEnumerable.from(source), v -> null, 2));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, codeOf(thrown));
        assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
    }

    @Test
    void aCloseFailureAfterACleanFoldIsReportedAsSourceCloseFailed() {
        IOException closeFailure = new IOException("io");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(THREE, closeFailure);

        Throwable thrown = assertThrows(Throwable.class, () -> LazyFolds.sum(
                LazyEnumerable.from(source), Integer::longValue));

        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
        assertSame(closeFailure, error.getCause());
        assertEquals(1, source.closeCount());
    }
}
