// --- about start ---
// desc: Tests avg(value), the double mean of a list or an empty OptionalDouble.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.OptionalDouble;
import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListAvgTest {

    private static final class Priced {

        private final String name;
        private final int amount;

        Priced(String name, int amount) {
            this.name = name;
            this.amount = amount;
        }
    }

    @Test
    void avgOfOneToFiveIsTheDoubleMeanThree() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3, 4, 5);

        OptionalDouble result = list.avg(x -> x);

        assertEquals(OptionalDouble.of(3.0), result);
    }

    @Test
    void avgOfOneAndTwoKeepsTheFraction() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2);

        OptionalDouble result = list.avg(x -> x);

        assertEquals(OptionalDouble.of(1.5), result);
    }

    @Test
    void avgOfFourAndTwoIsAWholeDouble() {
        EnumerableList<Integer> list = HookedListFixtures.ints(4, 2);

        OptionalDouble result = list.avg(x -> x);

        assertEquals(OptionalDouble.of(3.0), result);
    }

    @Test
    void avgOfASingleZeroIsZeroNotEmpty() {
        EnumerableList<Integer> list = HookedListFixtures.ints(0);

        OptionalDouble result = list.avg(x -> x);

        assertEquals(OptionalDouble.of(0.0), result);
    }

    @Test
    void avgReadsTheValueFromEachObject() {
        EnumerableList<Priced> list = EnumerableList.of(
                asList(new Priced("foo", 10), new Priced("bar", 20)));

        OptionalDouble result = list.avg(item -> item.amount);

        assertEquals(OptionalDouble.of(15.0), result);
    }

    @Test
    void avgOfAnEmptyListIsEmpty() {
        EnumerableList<Integer> list = HookedListFixtures.ints();

        OptionalDouble result = list.avg(x -> x);

        assertEquals(OptionalDouble.empty(), result);
    }

    @Test
    void avgOfTwoMaxIntegerValuesDoesNotOverflow() {
        EnumerableList<Integer> list =
                HookedListFixtures.ints(Integer.MAX_VALUE, Integer.MAX_VALUE);

        OptionalDouble result = list.avg(x -> x);

        assertEquals(OptionalDouble.of(2147483647.0), result);
    }

    @Test
    void avgLosesTheLastDigitOfLongsAboveTwoToTheFiftyThree() {
        EnumerableList<Long> list = HookedListFixtures.longs(9007199254740993L, 9007199254740993L);

        OptionalDouble result = list.avg(x -> x);

        assertEquals(OptionalDouble.of(9007199254740992.0), result);
    }

    @Test
    void avgWithAnInfinityValueIsInfinity() {
        EnumerableList<Double> list = HookedListFixtures.doubles(Double.POSITIVE_INFINITY, 1.0);

        OptionalDouble result = list.avg(x -> x);

        assertEquals(OptionalDouble.of(Double.POSITIVE_INFINITY), result);
    }

    @Test
    void avgCallsTheCallbackOncePerElement() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3);
        AtomicInteger calls = new AtomicInteger();

        list.avg(x -> {
            calls.incrementAndGet();
            return x;
        });

        assertEquals(3, calls.get());
    }
}
