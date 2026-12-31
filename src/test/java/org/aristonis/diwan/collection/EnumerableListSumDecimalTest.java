// --- about start ---
// desc: Tests both sumDecimal overloads: exact sum, one rounding, modes and errors.
// outline: sum and rounding, rounding modes, UNNECESSARY, null callback result, negative scale
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.decimals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class EnumerableListSumDecimalTest {

    private static final String NULL_MESSAGE =
            "diwan.collections.NULL_CALLBACK_RESULT: sumDecimal value returned null";

    private static Function<BigDecimal, BigDecimal> counted(AtomicInteger calls) {
        return x -> {
            calls.incrementAndGet();
            return x;
        };
    }

    private static void assertNullResult(DiwanCollectionsException error) {
        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "sumDecimal", "argument", "value"), error.context());
        assertEquals(
                asList("member", "argument"), new ArrayList<>(error.context().keySet()));
        assertEquals(NULL_MESSAGE, error.getMessage());
    }

    private static void assertScaleError(DiwanCollectionsException error, int scale) {
        assertEquals(DiwanCollectionsErrorCode.SCALE_TOO_SMALL, error.errorCode());
        assertEquals(Map.of("scale", scale), error.context());
        assertEquals(
                "diwan.collections.SCALE_TOO_SMALL: sumDecimal scale must be at least 0: "
                        + scale,
                error.getMessage());
    }

    @Test
    void sumsExactlyBeforeRounding() {
        EnumerableList<BigDecimal> values = decimals("0.125", "0.125");

        BigDecimal result = values.sumDecimal(x -> x, 2);

        assertEquals(new BigDecimal("0.25"), result);
    }

    @Test
    void roundsHalfUpByDefault() {
        EnumerableList<BigDecimal> values = decimals("0.025");

        BigDecimal result = values.sumDecimal(x -> x, 2);

        assertEquals(new BigDecimal("0.03"), result);
    }

    @Test
    void honoursHalfUp() {
        EnumerableList<BigDecimal> values = decimals("0.025");

        BigDecimal result = values.sumDecimal(x -> x, 2, RoundingMode.HALF_UP);

        assertEquals(new BigDecimal("0.03"), result);
    }

    @Test
    void honoursHalfEven() {
        EnumerableList<BigDecimal> values = decimals("0.025");

        BigDecimal result = values.sumDecimal(x -> x, 2, RoundingMode.HALF_EVEN);

        assertEquals(new BigDecimal("0.02"), result);
    }

    @Test
    void honoursDown() {
        EnumerableList<BigDecimal> values = decimals("0.025");

        BigDecimal result = values.sumDecimal(x -> x, 2, RoundingMode.DOWN);

        assertEquals(new BigDecimal("0.02"), result);
    }

    @Test
    void resultHasTheRequestedScale() {
        EnumerableList<BigDecimal> values = decimals("1.1", "2.2", "3.3");

        BigDecimal result = values.sumDecimal(x -> x, 1);

        assertEquals(new BigDecimal("6.6"), result);
        assertEquals(1, result.scale());
    }

    @Test
    void twoArgumentFormEqualsHalfUp() {
        EnumerableList<BigDecimal> values = decimals("0.005", "1.115", "2.5");

        BigDecimal twoArguments = values.sumDecimal(x -> x, 2);
        BigDecimal threeArguments = values.sumDecimal(x -> x, 2, RoundingMode.HALF_UP);

        assertEquals(threeArguments, twoArguments);
    }

    @Test
    void callsTheCallbackOncePerElement() {
        EnumerableList<BigDecimal> values = decimals("1", "2", "3", "4");
        AtomicInteger calls = new AtomicInteger();

        values.sumDecimal(counted(calls), 2);

        assertEquals(4, calls.get());
    }

    @Test
    void callsTheCallbackOncePerElementWithAMode() {
        EnumerableList<BigDecimal> values = decimals("1", "2", "3");
        AtomicInteger calls = new AtomicInteger();

        values.sumDecimal(counted(calls), 2, RoundingMode.DOWN);

        assertEquals(3, calls.get());
    }

    @Test
    void sumsElementsWithDifferentScales() {
        EnumerableList<BigDecimal> values = decimals("1.5", "2.25", "3");

        BigDecimal result = values.sumDecimal(x -> x, 2);

        assertEquals(new BigDecimal("6.75"), result);
    }

    @Test
    void roundsNegativeTotalHalfUpAwayFromZero() {
        EnumerableList<BigDecimal> values = decimals("-0.025");

        BigDecimal result = values.sumDecimal(x -> x, 2, RoundingMode.HALF_UP);

        assertEquals(new BigDecimal("-0.03"), result);
    }

    @Test
    void acceptsScaleZeroAndRoundsTheTotalOnce() {
        EnumerableList<BigDecimal> values = decimals("1.4", "1.4");

        BigDecimal result = values.sumDecimal(x -> x, 0, RoundingMode.HALF_UP);

        assertEquals(new BigDecimal("3"), result);
        assertEquals(0, result.scale());
    }

    @Test
    void roundsOnceNotPerElement() {
        EnumerableList<BigDecimal> values = decimals("0.125", "0.125");

        BigDecimal result = values.sumDecimal(x -> x, 2, RoundingMode.HALF_UP);

        assertEquals(new BigDecimal("0.25"), result);
    }

    @Test
    void matchesTheJdkForEveryRoundingMode() {
        BigDecimal element = new BigDecimal("0.025");
        EnumerableList<BigDecimal> values = decimals("0.025");

        for (RoundingMode mode : asList(
                RoundingMode.UP, RoundingMode.DOWN, RoundingMode.CEILING, RoundingMode.FLOOR,
                RoundingMode.HALF_UP, RoundingMode.HALF_DOWN, RoundingMode.HALF_EVEN)) {
            BigDecimal result = values.sumDecimal(x -> x, 2, mode);

            assertEquals(element.setScale(2, mode), result, mode.name());
        }
    }

    @Test
    void doesNotCapALargeScale() {
        EnumerableList<BigDecimal> values = decimals("1.25");

        BigDecimal result = values.sumDecimal(x -> x, 1000);

        assertEquals(1000, result.scale());
    }

    @Test
    void unnecessaryReturnsAnExactTotal() {
        EnumerableList<BigDecimal> values = decimals("1.25", "2.50");

        BigDecimal result = values.sumDecimal(x -> x, 2, RoundingMode.UNNECESSARY);

        assertEquals(new BigDecimal("3.75"), result);
    }

    @Test
    void unnecessaryThrowsTheJdkExceptionWhenRoundingIsNeeded() {
        EnumerableList<BigDecimal> values = decimals("1.255");

        assertThrows(
                ArithmeticException.class,
                () -> values.sumDecimal(x -> x, 2, RoundingMode.UNNECESSARY));
    }

    @Test
    void unnecessaryOnAnEmptyListReturnsZeroAtTheScale() {
        EnumerableList<BigDecimal> values = decimals();

        BigDecimal result = values.sumDecimal(x -> x, 2, RoundingMode.UNNECESSARY);

        assertEquals(new BigDecimal("0.00"), result);
        assertEquals(2, result.scale());
    }

    @Test
    void emptyListReturnsZeroAtTheScale() {
        EnumerableList<BigDecimal> values = decimals();

        BigDecimal result = values.sumDecimal(x -> x, 3);

        assertEquals(new BigDecimal("0.000"), result);
    }

    @Test
    void nullCallbackResultThrowsInTheTwoArgumentForm() {
        EnumerableList<BigDecimal> values = decimals("1", null);

        DiwanCollectionsException error = assertThrows(
                DiwanCollectionsException.class, () -> values.sumDecimal(x -> x, 2));

        assertNullResult(error);
    }

    @Test
    void nullCallbackResultThrowsInTheThreeArgumentForm() {
        EnumerableList<BigDecimal> values = decimals("1", null);

        DiwanCollectionsException error = assertThrows(
                DiwanCollectionsException.class,
                () -> values.sumDecimal(x -> x, 2, RoundingMode.HALF_UP));

        assertNullResult(error);
    }

    @Test
    void callbackIsNotCalledAfterANullResult() {
        EnumerableList<BigDecimal> values = decimals("1", null, "3");
        AtomicInteger calls = new AtomicInteger();

        assertThrows(
                DiwanCollectionsException.class,
                () -> values.sumDecimal(counted(calls), 2));

        assertEquals(2, calls.get());
    }

    @Test
    void callbackIsNotCalledAfterANullResultWithAMode() {
        EnumerableList<BigDecimal> values = decimals("1", null, "3");
        AtomicInteger calls = new AtomicInteger();

        assertThrows(
                DiwanCollectionsException.class,
                () -> values.sumDecimal(counted(calls), 2, RoundingMode.DOWN));

        assertEquals(2, calls.get());
    }

    @Test
    void negativeScaleThrowsInTheTwoArgumentForm() {
        EnumerableList<BigDecimal> values = decimals("1", "2");

        DiwanCollectionsException error = assertThrows(
                DiwanCollectionsException.class, () -> values.sumDecimal(x -> x, -1));

        assertScaleError(error, -1);
    }

    @Test
    void negativeScaleThrowsInTheThreeArgumentForm() {
        EnumerableList<BigDecimal> values = decimals("1", "2");

        DiwanCollectionsException error = assertThrows(
                DiwanCollectionsException.class,
                () -> values.sumDecimal(x -> x, -1, RoundingMode.HALF_UP));

        assertScaleError(error, -1);
    }

    @Test
    void minimumIntegerScaleNamesTheValueInTheMessage() {
        EnumerableList<BigDecimal> values = decimals("1");

        DiwanCollectionsException error = assertThrows(
                DiwanCollectionsException.class,
                () -> values.sumDecimal(x -> x, Integer.MIN_VALUE));

        assertScaleError(error, Integer.MIN_VALUE);
        assertEquals(
                "diwan.collections.SCALE_TOO_SMALL: sumDecimal scale must be at least 0: "
                        + "-2147483648",
                error.getMessage());
    }

    @Test
    void negativeScaleThrowsBeforeTheWalk() {
        EnumerableList<BigDecimal> values = decimals("1", "2");
        AtomicInteger calls = new AtomicInteger();

        assertThrows(
                DiwanCollectionsException.class,
                () -> values.sumDecimal(counted(calls), -1));

        assertEquals(0, calls.get());
    }

    @Test
    void negativeScaleThrowsBeforeTheWalkWithAMode() {
        EnumerableList<BigDecimal> values = decimals("1", "2");
        AtomicInteger calls = new AtomicInteger();

        assertThrows(
                DiwanCollectionsException.class,
                () -> values.sumDecimal(counted(calls), -1, RoundingMode.HALF_UP));

        assertEquals(0, calls.get());
    }
}
