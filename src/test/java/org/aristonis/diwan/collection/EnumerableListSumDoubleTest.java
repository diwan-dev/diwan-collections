// --- about start ---
// desc: Tests sumDouble(value), the IEEE total of a list of doubles.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListSumDoubleTest {

    private static final double LARGE_DOUBLE = 1e16;
    private static final long FIRST_LONG_ABOVE_TWO_TO_FIFTY_THREE = 9007199254740993L;
    private static final double LONG_ABOVE_TWO_TO_FIFTY_THREE_AS_DOUBLE = 9007199254740992.0;

    @Test
    void sumDoubleAddsDecimalsWithIeeeRounding() {
        double result = HookedListFixtures.doubles(0.1, 0.2).sumDouble(x -> x);

        assertEquals(0.30000000000000004, result);
    }

    @Test
    void sumDoubleAddsWholeAndHalfValuesExactly() {
        double result = HookedListFixtures.doubles(1.5, 2.5).sumDouble(x -> x);

        assertEquals(4.0, result);
    }

    @Test
    void sumDoubleOverflowsToPositiveInfinityWithoutThrowing() {
        double result = HookedListFixtures.doubles(Double.MAX_VALUE, Double.MAX_VALUE)
                .sumDouble(x -> x);

        assertEquals(Double.POSITIVE_INFINITY, result);
    }

    @Test
    void sumDoubleWithNaNElementGivesNaN() {
        double result = HookedListFixtures.doubles(1.0, Double.NaN).sumDouble(x -> x);

        assertTrue(Double.isNaN(result));
    }

    @Test
    void sumDoubleOfLongAboveTwoToFiftyThreeLosesLowDigit() {
        double result = HookedListFixtures.longs(FIRST_LONG_ABOVE_TWO_TO_FIFTY_THREE)
                .sumDouble(x -> x.doubleValue());

        assertEquals(LONG_ABOVE_TWO_TO_FIFTY_THREE_AS_DOUBLE, result);
    }

    @Test
    void sumDoubleOfEmptyListIsZero() {
        double result = HookedListFixtures.doubles().sumDouble(x -> x);

        assertEquals(0.0, result);
    }

    @Test
    void sumDoubleOfNegativeZeroIsPositiveZero() {
        double result = HookedListFixtures.doubles(-0.0).sumDouble(x -> x);

        assertEquals(0.0, result);
    }

    @Test
    void sumDoubleOfOppositeInfinitiesIsNaN() {
        double result = HookedListFixtures.doubles(Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY).sumDouble(x -> x);

        assertTrue(Double.isNaN(result));
    }

    @Test
    void sumDoubleOfOppositeMaxValuesIsZero() {
        double result = HookedListFixtures.doubles(Double.MAX_VALUE, -Double.MAX_VALUE)
                .sumDouble(x -> x);

        assertEquals(0.0, result);
    }

    @Test
    void sumDoubleLosesSmallValueAddedAfterLargeOneInListOrder() {
        double result = HookedListFixtures.doubles(LARGE_DOUBLE, 1.0, -LARGE_DOUBLE)
                .sumDouble(x -> x);

        assertEquals(0.0, result);
    }

    @Test
    void sumDoubleKeepsSmallValueAddedAfterCancellingPairInListOrder() {
        double result = HookedListFixtures.doubles(LARGE_DOUBLE, -LARGE_DOUBLE, 1.0)
                .sumDouble(x -> x);

        assertEquals(1.0, result);
    }

    @Test
    void sumDoubleWidensIntCallbackResults() {
        double result = HookedListFixtures.ints(1, 2, 3).sumDouble(Integer::intValue);

        assertEquals(6.0, result);
    }

    @Test
    void sumDoubleCallsCallbackOncePerElement() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Double> list = HookedListFixtures.doubles(1.0, 2.0, 3.0);

        list.sumDouble(x -> {
            calls.incrementAndGet();
            return x;
        });

        assertEquals(3, calls.get());
    }
}
