// --- about start ---
// desc: Tests the empty-list answer of every aggregate member and that no callback runs.
// outline: AggregatesEmptyListTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.Optional;
import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

class AggregatesEmptyListTest {

    @Test
    void sumOfEmptyListIsZeroAndCallsNothing() {
        EnumerableList<Long> list = EnumerableList.empty();
        int[] calls = {0};

        long result = list.sum(x -> {
            calls[0]++;
            return x;
        });

        assertEquals(0L, result);
        assertEquals(0, calls[0]);
    }

    @Test
    void sumDoubleOfEmptyListIsZeroAndCallsNothing() {
        EnumerableList<Double> list = EnumerableList.empty();
        int[] calls = {0};

        double result = list.sumDouble(x -> {
            calls[0]++;
            return x;
        });

        assertEquals(0.0, result);
        assertEquals(0, calls[0]);
    }

    @Test
    void sumDecimalWithScaleOfEmptyListIsZeroWithThatScaleAndCallsNothing() {
        EnumerableList<BigDecimal> list = EnumerableList.empty();
        int[] calls = {0};

        BigDecimal result = list.sumDecimal(x -> {
            calls[0]++;
            return x;
        }, 2);

        assertEquals(0, result.compareTo(BigDecimal.ZERO));
        assertEquals(2, result.scale());
        assertEquals("0.00", result.toString());
        assertEquals(0, calls[0]);
    }

    @Test
    void sumDecimalWithRoundingModeOfEmptyListIsZeroWithThatScaleAndCallsNothing() {
        EnumerableList<BigDecimal> list = EnumerableList.empty();
        int[] calls = {0};

        BigDecimal result = list.sumDecimal(x -> {
            calls[0]++;
            return x;
        }, 2, RoundingMode.HALF_EVEN);

        assertEquals("0.00", result.toString());
        assertEquals(2, result.scale());
        assertEquals(0, calls[0]);
    }

    @Test
    void sumDecimalWithScaleZeroOfEmptyListHasScaleZero() {
        EnumerableList<BigDecimal> list = EnumerableList.empty();

        BigDecimal result = list.sumDecimal(x -> x, 0);

        assertEquals(0, result.scale());
        assertEquals("0", result.toString());
    }

    @Test
    void avgOfEmptyListIsEmptyAndCallsNothing() {
        EnumerableList<Double> list = EnumerableList.empty();
        int[] calls = {0};

        OptionalDouble result = list.avg(x -> {
            calls[0]++;
            return x;
        });

        assertTrue(result.isEmpty());
        assertEquals(0, calls[0]);
    }

    @Test
    void medianOfEmptyListIsEmptyAndCallsNothing() {
        EnumerableList<Double> list = EnumerableList.empty();
        int[] calls = {0};

        OptionalDouble result = list.median(x -> {
            calls[0]++;
            return x;
        });

        assertTrue(result.isEmpty());
        assertEquals(0, calls[0]);
    }

    @Test
    void minOfEmptyListIsEmptyAndCallsNothing() {
        EnumerableList<Integer> list = EnumerableList.empty();
        int[] calls = {0};

        Optional<Integer> result = list.min(x -> {
            calls[0]++;
            return x;
        });

        assertTrue(result.isEmpty());
        assertEquals(0, calls[0]);
    }

    @Test
    void maxOfEmptyListIsEmptyAndCallsNothing() {
        EnumerableList<Integer> list = EnumerableList.empty();
        int[] calls = {0};

        Optional<Integer> result = list.max(x -> {
            calls[0]++;
            return x;
        });

        assertTrue(result.isEmpty());
        assertEquals(0, calls[0]);
    }

    @Test
    void modeOfEmptyListIsEmptyList() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<Integer> result = list.mode();

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void modeWithValueOfEmptyListIsEmptyListAndCallsNothing() {
        EnumerableList<Integer> list = EnumerableList.empty();
        int[] calls = {0};

        EnumerableList<Integer> result = list.mode(x -> {
            calls[0]++;
            return x;
        });

        assertEquals(Collections.emptyList(), result);
        assertEquals(0, calls[0]);
    }

    @Test
    void percentageOfEmptyListIsEmptyAndCallsNothing() {
        EnumerableList<Integer> list = EnumerableList.empty();
        int[] calls = {0};

        OptionalDouble result = list.percentage(x -> {
            calls[0]++;
            return true;
        }, 2);

        assertTrue(result.isEmpty());
        assertEquals(0, calls[0]);
    }

    @Test
    void percentageWithNegativeScaleStillFailsOnEmptyList() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.percentage(x -> true, -1));

        assertEquals(DiwanCollectionsErrorCode.SCALE_TOO_SMALL, error.errorCode());
    }

    @Test
    void percentageDecimalOfEmptyListIsEmptyAndCallsNothing() {
        EnumerableList<Integer> list = EnumerableList.empty();
        int[] calls = {0};

        Optional<BigDecimal> result = list.percentageDecimal(x -> {
            calls[0]++;
            return true;
        }, 2);

        assertTrue(result.isEmpty());
        assertEquals(0, calls[0]);
    }

    @Test
    void percentageDecimalWithRoundingModeOfEmptyListIsEmptyAndCallsNothing() {
        EnumerableList<Integer> list = EnumerableList.empty();
        int[] calls = {0};

        Optional<BigDecimal> result = list.percentageDecimal(x -> {
            calls[0]++;
            return true;
        }, 2, RoundingMode.HALF_UP);

        assertTrue(result.isEmpty());
        assertEquals(0, calls[0]);
    }

    @Test
    void reduceOfEmptyListReturnsInitialValueAndCallsNothing() {
        EnumerableList<Integer> list = EnumerableList.empty();
        int[] calls = {0};

        int result = list.reduce(7, (carry, x) -> {
            calls[0]++;
            return carry + x;
        });

        assertEquals(7, result);
        assertEquals(0, calls[0]);
    }

    @Test
    void everyOfEmptyListIsTrueAndCallsNothing() {
        EnumerableList<Integer> list = EnumerableList.empty();
        int[] calls = {0};

        boolean result = list.every(x -> {
            calls[0]++;
            return false;
        });

        assertTrue(result);
        assertEquals(0, calls[0]);
    }

    @Test
    void noMemberReturnsNullForEmptyList() {
        EnumerableList<Integer> list = EnumerableList.empty();

        assertNotNull(list.avg(x -> x));
        assertNotNull(list.median(x -> x));
        assertNotNull(list.percentage(x -> true, 2));
        assertNotNull(list.min(x -> x));
        assertNotNull(list.max(x -> x));
        assertNotNull(list.percentageDecimal(x -> true, 2));
        assertNotNull(list.percentageDecimal(x -> true, 2, RoundingMode.HALF_UP));
        assertNotNull(list.mode());
        assertNotNull(list.mode(x -> x));
        assertNotNull(list.sumDecimal(x -> BigDecimal.ONE, 2));
        assertNotNull(list.sumDecimal(x -> BigDecimal.ONE, 2, RoundingMode.HALF_UP));
        assertEquals(asList(), list.mode());
        assertEquals(asList(), list.mode(x -> x));
    }
}
