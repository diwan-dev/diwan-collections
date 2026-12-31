// --- about start ---
// desc: Tests the lazy one-pass sum, sumDouble, sumDecimal and avg: exact long totals and SUM_OVERFLOW, double totals, decimal rounding, coded errors, falsy values, one pull per element, closing and agreement with the eager calls.
// outline: sum, sumDouble, sumDecimal, avg, falsyValues, onePass, errors, nullArguments, closeFailure, eagerAgreement
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableSumTest {

    private static final int HUNDRED = 100;

    private static <T> PullCountingIterable<T> counting(List<T> items) {
        return new PullCountingIterable<>(items);
    }

    private static LazyEnumerable<Long> lazy(Long... items) {
        return LazyEnumerable.from(asList(items));
    }

    private static LazyEnumerable<BigDecimal> lazyDecimals(String... items) {
        List<BigDecimal> list = new ArrayList<>();
        for (String item : items) {
            list.add(item == null ? null : new BigDecimal(item));
        }
        return LazyEnumerable.from(list);
    }

    private static DiwanCollectionsException assertCoded(DiwanCollectionsErrorCode code,
            Throwable thrown) {
        DiwanCollectionsException error = (DiwanCollectionsException) thrown;
        assertEquals(code, error.errorCode());
        return error;
    }

    // sum

    @Test
    void sumAddsTheValues() {
        assertEquals(6L, lazy(1L, 2L, 3L).sum(x -> x));
    }

    @Test
    void sumOfAnEmptyViewIsZero() {
        assertEquals(0L, lazy().sum(x -> x));
    }

    @Test
    void sumAcceptsATotalThatLeftTheRangeAndCameBackAbove() {
        assertEquals(Long.MAX_VALUE, lazy(Long.MAX_VALUE, 1L, -1L).sum(x -> x));
    }

    @Test
    void sumAcceptsATotalThatLeftTheRangeAndCameBackBelow() {
        assertEquals(Long.MIN_VALUE, lazy(Long.MIN_VALUE, -1L, 1L).sum(x -> x));
    }

    @Test
    void sumThrowsSumOverflowAboveAfterTheFullRead() {
        PullCountingIterable<Long> source = counting(asList(Long.MAX_VALUE, 1L));

        Throwable thrown = assertThrows(DiwanCollectionsException.class,
                () -> LazyEnumerable.from(source).sum(x -> x));

        assertCoded(DiwanCollectionsErrorCode.SUM_OVERFLOW, thrown);
        assertEquals(2, source.nextCalls());
        assertEquals(1, source.iteratorCalls());
    }

    @Test
    void sumThrowsSumOverflowBelow() {
        Throwable thrown = assertThrows(DiwanCollectionsException.class,
                () -> lazy(Long.MIN_VALUE, -1L).sum(x -> x));

        assertCoded(DiwanCollectionsErrorCode.SUM_OVERFLOW, thrown);
    }

    @Test
    void sumReadsEveryElementEvenAfterTheTotalIsOutOfRange() {
        PullCountingIterable<Long> source = counting(asList(Long.MAX_VALUE, 1L, 5L, 7L));

        assertThrows(DiwanCollectionsException.class,
                () -> LazyEnumerable.from(source).sum(x -> x));

        assertEquals(4, source.nextCalls());
    }

    // sumDouble

    @Test
    void sumDoubleAddsTheValues() {
        LazyEnumerable<Double> view = LazyEnumerable.from(asList(0.5, 0.25));

        assertEquals(0.75, view.sumDouble(x -> x));
    }

    @Test
    void sumDoubleOfAnEmptyViewIsZero() {
        assertEquals(0.0, LazyEnumerable.from(new ArrayList<Double>()).sumDouble(x -> x));
    }

    // sumDecimal

    @Test
    void sumDecimalRoundsOnceHalfUp() {
        BigDecimal total = lazyDecimals("0.125", "0.125").sumDecimal(x -> x, 1);

        assertEquals(new BigDecimal("0.3"), total);
    }

    @Test
    void sumDecimalRoundsByTheGivenMode() {
        BigDecimal total = lazyDecimals("0.125", "0.125")
                .sumDecimal(x -> x, 1, RoundingMode.DOWN);

        assertEquals(new BigDecimal("0.2"), total);
    }

    @Test
    void sumDecimalOfAnEmptyViewIsZeroAtTheScale() {
        BigDecimal total = lazyDecimals().sumDecimal(x -> x, 2);

        assertEquals(new BigDecimal("0.00"), total);
        assertEquals(2, total.scale());
    }

    @Test
    void sumDecimalWithANullPartThrowsNullCallbackResult() {
        Throwable thrown = assertThrows(DiwanCollectionsException.class,
                () -> lazyDecimals("1.5", null).sumDecimal(x -> x, 1));

        DiwanCollectionsException error =
                assertCoded(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, thrown);
        assertEquals("sumDecimal", error.context().get("member"));
        assertEquals("value", error.context().get("argument"));
    }

    @Test
    void sumDecimalWithANegativeScaleThrowsBeforeAnyRead() {
        PullCountingIterable<BigDecimal> source = counting(asList(new BigDecimal("1")));

        Throwable thrown = assertThrows(DiwanCollectionsException.class,
                () -> LazyEnumerable.from(source).sumDecimal(x -> x, -1));

        assertCoded(DiwanCollectionsErrorCode.SCALE_TOO_SMALL, thrown);
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    // avg

    @Test
    void avgIsTheTotalOverTheCount() {
        OptionalDouble average = lazy(1L, 2L, 4L).avg(x -> x);

        assertTrue(average.isPresent());
        assertEquals(7.0 / 3, average.getAsDouble());
    }

    @Test
    void avgOfAnEmptyViewIsEmpty() {
        assertFalse(lazy().avg(x -> x).isPresent());
    }

    @Test
    void avgOfASingleZeroIsPresentZero() {
        OptionalDouble average = lazy(0L).avg(x -> x);

        assertTrue(average.isPresent());
        assertEquals(0.0, average.orElse(-1.0));
    }

    // falsy values

    @Test
    void sumOfASingleZeroIsZero() {
        assertEquals(0L, lazy(0L).sum(x -> x));
    }

    @Test
    void sumDoubleOfASingleZeroIsZero() {
        assertEquals(0.0, LazyEnumerable.from(asList(0.0)).sumDouble(x -> x));
    }

    // eager agreement with independent literals

    @Test
    void sumAgreesWithTheEagerCallAndTheLiteral() {
        List<Long> items = asList(10L, -4L, 7L);

        assertEquals(13L, LazyEnumerable.from(items).sum(x -> x));
        assertEquals(13L, EnumerableList.of(items).sum(x -> x));
    }

    @Test
    void sumDoubleAgreesWithTheEagerCallAndTheLiteral() {
        List<Double> items = asList(0.5, 0.25);

        assertEquals(0.75, LazyEnumerable.from(items).sumDouble(x -> x));
        assertEquals(0.75, EnumerableList.of(items).sumDouble(x -> x));
    }

    @Test
    void sumDecimalAgreesWithTheEagerCallAndTheLiteral() {
        List<BigDecimal> items = asList(new BigDecimal("0.125"), new BigDecimal("0.125"));

        assertEquals(new BigDecimal("0.3"), LazyEnumerable.from(items).sumDecimal(x -> x, 1));
        assertEquals(new BigDecimal("0.3"), EnumerableList.of(items).sumDecimal(x -> x, 1));
        assertEquals(new BigDecimal("0.2"),
                LazyEnumerable.from(items).sumDecimal(x -> x, 1, RoundingMode.DOWN));
        assertEquals(new BigDecimal("0.2"),
                EnumerableList.of(items).sumDecimal(x -> x, 1, RoundingMode.DOWN));
    }

    @Test
    void avgAgreesWithTheEagerCallAndTheLiteral() {
        List<Long> items = asList(1L, 2L, 4L);

        assertEquals(7.0 / 3, LazyEnumerable.from(items).avg(x -> x).getAsDouble());
        assertEquals(7.0 / 3, EnumerableList.of(items).avg(x -> x).getAsDouble());
    }

    // one pass

    @Test
    void everyTerminalReadsEachElementOnceWithOneIteratorCall() {
        List<Integer> items = IntStream.rangeClosed(1, HUNDRED).boxed()
                .collect(Collectors.toList());
        List<PullCountingIterable<Integer>> sources = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            sources.add(counting(items));
        }

        LazyEnumerable.from(sources.get(0)).sum(x -> x);
        LazyEnumerable.from(sources.get(1)).sumDouble(x -> x);
        LazyEnumerable.from(sources.get(2)).sumDecimal(x -> BigDecimal.valueOf(x), 0);
        LazyEnumerable.from(sources.get(3)).sumDecimal(x -> BigDecimal.valueOf(x), 0,
                RoundingMode.DOWN);
        LazyEnumerable.from(sources.get(4)).avg(x -> x);

        for (PullCountingIterable<Integer> source : sources) {
            assertEquals(1, source.iteratorCalls());
            assertEquals(HUNDRED, source.nextCalls());
        }
    }

    @Test
    void aFirstCallbackThatThrowsStopsAfterOnePullAndClosesOnce() {
        IllegalStateException failure = new IllegalStateException("callback failed");
        PullCountingIterable<Long> pulls = counting(asList(1L, 2L, 3L));
        CloseCountingSource<Long> closing = new CloseCountingSource<>(asList(1L, 2L, 3L));

        Throwable first = assertThrows(Throwable.class, () -> LazyEnumerable.from(pulls)
                .sum(x -> {
                    throw failure;
                }));
        Throwable second = assertThrows(Throwable.class, () -> LazyEnumerable.from(closing)
                .sum(x -> {
                    throw failure;
                }));

        assertSame(failure, first);
        assertSame(failure, second);
        assertEquals(1, pulls.nextCalls());
        assertEquals(1, closing.closeCount());
    }

    // null arguments

    @Test
    void nullCallbacksAndModeAreRejectedBeforeAnyRead() {
        PullCountingIterable<BigDecimal> source = counting(asList(new BigDecimal("1")));
        LazyEnumerable<BigDecimal> view = LazyEnumerable.from(source);

        assertThrows(NullPointerException.class, () -> view.sum(null));
        assertThrows(NullPointerException.class, () -> view.sumDouble(null));
        assertThrows(NullPointerException.class, () -> view.sumDecimal(null, 1));
        assertThrows(NullPointerException.class,
                () -> view.sumDecimal(null, 1, RoundingMode.DOWN));
        assertThrows(NullPointerException.class, () -> view.sumDecimal(x -> x, 1, null));
        assertThrows(NullPointerException.class, () -> view.avg(null));
        assertEquals(0, source.iteratorCalls());
    }

    // close failure

    @Test
    void sumOverflowKeepsTheRawCloseFailureAsSuppressed() {
        IllegalStateException closeFailure = new IllegalStateException("close failed");
        CloseCountingSource<Long> source =
                new CloseCountingSource<>(asList(Long.MAX_VALUE, 1L), closeFailure);

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).sum(x -> x));

        assertCoded(DiwanCollectionsErrorCode.SUM_OVERFLOW, thrown);
        assertEquals(1, thrown.getSuppressed().length);
        assertSame(closeFailure, thrown.getSuppressed()[0]);
        assertEquals(1, source.closeCount());
    }
}
