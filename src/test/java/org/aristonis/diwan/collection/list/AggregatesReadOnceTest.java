// --- about start ---
// desc: Tests that the aggregates read a one-shot list once and ignore its size and index
//       lookups, so the result comes from the elements the iterator yields.
// outline: OneShot and SizeLiar fixtures, one iterator pass per declaration, results from
//          the iterated elements and not from size()
// --- about end ---
package org.aristonis.diwan.collection.list;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

class AggregatesReadOnceTest {

    private static final int SIZE_LIAR_REPORTED_SIZE = 3;

    private static OneShot oneShot() {
        return new OneShot(asList(1, 2, 3, 4, 5));
    }

    private static SizeLiar sizeLiar() {
        return new SizeLiar();
    }

    private static final class OneShot extends AbstractEnumerableList<Integer> {
        private final List<Integer> items;
        private int iteratorCalls;

        OneShot(List<Integer> items) {
            this.items = new ArrayList<>(items);
        }

        int iteratorCalls() {
            return iteratorCalls;
        }

        @Override
        public Iterator<Integer> iterator() {
            iteratorCalls++;
            if (iteratorCalls > 1) {
                throw new IllegalStateException("iterator() called twice");
            }
            return items.iterator();
        }

        @Override
        public Integer get(int index) {
            throw new AssertionError("get must not be called");
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    private static final class SizeLiar extends AbstractEnumerableList<Integer> {

        @Override
        public Iterator<Integer> iterator() {
            return asList(1, 2, 3, 4, 5).iterator();
        }

        @Override
        public Integer get(int index) {
            throw new AssertionError("get must not be called");
        }

        @Override
        public int size() {
            return SIZE_LIAR_REPORTED_SIZE;
        }
    }

    @Test
    void sumReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(15L, list.sum(x -> x));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void sumUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(15L, list.sum(x -> x));
    }

    @Test
    void sumDoubleReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(15.0, list.sumDouble(x -> x));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void sumDoubleUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(15.0, list.sumDouble(x -> x));
    }

    @Test
    void sumDecimalWithScaleReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(new BigDecimal("15"),
                list.sumDecimal(x -> BigDecimal.valueOf(x), 0));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void sumDecimalWithScaleUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(new BigDecimal("15"),
                list.sumDecimal(x -> BigDecimal.valueOf(x), 0));
    }

    @Test
    void sumDecimalWithScaleAndRoundingReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(new BigDecimal("15"),
                list.sumDecimal(x -> BigDecimal.valueOf(x), 0, RoundingMode.HALF_UP));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void sumDecimalWithScaleAndRoundingUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(new BigDecimal("15"),
                list.sumDecimal(x -> BigDecimal.valueOf(x), 0, RoundingMode.HALF_UP));
    }

    @Test
    void avgReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(OptionalDouble.of(3.0), list.avg(x -> x));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void avgUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(OptionalDouble.of(3.0), list.avg(x -> x));
    }

    @Test
    void medianReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(OptionalDouble.of(3.0), list.median(x -> x));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void medianUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(OptionalDouble.of(3.0), list.median(x -> x));
    }

    @Test
    void minReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(Optional.of(1), list.min(x -> x));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void minUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(Optional.of(1), list.min(x -> x));
    }

    @Test
    void maxReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(Optional.of(5), list.max(x -> x));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void maxUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(Optional.of(5), list.max(x -> x));
    }

    @Test
    void modeReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(asList(1, 2, 3, 4, 5), list.mode());

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void modeUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(asList(1, 2, 3, 4, 5), list.mode());
    }

    @Test
    void modeWithKeyReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(asList(1, 2, 3, 4, 5), list.mode(x -> x));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void modeWithKeyUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(asList(1, 2, 3, 4, 5), list.mode(x -> x));
    }

    @Test
    void percentageReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(OptionalDouble.of(60.0), list.percentage(x -> x > 2, 0));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void percentageUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(OptionalDouble.of(60.0), list.percentage(x -> x > 2, 0));
    }

    @Test
    void percentageDecimalWithScaleReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(Optional.of(new BigDecimal("60")),
                list.percentageDecimal(x -> x > 2, 0));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void percentageDecimalWithScaleUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(Optional.of(new BigDecimal("60")),
                list.percentageDecimal(x -> x > 2, 0));
    }

    @Test
    void percentageDecimalWithScaleAndRoundingReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(Optional.of(new BigDecimal("60")),
                list.percentageDecimal(x -> x > 2, 0, RoundingMode.HALF_UP));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void percentageDecimalWithScaleAndRoundingUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(Optional.of(new BigDecimal("60")),
                list.percentageDecimal(x -> x > 2, 0, RoundingMode.HALF_UP));
    }

    @Test
    void reduceReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertEquals(15, list.reduce(0, (carry, x) -> carry + x));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void reduceUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertEquals(15, list.reduce(0, (carry, x) -> carry + x));
    }

    @Test
    void everyReadsAOneShotListOnce() {
        OneShot list = oneShot();

        assertTrue(list.every(x -> x > 0));

        assertEquals(1, list.iteratorCalls());
    }

    @Test
    void everyUsesTheIteratedElementsWhenSizeDisagrees() {
        SizeLiar list = sizeLiar();

        assertTrue(list.every(x -> x > 0));
    }
}
