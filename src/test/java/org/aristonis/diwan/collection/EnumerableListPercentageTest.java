// --- about start ---
// desc: Tests percentage(test, scale), its exact half-up rounding, the scale cap and its seam.
// outline: EnumerableListPercentageTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.HookedListFixtures.ints;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Predicate;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class EnumerableListPercentageTest {

    private static final String SCALE_MESSAGE =
            "diwan.collections.SCALE_TOO_SMALL: percentage scale must be at least 0: ";
    private static final int ORACLE_DIGITS = 400;
    private static final int[][] SHARES = {
        {1, 3}, {2, 3}, {1, 7}, {23, 40}, {1, 1}, {0, 5}, {5, 5}, {1, 99}, {7, 13}, {3, 1000}
    };

    /** Builds a list of n integers in which the first m are 1 and the rest are 0. */
    private static EnumerableList<Integer> shares(int matches, int size) {
        int[] values = new int[size];
        for (int i = 0; i < matches; i++) {
            values[i] = 1;
        }
        return ints(values);
    }

    private static double oracle(long matches, long size) {
        return BigDecimal.valueOf(matches * 100L)
                .divide(BigDecimal.valueOf(size), ORACLE_DIGITS, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private static double bigOracle(long matches, long size) {
        return BigDecimal.valueOf(matches)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(size), ORACLE_DIGITS, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private static double percent(EnumerableList<Integer> list, int scale) {
        return list.percentage(x -> x == 1, scale).getAsDouble();
    }

    private static void assertScaleError(DiwanCollectionsException error, int scale) {
        assertEquals(DiwanCollectionsErrorCode.SCALE_TOO_SMALL, error.errorCode());
        assertEquals(ErrorKind.USAGE, error.errorCode().kind());
        assertEquals(Map.of("scale", scale), error.context());
        assertEquals(SCALE_MESSAGE + scale, error.getMessage());
    }

    // rounding

    @Test
    void percentageOfEachValueInASixElementListRoundsAtScaleTwo() {
        EnumerableList<Integer> list = ints(1, 1, 2, 2, 2, 3);

        assertEquals(33.33, list.percentage(x -> x == 1, 2).getAsDouble());
        assertEquals(50.0, list.percentage(x -> x == 2, 2).getAsDouble());
        assertEquals(16.67, list.percentage(x -> x == 3, 2).getAsDouble());
        assertEquals(0.0, list.percentage(x -> x == 5, 2).getAsDouble());
    }

    @Test
    void percentageOfFourElementsGivesQuarterShares() {
        EnumerableList<Integer> list = ints(1, 2, 2, 3);

        assertEquals(25.0, list.percentage(x -> x == 1, 2).getAsDouble());
        assertEquals(50.0, list.percentage(x -> x == 2, 2).getAsDouble());
        assertEquals(25.0, list.percentage(x -> x == 3, 2).getAsDouble());
        assertEquals(0.0, list.percentage(x -> x == 4, 2).getAsDouble());
    }

    @Test
    void percentageAtScaleZeroRoundsFiftySevenPointFiveUp() {
        assertEquals(58.0, percent(shares(23, 40), 0));
    }

    @Test
    void percentageAtScaleZeroRoundsTwelvePointFiveUp() {
        assertEquals(13.0, percent(shares(1, 8), 0));
    }

    @Test
    void percentageAtScaleOneRoundsTwentyEightPointSevenFiveUp() {
        assertEquals(28.8, percent(shares(23, 80), 1));
    }

    @Test
    void percentageAtScaleOneRoundsFiftyOnePointTwoFiveUp() {
        assertEquals(51.3, percent(shares(41, 80), 1));
    }

    @Test
    void percentageOfOneInThreeAtScaleTwoIsThirtyThreePointThirtyThree() {
        assertEquals(33.33, percent(shares(1, 3), 2));
    }

    @Test
    void percentageOfTwoInThreeAtScaleTwoIsSixtySixPointSixtySeven() {
        assertEquals(66.67, percent(shares(2, 3), 2));
    }

    @Test
    void percentageWithNoMatchIsZero() {
        assertEquals(0.0, percent(shares(0, 7), 2));
    }

    @Test
    void percentageWhenEveryElementMatchesIsOneHundred() {
        assertEquals(100.0, list(5).percentage(x -> true, 2).getAsDouble());
    }

    private static EnumerableList<Integer> list(int size) {
        return shares(0, size);
    }

    @Test
    void percentageCallsThePredicateOncePerElement() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5, 6, 7);
        int[] calls = {0};

        list.percentage(x -> {
            calls[0]++;
            return x > 3;
        }, 2);

        assertEquals(7, calls[0]);
    }

    @Test
    void percentagePassesNullElementsToThePredicate() {
        EnumerableList<String> list = HookedListFixtures.strings("a", null, "b", null);

        double result = list.percentage(x -> x == null, 0).getAsDouble();

        assertEquals(50.0, result);
    }

    // empty list

    @Test
    void percentageOfAnEmptyListIsEmpty() {
        int[] calls = {0};

        OptionalDouble result = EnumerableList.<Integer>empty().percentage(x -> {
            calls[0]++;
            return true;
        }, 2);

        assertEquals(OptionalDouble.empty(), result);
        assertEquals(0, calls[0]);
    }

    @Test
    void percentageOfAnEmptyListStillRejectsANegativeScale() {
        int[] calls = {0};
        Predicate<Integer> test = x -> {
            calls[0]++;
            return true;
        };

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> EnumerableList.<Integer>empty().percentage(test, -1));

        assertScaleError(error, -1);
        assertEquals(0, calls[0]);
    }

    // errors

    @Test
    void percentageWithANegativeScaleThrowsAUsageError() {
        EnumerableList<Integer> list = ints(1, 2, 3);
        int[] calls = {0};
        Predicate<Integer> test = x -> {
            calls[0]++;
            return true;
        };

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.percentage(test, -1));

        assertScaleError(error, -1);
        assertEquals(0, calls[0]);
    }

    @Test
    void percentageReportsTheSmallestIntegerScaleUnchanged() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.percentage(x -> true, Integer.MIN_VALUE));

        assertScaleError(error, Integer.MIN_VALUE);
    }

    // scale cap

    @Test
    void percentageAtTheLargestScaleMatchesTheScaleThirtyFourResult() {
        EnumerableList<Integer> list = ints(1, 2, 2);

        double atMax = percent(list, Integer.MAX_VALUE);

        assertEquals(33.333333333333336, atMax);
        assertEquals(percent(list, 34), atMax);
    }

    @Test
    void percentageAtScaleThirtyThreeEqualsTheLargestScale() {
        for (int[] share : new int[][] {{1, 3}, {1, 7}, {23, 40}}) {
            EnumerableList<Integer> list = shares(share[0], share[1]);

            assertEquals(percent(list, Integer.MAX_VALUE), percent(list, 33));
        }
    }

    @Test
    void percentageAtScaleFortyOfOneInThreeEqualsTheOracle() {
        assertEquals(oracle(1, 3), percent(shares(1, 3), 40));
    }

    @Test
    void percentageAtScaleOneHundredEqualsTheOracle() {
        for (int[] share : SHARES) {
            assertEquals(oracle(share[0], share[1]), percent(shares(share[0], share[1]), 100));
        }
    }

    @Test
    void percentageAtScaleOneThousandEqualsTheOracle() {
        for (int[] share : SHARES) {
            assertEquals(oracle(share[0], share[1]), percent(shares(share[0], share[1]), 1000));
        }
    }

    @Test
    void percentageAtTheLargestScaleEqualsTheOracle() {
        for (int[] share : SHARES) {
            assertEquals(oracle(share[0], share[1]),
                    percent(shares(share[0], share[1]), Integer.MAX_VALUE));
        }
    }

    // seam and no side effects

    @Test
    void capIsThirtyFour() {
        assertEquals(34, ListAggregates.MAX_PERCENTAGE_SCALE);
    }

    @Test
    void percentOfOneInAHugeSizeKeepsEveryDigitAtScaleThirtyFour() {
        assertSeam(1, 1_868_559_387L, 5.351716445071168E-8);
    }

    @Test
    void percentOfTwoInAHugeSizeKeepsEveryDigitAtScaleThirtyFour() {
        assertSeam(2, 1_868_559_387L, 1.0703432890142336E-7);
    }

    @Test
    void percentOfThreeInAnotherHugeSizeKeepsEveryDigitAtScaleThirtyFour() {
        assertSeam(3, 1_853_053_276L, 1.61894967557317E-7);
    }

    private static void assertSeam(long matches, long size, double expected) {
        assertEquals(expected, ListAggregates.percentOf(matches, size, 34));
        assertEquals(expected, ListAggregates.percentOf(matches, size, Integer.MAX_VALUE));
        assertEquals(bigOracle(matches, size), ListAggregates.percentOf(matches, size, 34));
        assertEquals(bigOracle(matches, size),
                ListAggregates.percentOf(matches, size, Integer.MAX_VALUE));
    }

    @Test
    void percentageDoesNotChangeTheList() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        list.percentage(x -> x == 1, 2);

        assertEquals(asList(1, 2, 3), list);
    }
}
