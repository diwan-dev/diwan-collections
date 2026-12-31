// --- about start ---
// desc: Tests that sum adds longs exactly and throws SUM_OVERFLOW only for a total out of range.
// outline: EnumerableListSumTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.aristonis.diwan.collection.list.HookedListFixtures.longs;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToLongFunction;
import org.junit.jupiter.api.Test;

class EnumerableListSumTest {

    private static final long MAX = Long.MAX_VALUE;
    private static final long MIN = Long.MIN_VALUE;
    private static final String OVERFLOW_MESSAGE =
            "diwan.collections.SUM_OVERFLOW: sum overflows a long";

    private record Item(int foo) {
    }

    private static void assertOverflow(long... values) {
        EnumerableList<Long> list = longs(values);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sum(x -> x));

        assertEquals(DiwanCollectionsErrorCode.SUM_OVERFLOW, error.errorCode());
        assertTrue(error.context().isEmpty());
        assertEquals(OVERFLOW_MESSAGE, error.getMessage());
    }

    @Test
    void sumsTheValuesOfOneToFive() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5);

        long result = list.sum(Integer::longValue);

        assertEquals(15L, result);
    }

    @Test
    void sumsAPropertyOfObjects() {
        EnumerableList<Item> list = EnumerableList.of(asList(new Item(50), new Item(50)));

        long result = list.sum(Item::foo);

        assertEquals(100L, result);
    }

    @Test
    void sumsIntegerElementsWithIdentityCallback() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        long result = list.sum(x -> x);

        assertEquals(6L, result);
    }

    @Test
    void widensAnIntReturningCallback() {
        EnumerableList<Integer> list = ints(10, 20);

        long result = list.sum(x -> x.intValue());

        assertEquals(30L, result);
    }

    @Test
    void emptyListSumsToZero() {
        EnumerableList<Long> list = longs();

        long result = list.sum(x -> x);

        assertEquals(0L, result);
    }

    @Test
    void sumsNegativeValues() {
        EnumerableList<Long> list = longs(-1L, -2L, -3L);

        long result = list.sum(x -> x);

        assertEquals(-6L, result);
    }

    @Test
    void singleMinimumSumsToMinimum() {
        EnumerableList<Long> list = longs(MIN);

        long result = list.sum(x -> x);

        assertEquals(MIN, result);
    }

    @Test
    void minimumPlusMaximumIsMinusOne() {
        EnumerableList<Long> list = longs(MIN, MAX);

        long result = list.sum(x -> x);

        assertEquals(-1L, result);
    }

    @Test
    void maximumPlusMinimumIsMinusOne() {
        EnumerableList<Long> list = longs(MAX, MIN);

        long result = list.sum(x -> x);

        assertEquals(-1L, result);
    }

    @Test
    void threeIntegerMaximumsSumBeyondIntRange() {
        EnumerableList<Integer> list = ints(Integer.MAX_VALUE, Integer.MAX_VALUE,
                Integer.MAX_VALUE);

        long result = list.sum(Integer::longValue);

        assertEquals(6442450941L, result);
    }

    @Test
    void maximumThenOneThenMinusOneReturnsMaximum() {
        EnumerableList<Long> list = longs(MAX, 1L, -1L);

        long result = list.sum(x -> x);

        assertEquals(MAX, result);
    }

    @Test
    void twoMaximumsAndTwoMinimumsSumToMinusTwo() {
        EnumerableList<Long> list = longs(MAX, MAX, MIN, MIN);

        long result = list.sum(x -> x);

        assertEquals(-2L, result);
    }

    @Test
    void runningTotalMayPassBothEndsOfTheLongRange() {
        EnumerableList<Long> list = longs(MIN, MIN, MAX, MAX, MAX, MIN);

        long result = list.sum(x -> x);

        assertEquals(-3L, result);
    }

    @Test
    void sameValuesInTwoOrdersGiveTheSameTotal() {
        EnumerableList<Long> first = longs(MAX, MIN, 7L, -3L);
        EnumerableList<Long> second = longs(-3L, 7L, MIN, MAX);

        long firstResult = first.sum(x -> x);
        long secondResult = second.sum(x -> x);

        assertEquals(firstResult, secondResult);
        assertEquals(3L, firstResult);
    }

    @Test
    void maximumPlusOneOverflows() {
        assertOverflow(MAX, 1L);
    }

    @Test
    void minimumPlusMinusOneOverflows() {
        assertOverflow(MIN, -1L);
    }

    @Test
    void overflowAtTheLastElementIsReported() {
        assertOverflow(1L, 2L, MAX);
    }

    @Test
    void threeMaximumsOverflow() {
        assertOverflow(MAX, MAX, MAX);
    }

    @Test
    void twoMinimumsOverflow() {
        assertOverflow(MIN, MIN);
    }

    @Test
    void callbackRunsOncePerElementBeforeAnOverflowError() {
        EnumerableList<Long> list = longs(1L, 2L, MAX);
        int[] calls = {0};

        assertThrows(DiwanCollectionsException.class, () -> list.sum(x -> {
            calls[0]++;
            return x;
        }));

        assertEquals(3, calls[0]);
    }

    @Test
    void callbackRunsOncePerElementOnANormalSum() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5);
        int[] calls = {0};

        list.sum(x -> {
            calls[0]++;
            return x;
        });

        assertEquals(5, calls[0]);
    }

    @Test
    void sumTakesAToLongFunctionAndHasNoNoArgumentOverload() {
        List<Method> overloads = new ArrayList<>();
        for (Method method : EnumerableList.class.getMethods()) {
            if (method.getName().equals("sum")) {
                overloads.add(method);
            }
        }

        assertEquals(1, overloads.size());
        assertEquals(1, overloads.get(0).getParameterCount());
        assertEquals(ToLongFunction.class, overloads.get(0).getParameterTypes()[0]);
    }
}
