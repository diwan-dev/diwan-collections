// --- about start ---
// desc: Tests that a coded terminal error (ITEM_NOT_FOUND, MULTIPLE_ITEMS_FOUND, SUM_OVERFLOW, NULL_CALLBACK_RESULT) or a callback Throwable stays primary over a close failure, which is added as suppressed, and that a close failure with nothing pending propagates; the source closes exactly once.
// outline: codedErrorStaysPrimary*, callbackThrowableStaysPrimary, firstOrFailThatFindsItsItem*, onePass*ReadsToTheEnd*
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class LazyEnumerableCodedErrorTest {

    private static final List<Integer> THREE = List.of(1, 2, 3);
    private static final List<Integer> FOUR = List.of(1, 2, 3, 4);

    private record Failure(String name, Supplier<Throwable> make) {
    }

    private static final List<Failure> ANY_CLOSE_FAILURE = List.of(
            new Failure("IOException", () -> new IOException("close failed")),
            new Failure("IllegalStateException", () -> new IllegalStateException("close failed")),
            new Failure("AssertionError", () -> new AssertionError("close failed")));

    private static Stream<DynamicTest> eachCloseFailure(Consumer<Throwable> check) {
        return ANY_CLOSE_FAILURE.stream()
                .map(f -> dynamicTest(f.name(), () -> check.accept(f.make().get())));
    }

    private static <T> CloseCountingSource<T> failing(List<T> items, Throwable failure) {
        return new CloseCountingSource<>(items, failure);
    }

    private static void assertCoded(DiwanCollectionsErrorCode code, Throwable thrown) {
        DiwanCollectionsException error =
                assertInstanceOf(DiwanCollectionsException.class, thrown);
        assertEquals(code, error.errorCode());
    }

    private static void assertOnlySuppressed(Throwable thrown, Throwable closeFailure) {
        assertEquals(1, thrown.getSuppressed().length);
        assertSame(closeFailure, thrown.getSuppressed()[0]);
    }

    // a coded error stays primary

    @TestFactory
    Stream<DynamicTest> codedErrorStaysPrimaryWhenFirstOrFailFindsNothingInAnEmptyView() {
        return eachCloseFailure(closeFailure -> {
            CloseCountingSource<Integer> source = failing(List.of(), closeFailure);

            Throwable thrown = assertThrows(Throwable.class,
                    () -> LazyEnumerable.from(source).firstOrFail());

            assertCoded(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown);
            assertOnlySuppressed(thrown, closeFailure);
            assertEquals(1, source.closeCount());
        });
    }

    @TestFactory
    Stream<DynamicTest> codedErrorStaysPrimaryWhenFirstOrFailTestMatchesNothing() {
        return eachCloseFailure(closeFailure -> {
            CloseCountingSource<Integer> source = failing(THREE, closeFailure);

            Throwable thrown = assertThrows(Throwable.class,
                    () -> LazyEnumerable.from(source).firstOrFail(x -> x > 3));

            assertCoded(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown);
            assertOnlySuppressed(thrown, closeFailure);
            assertEquals(1, source.closeCount());
        });
    }

    @TestFactory
    Stream<DynamicTest> codedErrorStaysPrimaryWhenSoleSeesASecondItem() {
        return eachCloseFailure(closeFailure -> {
            CloseCountingSource<Integer> source = failing(THREE, closeFailure);

            Throwable thrown = assertThrows(Throwable.class,
                    () -> LazyEnumerable.from(source).sole());

            assertCoded(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, thrown);
            assertEquals(2,
                    ((DiwanCollectionsMultipleItemsFoundException) thrown).getCount());
            assertOnlySuppressed(thrown, closeFailure);
            assertEquals(1, source.closeCount());
        });
    }

    @TestFactory
    Stream<DynamicTest> codedErrorStaysPrimaryWhenSoleTestMatchesTwice() {
        return eachCloseFailure(closeFailure -> {
            CloseCountingSource<Integer> source = failing(FOUR, closeFailure);

            Throwable thrown = assertThrows(Throwable.class,
                    () -> LazyEnumerable.from(source).sole(x -> x % 2 == 0));

            assertCoded(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, thrown);
            assertEquals(2,
                    ((DiwanCollectionsMultipleItemsFoundException) thrown).getCount());
            assertOnlySuppressed(thrown, closeFailure);
            assertEquals(1, source.closeCount());
        });
    }

    @TestFactory
    Stream<DynamicTest> codedErrorStaysPrimaryWhenSoleTestMatchesNothing() {
        return eachCloseFailure(closeFailure -> {
            CloseCountingSource<Integer> source = failing(THREE, closeFailure);

            Throwable thrown = assertThrows(Throwable.class,
                    () -> LazyEnumerable.from(source).sole(x -> x > 3));

            assertCoded(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown);
            assertOnlySuppressed(thrown, closeFailure);
            assertEquals(1, source.closeCount());
        });
    }

    @TestFactory
    Stream<DynamicTest> codedErrorStaysPrimaryWhenSumOverflows() {
        return eachCloseFailure(closeFailure -> {
            CloseCountingSource<Long> source =
                    failing(List.of(Long.MAX_VALUE, 1L), closeFailure);

            Throwable thrown = assertThrows(Throwable.class,
                    () -> LazyEnumerable.from(source).sum(x -> x));

            assertCoded(DiwanCollectionsErrorCode.SUM_OVERFLOW, thrown);
            assertOnlySuppressed(thrown, closeFailure);
            assertEquals(1, source.closeCount());
        });
    }

    @TestFactory
    Stream<DynamicTest> codedErrorStaysPrimaryWhenSumDecimalMeetsANullPart() {
        return eachCloseFailure(closeFailure -> {
            CloseCountingSource<BigDecimal> source = failing(
                    Arrays.asList(new BigDecimal("1.5"), null), closeFailure);

            Throwable thrown = assertThrows(Throwable.class,
                    () -> LazyEnumerable.from(source).sumDecimal(x -> x, 1));

            assertCoded(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, thrown);
            assertOnlySuppressed(thrown, closeFailure);
            assertEquals(1, source.closeCount());
        });
    }

    // a callback Throwable stays primary

    @TestFactory
    Stream<DynamicTest> callbackThrowableStaysPrimaryWithTheCloseFailureSuppressedOnce() {
        List<Supplier<Throwable>> callbackFailures = List.of(
                () -> new IllegalArgumentException("callback failed"),
                () -> new AssertionError("callback failed"));
        return callbackFailures.stream().flatMap(makeCallback ->
                eachCloseFailure(closeFailure -> {
                    Throwable callbackFailure = makeCallback.get();
                    CloseCountingSource<Integer> source = failing(THREE, closeFailure);

                    Throwable thrown = assertThrows(Throwable.class,
                            () -> LazyEnumerable.from(source).tapEach(x -> {
                                if (callbackFailure instanceof Error error) {
                                    throw error;
                                }
                                throw (RuntimeException) callbackFailure;
                            }).toList());

                    assertSame(callbackFailure, thrown);
                    assertOnlySuppressed(thrown, closeFailure);
                    assertEquals(1, source.closeCount());
                }));
    }

    // nothing pending: the close failure propagates

    @Test
    void firstOrFailThatFindsItsItemWrapsAnIoCloseFailureInSourceCloseFailed() {
        IOException cause = new IOException("close failed");
        CloseCountingSource<Integer> source = failing(THREE, cause);

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).firstOrFail());

        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
        assertSame(cause, error.getCause());
        assertEquals(0, error.getSuppressed().length);
        assertEquals(1, source.closeCount());
    }

    @Test
    void firstOrFailThatFindsItsItemPassesAnUncheckedCloseFailureThrough() {
        IllegalStateException failure = new IllegalStateException("close failed");
        CloseCountingSource<Integer> source = failing(THREE, failure);

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).firstOrFail());

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
    }

    @Test
    void firstOrFailThatFindsItsItemPassesAnErrorCloseFailureThrough() {
        AssertionError failure = new AssertionError("close failed");
        CloseCountingSource<Integer> source = failing(THREE, failure);

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).firstOrFail());

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
    }

    @Test
    void onePassTerminalThatReadsToTheEndWrapsAnIoCloseFailureAfterTheFullRead() {
        IOException cause = new IOException("close failed");
        CloseCountingSource<Integer> source = failing(THREE, cause);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add).toList());

        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
        assertSame(cause, error.getCause());
        assertEquals(List.of(1, 2, 3), seen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void onePassSumThatReadsToTheEndWrapsAnIoCloseFailureAfterTheFullRead() {
        IOException cause = new IOException("close failed");
        CloseCountingSource<Long> source = failing(List.of(1L, 2L), cause);

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).sum(x -> x));

        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertSame(cause, error.getCause());
        assertEquals(1, source.closeCount());
    }
}
