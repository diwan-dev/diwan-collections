// --- about start ---
// desc: Tests that the aggregates reject a null argument, then a negative scale, before reading.
// outline: AggregatesCheckOrderTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.math.RoundingMode.HALF_UP;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.list.HookedListFixtures.Unreadable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class AggregatesCheckOrderTest {

    private static final int NEGATIVE_SCALE = -1;

    private static void assertNullArgument(String name, Executable call) {
        NullPointerException error = assertThrows(NullPointerException.class, call);

        assertEquals(name, error.getMessage());
    }

    private static void assertScaleTooSmall(String member, Executable call) {
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class, call);

        assertEquals(DiwanCollectionsErrorCode.SCALE_TOO_SMALL, error.errorCode());
        assertEquals(Map.of("scale", NEGATIVE_SCALE), error.context());
        assertEquals("diwan.collections.SCALE_TOO_SMALL: " + member
                + " scale must be at least 0: " + NEGATIVE_SCALE, error.getMessage());
    }

    @Test
    void percentageRejectsANegativeScaleOnAnEmptyListWithoutCallingTheTest() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = EnumerableList.empty();

        assertScaleTooSmall("percentage", () -> list.percentage(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void sumDecimalRejectsANegativeScaleOnAnEmptyListWithoutCallingTheValue() {
        AtomicInteger calls = new AtomicInteger();
        Function<Integer, BigDecimal> value = x -> {
            calls.incrementAndGet();
            return BigDecimal.ONE;
        };
        EnumerableList<Integer> list = EnumerableList.empty();

        assertScaleTooSmall("sumDecimal", () -> list.sumDecimal(value, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void sumDecimalWithAModeRejectsANegativeScaleOnAnEmptyListWithoutCallingTheValue() {
        AtomicInteger calls = new AtomicInteger();
        Function<Integer, BigDecimal> value = x -> {
            calls.incrementAndGet();
            return BigDecimal.ONE;
        };
        EnumerableList<Integer> list = EnumerableList.empty();

        assertScaleTooSmall("sumDecimal",
                () -> list.sumDecimal(value, NEGATIVE_SCALE, HALF_UP));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageChecksTheNullTestBeforeTheScale() {
        EnumerableList<Integer> list = ints(1, 2);

        assertNullArgument("test", () -> list.percentage(null, NEGATIVE_SCALE));
    }

    @Test
    void sumDecimalChecksTheNullValueBeforeTheScale() {
        EnumerableList<Integer> list = ints(1, 2);

        assertNullArgument("value", () -> list.sumDecimal(null, NEGATIVE_SCALE));
    }

    @Test
    void sumDecimalChecksTheNullModeBeforeTheScale() {
        Function<Integer, BigDecimal> value = x -> BigDecimal.ONE;
        EnumerableList<Integer> list = ints(1, 2);

        assertNullArgument("mode", () -> list.sumDecimal(value, NEGATIVE_SCALE, null));
    }

    @Test
    void sumDecimalChecksTheNullValueBeforeTheNullMode() {
        EnumerableList<Integer> list = ints(1, 2);

        assertNullArgument("value", () -> list.sumDecimal(null, NEGATIVE_SCALE, null));
    }

    @Test
    void percentageOnAnUnreadableListChecksTheNullTestWithoutReading() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("test", () -> list.percentage(null, 2));
    }

    @Test
    void percentageDecimalChecksTheNullTestBeforeTheScale() {
        EnumerableList<Integer> list = ints(1, 2);

        assertNullArgument("test", () -> list.percentageDecimal(null, NEGATIVE_SCALE));
    }

    @Test
    void percentageDecimalWithAModeChecksTheNullTestBeforeTheNullModeAndTheScale() {
        EnumerableList<Integer> list = ints(1, 2);

        assertNullArgument("test",
                () -> list.percentageDecimal(null, NEGATIVE_SCALE, null));
    }

    @Test
    void percentageDecimalChecksTheNullModeBeforeTheScale() {
        Predicate<Integer> test = x -> true;
        EnumerableList<Integer> list = ints(1, 2);

        assertNullArgument("mode",
                () -> list.percentageDecimal(test, NEGATIVE_SCALE, null));
    }

    @Test
    void sumRejectsANullValueWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("value", () -> list.sum(null));
    }

    @Test
    void sumDoubleRejectsANullValueWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("value", () -> list.sumDouble(null));
    }

    @Test
    void sumDecimalRejectsANullValueWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("value", () -> list.sumDecimal(null, 2));
    }

    @Test
    void sumDecimalWithAModeRejectsANullValueWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("value", () -> list.sumDecimal(null, 2, HALF_UP));
    }

    @Test
    void sumDecimalWithAModeRejectsANullModeWithoutReadingTheList() {
        Function<Integer, BigDecimal> value = x -> BigDecimal.ONE;
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("mode", () -> list.sumDecimal(value, 2, null));
    }

    @Test
    void avgRejectsANullValueWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("value", () -> list.avg(null));
    }

    @Test
    void medianRejectsANullValueWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("value", () -> list.median(null));
    }

    @Test
    void percentageRejectsANullTestWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("test", () -> list.percentage(null, 2));
    }

    @Test
    void percentageDecimalRejectsANullTestWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("test", () -> list.percentageDecimal(null, 2));
    }

    @Test
    void percentageDecimalWithAModeRejectsANullTestWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("test", () -> list.percentageDecimal(null, 2, HALF_UP));
    }

    @Test
    void percentageDecimalWithAModeRejectsANullModeWithoutReadingTheList() {
        Predicate<Integer> test = x -> true;
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("mode", () -> list.percentageDecimal(test, 2, null));
    }

    @Test
    void minRejectsANullKeyWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("key", () -> list.min((Function<Integer, Integer>) null));
    }

    @Test
    void maxRejectsANullKeyWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("key", () -> list.max((Function<Integer, Integer>) null));
    }

    @Test
    void modeRejectsANullValueWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("value", () -> list.mode((Function<Integer, Integer>) null));
    }

    @Test
    void reduceRejectsANullStepWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("step", () -> list.reduce(0, null));
    }

    @Test
    void everyRejectsANullTestWithoutReadingTheList() {
        EnumerableList<Integer> list = new Unreadable<>();

        assertNullArgument("test", () -> list.every(null));
    }

    @Test
    void percentageRejectsANegativeScaleOnANonEmptyListWithoutCallingTheTest() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = ints(1, 2, 3);

        assertScaleTooSmall("percentage", () -> list.percentage(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageRejectsANegativeScaleOnTheEmptyListConstant() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = EnumerableList.empty();

        assertScaleTooSmall("percentage", () -> list.percentage(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageRejectsANegativeScaleOnAnUnreadableListWithoutReadingIt() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = new Unreadable<>();

        assertScaleTooSmall("percentage", () -> list.percentage(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageDecimalRejectsANegativeScaleOnANonEmptyListWithoutCallingTheTest() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = ints(1, 2, 3);

        assertScaleTooSmall("percentageDecimal", () -> list.percentageDecimal(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageDecimalRejectsANegativeScaleOnTheEmptyListConstant() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = EnumerableList.empty();

        assertScaleTooSmall("percentageDecimal", () -> list.percentageDecimal(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageDecimalRejectsANegativeScaleOnAnUnreadableListWithoutReadingIt() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = new Unreadable<>();

        assertScaleTooSmall("percentageDecimal", () -> list.percentageDecimal(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageDecimalWithAModeRejectsANegativeScaleOnANonEmptyListWithoutCallingTheTest() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = ints(1, 2, 3);

        assertScaleTooSmall("percentageDecimal", () -> list.percentageDecimal(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE, HALF_UP));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageDecimalWithAModeRejectsANegativeScaleOnTheEmptyListConstant() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = EnumerableList.empty();

        assertScaleTooSmall("percentageDecimal", () -> list.percentageDecimal(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE, HALF_UP));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageDecimalWithAModeRejectsANegativeScaleOnAnUnreadableListWithoutReadingIt() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = new Unreadable<>();

        assertScaleTooSmall("percentageDecimal", () -> list.percentageDecimal(x -> {
            calls.incrementAndGet();
            return true;
        }, NEGATIVE_SCALE, HALF_UP));

        assertEquals(0, calls.get());
    }

    @Test
    void sumDecimalRejectsANegativeScaleOnANonEmptyListWithoutCallingTheValue() {
        AtomicInteger calls = new AtomicInteger();
        Function<Integer, BigDecimal> value = x -> {
            calls.incrementAndGet();
            return BigDecimal.ONE;
        };
        EnumerableList<Integer> list = ints(1, 2, 3);

        assertScaleTooSmall("sumDecimal", () -> list.sumDecimal(value, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void sumDecimalRejectsANegativeScaleOnTheEmptyListConstant() {
        AtomicInteger calls = new AtomicInteger();
        Function<Integer, BigDecimal> value = x -> {
            calls.incrementAndGet();
            return BigDecimal.ONE;
        };
        EnumerableList<Integer> list = EnumerableList.empty();

        assertScaleTooSmall("sumDecimal", () -> list.sumDecimal(value, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void sumDecimalRejectsANegativeScaleOnAnUnreadableListWithoutReadingIt() {
        AtomicInteger calls = new AtomicInteger();
        Function<Integer, BigDecimal> value = x -> {
            calls.incrementAndGet();
            return BigDecimal.ONE;
        };
        EnumerableList<Integer> list = new Unreadable<>();

        assertScaleTooSmall("sumDecimal", () -> list.sumDecimal(value, NEGATIVE_SCALE));

        assertEquals(0, calls.get());
    }

    @Test
    void sumDecimalWithAModeRejectsANegativeScaleOnANonEmptyListWithoutCallingTheValue() {
        AtomicInteger calls = new AtomicInteger();
        Function<Integer, BigDecimal> value = x -> {
            calls.incrementAndGet();
            return BigDecimal.ONE;
        };
        EnumerableList<Integer> list = ints(1, 2, 3);

        assertScaleTooSmall("sumDecimal",
                () -> list.sumDecimal(value, NEGATIVE_SCALE, HALF_UP));

        assertEquals(0, calls.get());
    }

    @Test
    void sumDecimalWithAModeRejectsANegativeScaleOnTheEmptyListConstant() {
        AtomicInteger calls = new AtomicInteger();
        Function<Integer, BigDecimal> value = x -> {
            calls.incrementAndGet();
            return BigDecimal.ONE;
        };
        EnumerableList<Integer> list = EnumerableList.empty();

        assertScaleTooSmall("sumDecimal",
                () -> list.sumDecimal(value, NEGATIVE_SCALE, HALF_UP));

        assertEquals(0, calls.get());
    }

    @Test
    void sumDecimalWithAModeRejectsANegativeScaleOnAnUnreadableListWithoutReadingIt() {
        AtomicInteger calls = new AtomicInteger();
        Function<Integer, BigDecimal> value = x -> {
            calls.incrementAndGet();
            return BigDecimal.ONE;
        };
        EnumerableList<Integer> list = new Unreadable<>();

        assertScaleTooSmall("sumDecimal",
                () -> list.sumDecimal(value, NEGATIVE_SCALE, HALF_UP));

        assertEquals(0, calls.get());
    }

    @Test
    void percentageAcceptsScaleZeroOnAnEmptyListAndReturnsEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        OptionalDouble result = list.percentage(x -> true, 0);

        assertTrue(result.isEmpty());
    }

    @Test
    void percentageDecimalAcceptsScaleZeroOnAnEmptyListAndReturnsEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        Optional<BigDecimal> result = list.percentageDecimal(x -> true, 0);

        assertTrue(result.isEmpty());
    }

    @Test
    void percentageDecimalWithAModeAcceptsScaleZeroOnAnEmptyListAndReturnsEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        Optional<BigDecimal> result = list.percentageDecimal(x -> true, 0, HALF_UP);

        assertTrue(result.isEmpty());
    }

    @Test
    void sumDecimalAcceptsScaleZeroOnAnEmptyListAndReturnsZero() {
        EnumerableList<Integer> list = EnumerableList.empty();

        BigDecimal result = list.sumDecimal(x -> BigDecimal.ONE, 0);

        assertEquals(BigDecimal.ZERO, result);
    }

    @Test
    void sumDecimalWithAModeAcceptsScaleZeroOnAnEmptyListAndReturnsZero() {
        EnumerableList<Integer> list = EnumerableList.empty();

        BigDecimal result = list.sumDecimal(x -> BigDecimal.ONE, 0, HALF_UP);

        assertEquals(BigDecimal.ZERO, result);
    }
}
