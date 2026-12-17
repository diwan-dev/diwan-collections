// --- about start ---
// desc: Tests median(value): the middle value, the overflow-safe mean of two middle values,
//       infinities, NaN order, empty input and larger unsorted lists.
// outline: odd and even counts, overflow, infinities, NaN, sign of zero, subnormals,
//          callback count, input unchanged, sorted oracle
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.doubles;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalDouble;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class EnumerableListMedianTest {

    private static final int PRIME_STEP = 7919;

    private record Item(int foo) {}

    private static double medianOf(double... values) {
        return doubles(values).median(x -> x).getAsDouble();
    }

    private static boolean isCoprime(int a, int b) {
        return b == 0 ? a == 1 : isCoprime(b, a % b);
    }

    private static double[] permutation(int n) {
        double[] values = new double[n];
        for (int i = 0; i < n; i++) {
            values[i] = (double) ((i * PRIME_STEP) % n);
        }
        return values;
    }

    private static double oracleMedian(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        int n = sorted.length;
        return n % 2 == 1 ? sorted[n / 2] : (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0;
    }

    private static void assertOracle(int n) {
        assertTrue(isCoprime(PRIME_STEP, n), "n must be coprime with the step");
        double[] values = permutation(n);
        double[] sortedCheck = values.clone();
        Arrays.sort(sortedCheck);
        for (int i = 0; i < n; i++) {
            assertEquals((double) i, sortedCheck[i], "list must be a permutation of 0..n-1");
        }

        double result = medianOf(values);

        assertEquals(oracleMedian(values), result);
    }

    // middle and mean

    @Test
    void medianOfFourWithRepeatedMiddleIsTwo() {
        assertEquals(OptionalDouble.of(2.0), doubles(1, 2, 2, 4).median(x -> x));
    }

    @Test
    void medianOfObjectsReadsTheValueFunction() {
        EnumerableList<Item> items =
                EnumerableList.of(asList(new Item(1), new Item(2), new Item(2), new Item(4)));

        assertEquals(OptionalDouble.of(2.0), items.median(Item::foo));
    }

    @Test
    void medianOfTwoAveragesThem() {
        assertEquals(1.5, medianOf(0, 3));
    }

    @Test
    void medianOfUnsortedThreePicksTheMiddle() {
        assertEquals(3.0, medianOf(0, 5, 3));
    }

    @Test
    void medianOfUnsortedOddListIsTheSortedMiddle() {
        assertEquals(2.0, medianOf(3, 1, 2));
    }

    @Test
    void medianOfFourDistinctValuesAveragesTheMiddlePair() {
        assertEquals(2.5, medianOf(1, 2, 3, 4));
    }

    @Test
    void medianOfOneElementIsThatElement() {
        assertEquals(7.0, medianOf(7));
    }

    @Test
    void medianOfTwoEqualOnesIsOne() {
        assertEquals(1.0, medianOf(1.0, 1.0));
    }

    @Test
    void medianOfNegativeAndPositiveAveragesThem() {
        assertEquals(1.0, medianOf(-1.0, 3.0));
    }

    @Test
    void medianOfIntsWidensThroughTheFunction() {
        assertEquals(OptionalDouble.of(2.0), ints(3, 1, 2).median(x -> x));
    }

    @Test
    void medianOfEmptyListIsEmpty() {
        assertEquals(OptionalDouble.empty(), doubles().median(x -> x));
    }

    // overflow

    @Test
    void medianOfTwoMaxValuesIsMaxValueNotInfinity() {
        assertEquals(Double.MAX_VALUE, medianOf(Double.MAX_VALUE, Double.MAX_VALUE));
    }

    @Test
    void medianOfMinusMaxAndMaxIsZeroNotInfinity() {
        assertEquals(0.0, medianOf(-Double.MAX_VALUE, Double.MAX_VALUE));
    }

    @Test
    void medianOfMaxAndHalfMaxStaysFinite() {
        double result = medianOf(Double.MAX_VALUE, Double.MAX_VALUE / 2);

        assertTrue(Double.isFinite(result));
        assertTrue(result > Double.MAX_VALUE / 2 && result < Double.MAX_VALUE);
    }

    @Test
    void medianOfSubnormalsKeepsTheExactMean() {
        assertEquals(2 * Double.MIN_VALUE, medianOf(Double.MIN_VALUE, 3 * Double.MIN_VALUE));
    }

    // infinities

    @Test
    void medianOfTwoPositiveInfinitiesIsPositiveInfinity() {
        assertEquals(Double.POSITIVE_INFINITY,
                medianOf(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY));
    }

    @Test
    void medianOfTwoNegativeInfinitiesIsNegativeInfinity() {
        assertEquals(Double.NEGATIVE_INFINITY,
                medianOf(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY));
    }

    @Test
    void medianOfOpposedInfinitiesIsNaN() {
        assertTrue(Double.isNaN(medianOf(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY)));
    }

    @Test
    void medianOfNegativeInfinityAndFiniteIsNegativeInfinity() {
        assertEquals(Double.NEGATIVE_INFINITY, medianOf(Double.NEGATIVE_INFINITY, -5.0));
    }

    @Test
    void medianOfNegativeInfinityAndLargeNegativeIsNegativeInfinity() {
        assertEquals(Double.NEGATIVE_INFINITY, medianOf(Double.NEGATIVE_INFINITY, -1e300));
    }

    @Test
    void medianOfFiniteAndPositiveInfinityIsPositiveInfinity() {
        assertEquals(Double.POSITIVE_INFINITY, medianOf(5.0, Double.POSITIVE_INFINITY));
    }

    // zero sign and NaN order

    @Test
    void medianOfNegativeZeroAndZeroIsZero() {
        assertEquals(OptionalDouble.of(0.0), doubles(-0.0, 0.0).median(x -> x));
    }

    @Test
    void medianOfOneAndNaNIsNaNBecauseNaNSortsLast() {
        assertTrue(Double.isNaN(medianOf(1.0, Double.NaN)));
    }

    @Test
    void medianOfOneTwoNaNIsTwo() {
        assertEquals(2.0, medianOf(1.0, 2.0, Double.NaN));
    }

    @Test
    void medianOfOneTwoThreeNaNAveragesTwoAndThree() {
        assertEquals(2.5, medianOf(1.0, 2.0, 3.0, Double.NaN));
    }

    // callback count and input

    @Test
    void medianCallsTheFunctionOncePerElement() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Double> list = doubles(4, 1, 3, 2, 5);

        list.median(x -> {
            calls.incrementAndGet();
            return x;
        });

        assertEquals(5, calls.get());
    }

    @Test
    void medianLeavesTheInputListUnchanged() {
        EnumerableList<Double> list = doubles(4, 1, 3, 2);

        list.median(x -> x);

        assertEquals(asList(4.0, 1.0, 3.0, 2.0), list);
    }

    // larger unsorted lists against a sorted oracle

    @Test
    void medianOfSixteenUnsortedMatchesTheSortedOracle() {
        assertOracle(16);
    }

    @Test
    void medianOfSeventeenUnsortedMatchesTheSortedOracle() {
        assertOracle(17);
    }

    @Test
    void medianOfThirtyTwoUnsortedMatchesTheSortedOracle() {
        assertOracle(32);
    }

    @Test
    void medianOfThirtyThreeUnsortedMatchesTheSortedOracle() {
        assertOracle(33);
    }

    @Test
    void medianOfHundredUnsortedMatchesTheSortedOracle() {
        assertOracle(100);
    }

    @Test
    void medianOfHundredOneUnsortedMatchesTheSortedOracle() {
        assertOracle(101);
    }

    @Test
    void medianOfLargeListLeavesTheInputUnchanged() {
        double[] values = permutation(33);
        List<Double> before = EnumerableList.of(Arrays.stream(values).boxed().toList());
        EnumerableList<Double> list = doubles(values);

        list.median(x -> x);

        assertEquals(before, list);
    }
}
