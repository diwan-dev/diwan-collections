// --- about start ---
// desc: Tests that an aggregate called from inside another aggregate's callback shares no
//       state with it, so both calls give the result they give alone.
// outline: median inside a median callback, mode and percentage inside a median callback,
//          median and mode inside a percentage test
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.aristonis.diwan.collection.list.HookedListFixtures.doubles;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

class AggregatesReentrancyTest {

    private static final double INNER_MEDIAN = 5.0;
    private static final double OUTER_MEDIAN = 20.0;
    private static final double TOLERANCE = 0.0;

    @Test
    void medianInsideAMedianCallbackLeavesTheOuterMedianRight() {
        EnumerableList<Double> inner = doubles(9.0, 1.0, 5.0);
        EnumerableList<Double> outer = doubles(30.0, 10.0, 20.0);

        OptionalDouble result = outer.median(value -> {
            inner.median(Double::doubleValue);
            return value;
        });

        assertEquals(OUTER_MEDIAN, result.getAsDouble(), TOLERANCE);
    }

    @Test
    void medianInsideAMedianCallbackGivesTheInnerMedianItGivesAlone() {
        EnumerableList<Double> inner = doubles(9.0, 1.0, 5.0);
        EnumerableList<Double> outer = doubles(30.0, 10.0, 20.0);
        List<Double> seen = new ArrayList<>();

        outer.median(value -> {
            seen.add(inner.median(Double::doubleValue).getAsDouble());
            return value;
        });

        assertEquals(asList(INNER_MEDIAN, INNER_MEDIAN, INNER_MEDIAN), seen);
    }

    @Test
    void modeInsideAMedianCallbackGivesItsSingleCallResult() {
        EnumerableList<Integer> inner = ints(1, 2, 2, 3);
        EnumerableList<Double> outer = doubles(30.0, 10.0, 20.0);
        List<EnumerableList<Integer>> seen = new ArrayList<>();

        outer.median(value -> {
            seen.add(inner.mode());
            return value;
        });

        assertEquals(3, seen.size());
        for (EnumerableList<Integer> result : seen) {
            assertEquals(asList(2), result);
        }
    }

    @Test
    void percentageInsideAMedianCallbackGivesItsSingleCallResult() {
        EnumerableList<Integer> inner = ints(1, 2, 3, 4);
        EnumerableList<Double> outer = doubles(30.0, 10.0, 20.0);
        List<Double> seen = new ArrayList<>();

        outer.median(value -> {
            seen.add(inner.percentage(number -> number > 2, 0).getAsDouble());
            return value;
        });

        assertEquals(asList(50.0, 50.0, 50.0), seen);
    }

    @Test
    void medianInsideAMedianCallbackLeavesTheOuterMedianRightForAnEvenCount() {
        EnumerableList<Double> inner = doubles(2.0, 8.0);
        EnumerableList<Double> outer = doubles(40.0, 10.0, 20.0, 30.0);

        OptionalDouble result = outer.median(value -> {
            inner.median(Double::doubleValue);
            return value;
        });

        assertEquals(25.0, result.getAsDouble(), TOLERANCE);
    }

    @Test
    void medianInsideAPercentageTestLeavesThePercentageRight() {
        EnumerableList<Integer> outer = ints(1, 2, 3, 4);
        EnumerableList<Double> inner = doubles(9.0, 1.0, 5.0);

        OptionalDouble result = outer.percentage(number -> {
            inner.median(Double::doubleValue);
            return number > 2;
        }, 0);

        assertEquals(50.0, result.getAsDouble(), TOLERANCE);
    }

    @Test
    void modeInsideAPercentageTestLeavesThePercentageRight() {
        EnumerableList<Integer> outer = ints(1, 2, 3, 4);
        EnumerableList<Integer> inner = ints(7, 7, 8);

        OptionalDouble result = outer.percentage(number -> {
            inner.mode();
            return number > 2;
        }, 0);

        assertEquals(50.0, result.getAsDouble(), TOLERANCE);
    }

    @Test
    void sameListAggregatedInsideItsOwnMedianCallbackGivesTheSameResults() {
        EnumerableList<Double> list = doubles(30.0, 10.0, 20.0);
        List<Double> seen = new ArrayList<>();

        OptionalDouble result = list.median(value -> {
            seen.add(list.median(Double::doubleValue).getAsDouble());
            return value;
        });

        assertEquals(OUTER_MEDIAN, result.getAsDouble(), TOLERANCE);
        assertTrue(seen.stream().allMatch(median -> median == OUTER_MEDIAN));
    }
}
