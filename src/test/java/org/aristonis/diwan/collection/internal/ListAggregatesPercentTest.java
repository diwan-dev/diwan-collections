// --- about start ---
// desc: Tests the percentOf seam of ListAggregates and its scale cap.
// outline: ListAggregatesPercentTest
// --- about end ---
package org.aristonis.diwan.collection.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.junit.jupiter.api.Test;

class ListAggregatesPercentTest {

    private static final int ORACLE_DIGITS = 400;

    private static double bigOracle(long matches, long size) {
        return BigDecimal.valueOf(matches)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(size), ORACLE_DIGITS, RoundingMode.HALF_UP)
                .doubleValue();
    }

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
}
