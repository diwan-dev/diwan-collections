// --- about start ---
// desc: Tests sortedBy and sortUsing.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.Comparator.nullsFirst;
import static java.util.Comparator.nullsLast;
import static java.util.Comparator.reverseOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class EnumerableListSortTest {

    private record Person(int id, String name) {}

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static EnumerableList<Integer> ints(Integer... items) {
        return EnumerableList.of(asList(items));
    }

    private static EnumerableList<Person> people(Person... items) {
        return EnumerableList.of(asList(items));
    }

    // sortedBy(key)

    @Test
    void sortedByKeyOrdersStringsAscending() {
        EnumerableList<String> list = strings("taylor", "dayle");

        EnumerableList<String> sorted = list.sortedBy(s -> s);

        assertEquals(strings("dayle", "taylor"), sorted);
    }

    @Test
    void sortedByKeyOrdersIntegersAscending() {
        EnumerableList<Integer> list = ints(5, 3, 1, 2, 4);

        EnumerableList<Integer> sorted = list.sortedBy(i -> i);

        assertEquals(ints(1, 2, 3, 4, 5), sorted);
    }

    @Test
    void sortedByKeyComparesStringKeysByTextNotByNumber() {
        EnumerableList<String> list = strings("T2", "T1", "T10");

        EnumerableList<String> sorted = list.sortedBy(s -> s);

        assertEquals(strings("T1", "T10", "T2"), sorted);
    }

    @Test
    void sortedByKeyKeepsOriginalOrderOfEqualKeys() {
        EnumerableList<Person> list = people(new Person(2, "b"), new Person(1, "x"), new Person(2, "a"));

        EnumerableList<Person> sorted = list.sortedBy(Person::id);

        assertEquals(people(new Person(1, "x"), new Person(2, "b"), new Person(2, "a")), sorted);
    }

    @Test
    void sortedByKeyCallsTheKeyFunctionOncePerElement() {
        EnumerableList<Integer> list = ints(5, 3, 1, 2, 4);
        AtomicInteger calls = new AtomicInteger();

        list.sortedBy(i -> {
            calls.incrementAndGet();
            return i;
        });

        assertEquals(5, calls.get());
    }

    @Test
    void sortedByKeyLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = ints(5, 3, 1);

        list.sortedBy(i -> i);

        assertEquals(ints(5, 3, 1), list);
    }

    @Test
    void sortedByKeyOnEmptyListReturnsEmptyList() {
        EnumerableList<String> list = strings();

        EnumerableList<String> sorted = list.sortedBy(s -> s);

        assertEquals(strings(), sorted);
    }

    @Test
    void sortedByKeyOnOneElementReturnsEqualNewList() {
        EnumerableList<String> list = strings("a");

        EnumerableList<String> sorted = list.sortedBy(s -> s);

        assertEquals(strings("a"), sorted);
        assertNotSame(list, sorted);
    }

    @Test
    void sortedByKeyKeepsOrderWhenAllKeysAreEqualAscending() {
        EnumerableList<Person> list = people(new Person(1, "c"), new Person(1, "a"), new Person(1, "b"));

        EnumerableList<Person> sorted = list.sortedBy(Person::id);

        assertEquals(list, sorted);
    }

    @Test
    void sortedByKeyKeepsOrderWhenAllKeysAreEqualDescending() {
        EnumerableList<Person> list = people(new Person(1, "c"), new Person(1, "a"), new Person(1, "b"));

        EnumerableList<Person> sorted = list.sortedBy(Person::id, SortDirection.DESC);

        assertEquals(list, sorted);
    }

    @Test
    void sortedByKeyThrowsOnNullKeyFunction() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.sortedBy((Function<String, String>) null));
        assertEquals("key", e.getMessage());
    }

    @Test
    void sortedByKeyThrowsOnNullKeyFunctionEvenWhenListIsEmpty() {
        EnumerableList<String> list = strings();

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.sortedBy((Function<String, String>) null));
        assertEquals("key", e.getMessage());
    }

    // sortedBy(key, direction)

    @Test
    void sortedByKeyAscendingEqualsSortByKey() {
        EnumerableList<Integer> list = ints(3, 1, 2);

        EnumerableList<Integer> sorted = list.sortedBy(i -> i, SortDirection.ASC);

        assertEquals(list.sortedBy(i -> i), sorted);
    }

    @Test
    void sortedByKeyAscendingOrdersStringsAscending() {
        EnumerableList<String> list = strings("taylor", "dayle");

        EnumerableList<String> sorted = list.sortedBy(s -> s, SortDirection.ASC);

        assertEquals(strings("dayle", "taylor"), sorted);
    }

    @Test
    void sortedByKeyDescendingOrdersStringsDescending() {
        EnumerableList<String> list = strings("dayle", "taylor");

        EnumerableList<String> sorted = list.sortedBy(s -> s, SortDirection.DESC);

        assertEquals(strings("taylor", "dayle"), sorted);
    }

    @Test
    void sortedByKeyDescendingKeepsOriginalOrderOfEqualKeys() {
        EnumerableList<Person> list = people(new Person(1, "foo"), new Person(2, "bar"), new Person(2, "baz"));

        EnumerableList<Person> sorted = list.sortedBy(Person::id, SortDirection.DESC);

        assertEquals(people(new Person(2, "bar"), new Person(2, "baz"), new Person(1, "foo")), sorted);
    }

    @Test
    void sortedByKeyThrowsOnNullDirection() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.sortedBy(s -> s, null));
        assertEquals("direction", e.getMessage());
    }

    @Test
    void sortedByKeyWithDirectionThrowsOnNullKeyFunction() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class,
                () -> list.sortedBy((Function<String, String>) null, SortDirection.ASC));
        assertEquals("key", e.getMessage());
    }

    @Test
    void sortedByKeyWithDirectionThrowsOnNullKeyFunctionEvenWhenListIsEmpty() {
        EnumerableList<String> list = strings();

        NullPointerException e = assertThrows(
                NullPointerException.class,
                () -> list.sortedBy((Function<String, String>) null, SortDirection.DESC));
        assertEquals("key", e.getMessage());
    }

    // sortedBy: null keys

    private static void assertNullSortKey(Executable sort, int index) {
        DiwanCollectionsException e = assertThrows(DiwanCollectionsException.class, sort);
        assertEquals(
                "diwan.collections.NULL_SORT_KEY: sortedBy key is null at index " + index,
                e.getMessage());
        assertEquals(DiwanCollectionsErrorCode.NULL_SORT_KEY, e.errorCode());
        assertEquals(Map.of("index", index), e.context());
    }

    @Test
    void sortedByKeyThrowsWhenAKeyIsNullAndNamesItsIndex() {
        EnumerableList<String> list = strings("a", null);

        assertNullSortKey(() -> list.sortedBy(s -> s), 1);
    }

    @Test
    void sortedByKeyThrowsWhenTheOnlyKeyIsNull() {
        EnumerableList<String> list = strings((String) null);

        assertNullSortKey(() -> list.sortedBy(s -> s), 0);
    }

    @Test
    void sortedByKeyDescendingThrowsWhenAKeyIsNull() {
        EnumerableList<String> list = strings("a", null);

        assertNullSortKey(() -> list.sortedBy(s -> s, SortDirection.DESC), 1);
    }

    @Test
    void sortedByKeyNamesTheIndexOfAKeyFunctionResultThatIsNull() {
        EnumerableList<String> list = strings("a", "b", "c", "d");

        assertNullSortKey(() -> list.sortedBy(s -> s.equals("c") ? null : s), 2);
    }

    @Test
    void sortedByKeyOnEmptyListNeverThrowsForNullKeys() {
        EnumerableList<String> list = strings();

        EnumerableList<String> sorted = list.sortedBy(s -> null);

        assertEquals(strings(), sorted);
    }

    // sortUsing(order)

    @Test
    void sortUsingNaturalOrderSortsAscending() {
        EnumerableList<Integer> list = ints(5, 3, 1, 2, 4);

        EnumerableList<Integer> sorted = list.sortUsing(naturalOrder());

        assertEquals(ints(1, 2, 3, 4, 5), sorted);
    }

    @Test
    void sortUsingReverseOrderSortsDescending() {
        EnumerableList<Integer> list = ints(5, 3, 1, 2, 4);

        EnumerableList<Integer> sorted = list.sortUsing(reverseOrder());

        assertEquals(ints(5, 4, 3, 2, 1), sorted);
    }

    @Test
    void sortUsingNaturalOrderComparesStringsByText() {
        EnumerableList<String> list = strings("foo", "bar-10", "bar-1");

        EnumerableList<String> sorted = list.sortUsing(naturalOrder());

        assertEquals(strings("bar-1", "bar-10", "foo"), sorted);
    }

    @Test
    void sortUsingMultiKeyReversedComparatorSortsAllKeysDescending() {
        EnumerableList<Person> list = people(new Person(1, "foo"), new Person(2, "bar"), new Person(2, "baz"));

        EnumerableList<Person> sorted =
                list.sortUsing(comparing(Person::id).thenComparing(Person::name).reversed());

        assertEquals(people(new Person(2, "baz"), new Person(2, "bar"), new Person(1, "foo")), sorted);
    }

    @Test
    void sortUsingKeepsOriginalOrderOfEqualElements() {
        EnumerableList<Person> list = people(new Person(2, "b"), new Person(1, "x"), new Person(2, "a"));

        EnumerableList<Person> sorted = list.sortUsing(comparing(Person::id));

        assertEquals(people(new Person(1, "x"), new Person(2, "b"), new Person(2, "a")), sorted);
    }

    @Test
    void sortUsingNullsFirstPutsNullElementsFirst() {
        EnumerableList<String> list = strings("b", null, "a");

        EnumerableList<String> sorted = list.sortUsing(nullsFirst(naturalOrder()));

        assertEquals(strings(null, "a", "b"), sorted);
    }

    @Test
    void sortUsingNullsLastPutsNullElementsLast() {
        EnumerableList<String> list = strings("b", null, "a");

        EnumerableList<String> sorted = list.sortUsing(nullsLast(naturalOrder()));

        assertEquals(strings("a", "b", null), sorted);
    }

    @Test
    void sortUsingOnEmptyListReturnsEmptyList() {
        EnumerableList<String> list = strings();

        EnumerableList<String> sorted = list.sortUsing(naturalOrder());

        assertEquals(strings(), sorted);
    }

    @Test
    void sortUsingOnOneElementReturnsEqualNewList() {
        EnumerableList<String> list = strings("a");

        EnumerableList<String> sorted = list.sortUsing(naturalOrder());

        assertEquals(strings("a"), sorted);
        assertNotSame(list, sorted);
    }

    @Test
    void sortUsingLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = ints(5, 3, 1);

        list.sortUsing(naturalOrder());

        assertEquals(ints(5, 3, 1), list);
    }

    @Test
    void sortUsingThrowsOnNullComparator() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.sortUsing((Comparator<String>) null));
        assertEquals("order", e.getMessage());
    }

    @Test
    void sortUsingPropagatesAFailureThrownByTheComparator() {
        EnumerableList<String> list = strings("a", "b", "c");
        Comparator<String> failing = (left, right) -> {
            if (left.equals("b") || right.equals("b")) {
                throw new IllegalStateException("cannot compare b");
            }
            return left.compareTo(right);
        };

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> list.sortUsing(failing));
        assertEquals("cannot compare b", e.getMessage());
    }
}
