// --- about start ---
// desc: Tests percentageDecimal(test, scale[, mode]): exact rounding, errors, empty lists.
// outline: EnumerableListPercentageDecimalTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.aristonis.diwan.collection.list.HookedListFixtures.Unreadable;
import org.junit.jupiter.api.Test;

class EnumerableListPercentageDecimalTest {

    private static final String SCALE_MESSAGE =
            "diwan.collections.SCALE_TOO_SMALL: percentageDecimal scale must be at least 0: ";
    private static final Predicate<Integer> IS_ONE = x -> x != null && x == 1;
    private static final int[][] SHARES = {
        {1, 3}, {2, 3}, {1, 7}, {23, 40}, {1, 1}, {0, 5}, {7, 13}, {3, 1000}
    };

    /** Builds a list of n integers in which the first m are 1 and the rest are 0. */
    private static EnumerableList<Integer> shares(int matches, int size) {
        int[] values = new int[size];
        for (int i = 0; i < matches; i++) {
            values[i] = 1;
        }
        return ints(values);
    }

    private static BigDecimal oracle(int matches, int size, int scale, RoundingMode mode) {
        return BigDecimal.valueOf(matches)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(size), scale, mode);
    }

    private static BigDecimal share(EnumerableList<Integer> list, int scale, RoundingMode mode) {
        return list.percentageDecimal(IS_ONE, scale, mode).get();
    }

    private static void assertScaleError(DiwanCollectionsException error, int scale) {
        assertEquals(DiwanCollectionsErrorCode.SCALE_TOO_SMALL, error.errorCode());
        assertEquals(ErrorKind.USAGE, error.errorCode().kind());
        assertEquals(Map.of("scale", scale), error.context());
        assertEquals(SCALE_MESSAGE + scale, error.getMessage());
    }

    private static void assertNpe(Runnable call, String name) {
        NullPointerException error = assertThrows(NullPointerException.class, call::run);
        assertEquals(name, error.getMessage());
    }

    // rounding

    @Test
    void percentageDecimalOfOneInThreeAtScaleTwoIsThirtyThreePointThirtyThree() {
        Optional<BigDecimal> result = ints(1, 2, 3).percentageDecimal(x -> x == 1, 2);

        assertEquals(Optional.of(new BigDecimal("33.33")), result);
        assertEquals(2, result.get().scale());
    }

    @Test
    void percentageDecimalRoundsHalfUpByDefault() {
        assertEquals(new BigDecimal("58"), shares(23, 40).percentageDecimal(IS_ONE, 0).get());
    }

    @Test
    void percentageDecimalWithHalfUpRoundsFiftySevenPointFiveUp() {
        assertEquals(new BigDecimal("58"), share(shares(23, 40), 0, RoundingMode.HALF_UP));
    }

    @Test
    void percentageDecimalWithDownTruncatesFiftySevenPointFive() {
        assertEquals(new BigDecimal("57"), share(shares(23, 40), 0, RoundingMode.DOWN));
    }

    @Test
    void percentageDecimalWithHalfEvenRoundsFiftySevenPointFiveToEven() {
        assertEquals(new BigDecimal("58"), share(shares(23, 40), 0, RoundingMode.HALF_EVEN));
    }

    @Test
    void percentageDecimalOfOneInEightHalfUpIsThirteen() {
        assertEquals(new BigDecimal("13"), share(shares(1, 8), 0, RoundingMode.HALF_UP));
    }

    @Test
    void percentageDecimalOfOneInEightHalfEvenIsTwelve() {
        assertEquals(new BigDecimal("12"), share(shares(1, 8), 0, RoundingMode.HALF_EVEN));
    }

    @Test
    void percentageDecimalAtScaleOneRoundsFiftyOnePointTwoFiveUp() {
        assertEquals(new BigDecimal("51.3"), shares(41, 80).percentageDecimal(IS_ONE, 1).get());
    }

    @Test
    void percentageDecimalWhenEveryElementMatchesIsOneHundredWithScaleTwo() {
        BigDecimal result = shares(5, 5).percentageDecimal(IS_ONE, 2).get();

        assertEquals(new BigDecimal("100.00"), result);
        assertEquals(2, result.scale());
    }

    @Test
    void percentageDecimalWithNoMatchIsZeroWithScaleTwo() {
        BigDecimal result = shares(0, 5).percentageDecimal(IS_ONE, 2).get();

        assertEquals(new BigDecimal("0.00"), result);
        assertEquals(2, result.scale());
    }

    @Test
    void percentageDecimalKeepsFortyDigitsAtScaleForty() {
        BigDecimal result = shares(1, 3).percentageDecimal(IS_ONE, 40).get();

        assertEquals(40, result.scale());
        assertEquals(oracle(1, 3, 40, RoundingMode.HALF_UP), result);
    }

    @Test
    void percentageDecimalTwoArgumentFormEqualsTheHalfUpFormForManyShares() {
        int[] sizes = {7, 13, 40};
        int[] scales = {0, 1, 2, 5};

        for (int size : sizes) {
            for (int matches = 0; matches <= size; matches += 3) {
                for (int scale : scales) {
                    EnumerableList<Integer> list = shares(matches, size);

                    assertEquals(share(list, scale, RoundingMode.HALF_UP),
                            list.percentageDecimal(IS_ONE, scale).get());
                }
            }
        }
    }

    @Test
    void percentageDecimalEqualsTheIndependentOracleForEveryRoundingMode() {
        for (int[] pair : SHARES) {
            for (RoundingMode mode : RoundingMode.values()) {
                if (mode == RoundingMode.UNNECESSARY) {
                    continue;
                }
                assertEquals(oracle(pair[0], pair[1], 2, mode),
                        share(shares(pair[0], pair[1]), 2, mode));
            }
        }
    }

    @Test
    void percentageDecimalPassesANullElementToThePredicate() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, null, 3));

        assertEquals(new BigDecimal("33.33"), list.percentageDecimal(x -> x == null, 2).get());
    }

    @Test
    void percentageDecimalCallsThePredicateOncePerElement() {
        AtomicInteger calls = new AtomicInteger();

        shares(3, 7).percentageDecimal(x -> {
            calls.incrementAndGet();
            return x == 1;
        }, 2);

        assertEquals(7, calls.get());
    }

    @Test
    void percentageDecimalPassesAPredicateExceptionThrough() {
        IllegalStateException failure = new IllegalStateException("boom");

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> ints(1, 2).percentageDecimal(x -> {
                    throw failure;
                }, 2));

        assertEquals(failure, thrown);
    }

    // empty and UNNECESSARY

    @Test
    void percentageDecimalOfAnEmptyListAtScaleTwoIsEmptyWithoutCallingThePredicate() {
        AtomicInteger calls = new AtomicInteger();

        Optional<BigDecimal> result = EnumerableList.<Integer>empty().percentageDecimal(x -> {
            calls.incrementAndGet();
            return true;
        }, 2);

        assertEquals(Optional.empty(), result);
        assertEquals(0, calls.get());
    }

    @Test
    void percentageDecimalOfAnEmptyListAtScaleZeroIsEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        assertEquals(Optional.empty(), list.percentageDecimal(IS_ONE, 0));
    }

    @Test
    void percentageDecimalOfAnEmptyListWithUnnecessaryIsEmpty() {
        assertEquals(Optional.empty(), EnumerableList.<Integer>empty()
                .percentageDecimal(IS_ONE, 2, RoundingMode.UNNECESSARY));
    }

    @Test
    void percentageDecimalWithUnnecessaryGivesAnExactQuarter() {
        assertEquals(new BigDecimal("25.00"),
                share(shares(1, 4), 2, RoundingMode.UNNECESSARY));
    }

    @Test
    void percentageDecimalWithUnnecessaryThrowsTheJdkErrorWhenRoundingIsNeeded() {
        EnumerableList<Integer> list = shares(1, 3);

        Throwable error = assertThrows(ArithmeticException.class,
                () -> list.percentageDecimal(IS_ONE, 2, RoundingMode.UNNECESSARY));

        assertEquals(false, error instanceof DiwanCollectionsException);
    }

    // argument errors

    @Test
    void percentageDecimalRejectsANullTestInTheTwoArgumentForm() {
        EnumerableList<Integer> list = ints(1);

        assertNpe(() -> list.percentageDecimal(null, 2), "test");
    }

    @Test
    void percentageDecimalRejectsANullTestInTheThreeArgumentForm() {
        EnumerableList<Integer> list = ints(1);

        assertNpe(() -> list.percentageDecimal(null, 2, RoundingMode.HALF_UP), "test");
    }

    @Test
    void percentageDecimalRejectsANullMode() {
        EnumerableList<Integer> list = ints(1);

        assertNpe(() -> list.percentageDecimal(IS_ONE, 2, null), "mode");
    }

    @Test
    void percentageDecimalChecksTheTestBeforeTheModeAndTheScale() {
        EnumerableList<Integer> list = ints(1);

        assertNpe(() -> list.percentageDecimal(null, -1, null), "test");
    }

    @Test
    void percentageDecimalRejectsANegativeScaleOnANonEmptyList() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = ints(1, 2);

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.percentageDecimal(x -> {
                    calls.incrementAndGet();
                    return true;
                }, -1));

        assertScaleError(error, -1);
        assertEquals(0, calls.get());
    }

    @Test
    void percentageDecimalWithModeRejectsANegativeScaleOnANonEmptyList() {
        EnumerableList<Integer> list = ints(1, 2);

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.percentageDecimal(IS_ONE, -1, RoundingMode.HALF_UP));

        assertScaleError(error, -1);
    }

    @Test
    void percentageDecimalRejectsANegativeScaleOnAnEmptyList() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.percentageDecimal(IS_ONE, -1));

        assertScaleError(error, -1);
    }

    @Test
    void percentageDecimalRejectsANegativeScaleBeforeReadingTheReceiver() {
        AtomicInteger calls = new AtomicInteger();
        Unreadable<Integer> list = new Unreadable<>();

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.percentageDecimal(x -> {
                    calls.incrementAndGet();
                    return true;
                }, -1, RoundingMode.HALF_UP));

        assertScaleError(error, -1);
        assertEquals(0, calls.get());
    }

    @Test
    void percentageDecimalReportsTheMinimumIntegerScaleUnchanged() {
        EnumerableList<Integer> list = ints(1);

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.percentageDecimal(IS_ONE, Integer.MIN_VALUE));

        assertScaleError(error, Integer.MIN_VALUE);
    }
}
