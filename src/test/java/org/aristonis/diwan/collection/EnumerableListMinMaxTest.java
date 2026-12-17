// --- about start ---
// desc: Tests min(key) and max(key): the key result, null keys, Double ordering and ties.
// outline: min, max, null keys, Double keys, other key types, ties, callback, key errors
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.doubles;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EnumerableListMinMaxTest {

    private record Item(String name, int rank) {
    }

    private record Foo(int foo) {
    }

    private static class Base implements Comparable<Base> {
        private final int value;

        Base(int value) {
            this.value = value;
        }

        @Override
        public int compareTo(Base other) {
            return Integer.compare(value, other.value);
        }
    }

    private static final class Derived extends Base {
        Derived(int value) {
            super(value);
        }
    }

    private static final class Version implements Comparable<Version> {
        private final int major;
        private final String label;

        Version(int major, String label) {
            this.major = major;
            this.label = label;
        }

        @Override
        public int compareTo(Version other) {
            return Integer.compare(major, other.major);
        }

        @Override
        public String toString() {
            return major + label;
        }
    }

    private static EnumerableList<Integer> make(Integer... values) {
        return EnumerableList.of(asList(values));
    }

    // min

    @Test
    void minReturnsTheSmallestKey() {
        assertEquals(Optional.of(1), make(3, 1, 2).min(x -> x));
    }

    @Test
    void minReturnsTheKeyAndNotTheElement() {
        EnumerableList<Foo> list = EnumerableList.of(asList(new Foo(10), new Foo(20)));

        assertEquals(Optional.of(10), list.min(Foo::foo));
    }

    @Test
    void minReturnsTheRankOfAnItemAndNotTheItem() {
        EnumerableList<Item> list =
                EnumerableList.of(asList(new Item("b", 7), new Item("a", 3), new Item("c", 9)));

        assertEquals(Optional.of(3), list.min(Item::rank));
    }

    @Test
    void minOfAscendingNumbersIsTheFirst() {
        assertEquals(Optional.of(1), ints(1, 2, 3, 4, 5).min(x -> x));
    }

    @Test
    void minTreatsZeroAsAValue() {
        assertEquals(Optional.of(0), ints(0, 1, 2, 3, 4).min(x -> x));
    }

    @Test
    void minOfAnEmptyListIsEmpty() {
        assertEquals(Optional.empty(), ints().min(x -> x));
    }

    @Test
    void minOfDateKeysReturnsADate() {
        LocalDate early = LocalDate.of(2020, 1, 5);
        LocalDate late = LocalDate.of(2021, 3, 1);
        EnumerableList<LocalDate> list = EnumerableList.of(asList(late, early));

        Optional<LocalDate> result = list.min(d -> d);

        assertEquals(Optional.of(early), result);
    }

    @Test
    void minOfStringKeysComparesByCompareTo() {
        EnumerableList<String> list = EnumerableList.of(asList("pear", "apple", "fig"));

        assertEquals(Optional.of("apple"), list.min(s -> s));
    }

    @Test
    void minAcceptsAKeyFunctionReturningASubtypeOfTheKeyType() {
        EnumerableList<Integer> list = ints(5, 2, 8);

        Optional<Base> result = list.<Base>min(Derived::new);

        assertEquals(2, result.orElseThrow().value);
    }

    // max

    @Test
    void maxReturnsTheLargestKey() {
        assertEquals(Optional.of(3), make(3, 1, 2).max(x -> x));
    }

    @Test
    void maxReturnsTheKeyAndNotTheElement() {
        EnumerableList<Foo> list = EnumerableList.of(asList(new Foo(10), new Foo(20)));

        assertEquals(Optional.of(20), list.max(Foo::foo));
    }

    @Test
    void maxReturnsTheRankOfAnItemAndNotTheItem() {
        EnumerableList<Item> list =
                EnumerableList.of(asList(new Item("b", 7), new Item("a", 3), new Item("c", 9)));

        assertEquals(Optional.of(9), list.max(Item::rank));
    }

    @Test
    void maxOfAscendingNumbersIsTheLast() {
        assertEquals(Optional.of(5), ints(1, 2, 3, 4, 5).max(x -> x));
    }

    @Test
    void maxOfAnEmptyListIsEmpty() {
        assertEquals(Optional.empty(), ints().max(x -> x));
    }

    @Test
    void maxOfDateKeysReturnsADate() {
        LocalDate early = LocalDate.of(2020, 1, 5);
        LocalDate late = LocalDate.of(2021, 3, 1);
        EnumerableList<LocalDate> list = EnumerableList.of(asList(late, early));

        Optional<LocalDate> result = list.max(d -> d);

        assertEquals(Optional.of(late), result);
    }

    @Test
    void maxOfStringKeysComparesByCompareTo() {
        EnumerableList<String> list = EnumerableList.of(asList("pear", "apple", "fig"));

        assertEquals(Optional.of("pear"), list.max(s -> s));
    }

    @Test
    void maxAcceptsAKeyFunctionReturningASubtypeOfTheKeyType() {
        EnumerableList<Integer> list = ints(5, 2, 8);

        Optional<Base> result = list.<Base>max(Derived::new);

        assertEquals(8, result.orElseThrow().value);
    }

    // null keys

    @Test
    void minSkipsANullKeyAtTheEnd() {
        assertEquals(Optional.of(10), make(10, 20, null).min(x -> x));
    }

    @Test
    void minSkipsANullKeyInTheMiddle() {
        assertEquals(Optional.of(1), make(1, null, 3, 4, 5).min(x -> x));
    }

    @Test
    void minSkipsANullKeyAtTheStart() {
        assertEquals(Optional.of(5), make(null, 5).min(x -> x));
    }

    @Test
    void maxSkipsANullKeyAtTheStart() {
        assertEquals(Optional.of(5), make(null, 5).max(x -> x));
    }

    @Test
    void maxSkipsANullKeyAtTheEnd() {
        assertEquals(Optional.of(5), make(5, null).max(x -> x));
    }

    @Test
    void maxSkipsANullKeyInTheMiddle() {
        assertEquals(Optional.of(4), make(1, null, 4, 2).max(x -> x));
    }

    @Test
    void minOfOnlyNullKeysIsEmpty() {
        assertEquals(Optional.empty(), make(null, null).min(x -> x));
    }

    @Test
    void maxOfOnlyNullKeysIsEmpty() {
        assertEquals(Optional.empty(), make(null, null).max(x -> x));
    }

    @Test
    void minKeepsZeroNextToANullKey() {
        assertEquals(Optional.of(0), make(0, null).min(x -> x));
    }

    @Test
    void minAndMaxSkipElementsWhoseKeyIsNullEvenWhenTheElementIsNotNull() {
        EnumerableList<Item> list =
                EnumerableList.of(asList(new Item("a", 4), new Item("b", 9)));

        assertEquals(Optional.of(9), list.min(i -> i.rank() == 4 ? null : i.rank()));
        assertEquals(Optional.of(4), list.max(i -> i.rank() == 9 ? null : i.rank()));
    }

    // double keys

    @Test
    void minOfDoublesWithNaNIsTheSmallestNumber() {
        assertEquals(Optional.of(0.5), doubles(1.0, Double.NaN, 0.5).min(x -> x));
    }

    @Test
    void maxOfDoublesWithNaNIsNaN() {
        assertEquals(Optional.of(Double.NaN), doubles(1.0, Double.NaN, 0.5).max(x -> x));
    }

    @Test
    void minOfPositiveAndNegativeZeroIsNegativeZero() {
        assertEquals(Optional.of(-0.0), doubles(0.0, -0.0).min(x -> x));
    }

    @Test
    void maxOfPositiveAndNegativeZeroIsPositiveZero() {
        assertEquals(Optional.of(0.0), doubles(0.0, -0.0).max(x -> x));
    }

    @Test
    void minOfOnlyNaNValuesIsNaN() {
        assertEquals(Optional.of(Double.NaN), doubles(Double.NaN, Double.NaN).min(x -> x));
    }

    @Test
    void maxOfOnlyNaNValuesIsNaN() {
        assertEquals(Optional.of(Double.NaN), doubles(Double.NaN, Double.NaN).max(x -> x));
    }

    // ties

    @Test
    void minReturnsTheFirstSeenOfEqualKeys() {
        Version first = new Version(1, "first");
        Version second = new Version(1, "second");
        Version bigger = new Version(2, "bigger");
        EnumerableList<Version> list = EnumerableList.of(asList(first, second, bigger));

        assertSame(first, list.min(v -> v).orElseThrow());
    }

    @Test
    void maxReturnsTheFirstSeenOfEqualKeys() {
        Version smaller = new Version(1, "smaller");
        Version first = new Version(2, "first");
        Version second = new Version(2, "second");
        EnumerableList<Version> list = EnumerableList.of(asList(smaller, first, second));

        assertSame(first, list.max(v -> v).orElseThrow());
    }

    // callback

    @Test
    void minCallsTheKeyFunctionOncePerElementIncludingNullKeys() {
        int[] calls = {0};

        make(3, null, 1).min(x -> {
            calls[0]++;
            return x;
        });

        assertEquals(3, calls[0]);
    }

    @Test
    void maxCallsTheKeyFunctionOncePerElementIncludingNullKeys() {
        int[] calls = {0};

        make(3, null, 1).max(x -> {
            calls[0]++;
            return x;
        });

        assertEquals(3, calls[0]);
    }

    // key errors

    @Test
    void minPassesAClassCastExceptionFromCompareToThrough() {
        EnumerableList<Object> mixed = EnumerableList.of(asList((Object) 1, "a"));

        assertThrows(ClassCastException.class, () -> mixed.min(MinMaxKeys::asComparable));
    }

    @Test
    void maxPassesAClassCastExceptionFromCompareToThrough() {
        EnumerableList<Object> mixed = EnumerableList.of(asList((Object) 1, "a"));

        assertThrows(ClassCastException.class, () -> mixed.max(MinMaxKeys::asComparable));
    }

    private static final class MinMaxKeys {
        @SuppressWarnings("unchecked")
        static Comparable<Object> asComparable(Object value) {
            return (Comparable<Object>) value;
        }
    }
}
