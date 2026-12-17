// --- about start ---
// desc: Tests partition and pluck.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.list.Partition;
import org.junit.jupiter.api.Test;

class EnumerableListShapeTest {

    private record Person(int id, String name) {}

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    // partition(test)

    @Test
    void partitionSplitsARangeIntoPassedAndFailed() {
        EnumerableList<Integer> list = EnumerableList.range(1, 10);

        Partition<Integer> parts = list.partition(i -> i <= 5);

        assertEquals(asList(1, 2, 3, 4, 5), parts.passed());
        assertEquals(asList(6, 7, 8, 9, 10), parts.failed());
    }

    @Test
    void partitionOfAnEmptyListGivesTwoEmptyParts() {
        EnumerableList<String> list = strings();

        Partition<String> parts = list.partition(e -> true);

        assertNotNull(parts.passed());
        assertNotNull(parts.failed());
        assertTrue(parts.passed().isEmpty());
        assertTrue(parts.failed().isEmpty());
    }

    @Test
    void partitionWhenAllPassGivesAnEmptyFailedPart() {
        EnumerableList<String> list = strings("a", "b");

        Partition<String> parts = list.partition(e -> true);

        assertEquals(asList("a", "b"), parts.passed());
        assertTrue(parts.failed().isEmpty());
    }

    @Test
    void partitionWhenNonePassGivesAnEmptyPassedPart() {
        EnumerableList<String> list = strings("a", "b");

        Partition<String> parts = list.partition(e -> false);

        assertTrue(parts.passed().isEmpty());
        assertEquals(asList("a", "b"), parts.failed());
    }

    @Test
    void partitionRunsThePredicateExactlyOncePerElement() {
        EnumerableList<String> list = strings("a", "b", "c");
        AtomicInteger calls = new AtomicInteger();

        list.partition(e -> {
            calls.incrementAndGet();
            return e.equals("b");
        });

        assertEquals(3, calls.get());
    }

    @Test
    void partitionKeepsOrderInsideEachPart() {
        EnumerableList<String> list = strings("b1", "a1", "b2", "a2", "b3");

        Partition<String> parts = list.partition(e -> e.startsWith("b"));

        assertEquals(asList("b1", "b2", "b3"), parts.passed());
        assertEquals(asList("a1", "a2"), parts.failed());
    }

    @Test
    void partitionHandsANullElementToThePredicate() {
        EnumerableList<String> list = strings(null, "a");

        Partition<String> parts = list.partition(e -> e == null);

        assertEquals(asList((String) null), parts.passed());
        assertEquals(asList("a"), parts.failed());
    }

    @Test
    void partitionLeavesTheReceiverUnchanged() {
        EnumerableList<String> list = strings("a", "b", "c");

        list.partition(e -> e.equals("a"));

        assertEquals(asList("a", "b", "c"), list);
    }

    @Test
    void partitionWithNullPredicateThrowsNullPointerExceptionNamingTest() {
        EnumerableList<String> list = strings("a");
        Predicate<String> test = null;

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.partition(test));

        assertEquals("test", e.getMessage());
    }

    // pluck(property)

    @Test
    void pluckMapsEachElementToItsProperty() {
        EnumerableList<String> list = strings("ada", "grace");

        EnumerableList<Integer> lengths = list.pluck(String::length);

        assertEquals(asList(3, 5), lengths);
    }

    @Test
    void pluckReadsAPropertyOfCustomElements() {
        EnumerableList<Person> people = EnumerableList.of(asList(new Person(1, "amir"), new Person(2, "taylor")));

        EnumerableList<String> names = people.pluck(r -> r.name() + " (verified)");

        assertEquals(asList("amir (verified)", "taylor (verified)"), names);
    }

    @Test
    void pluckKeepsANullResultOfTheFunction() {
        EnumerableList<String> list = strings("a", "b");
        Function<String, String> toNull = e -> null;

        EnumerableList<String> result = list.pluck(toNull);

        assertEquals(asList((String) null, (String) null), result);
    }

    @Test
    void pluckOfAnEmptyListIsEmptyAndNeverCallsTheFunction() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<Integer> result = list.pluck(e -> calls.incrementAndGet());

        assertTrue(result.isEmpty());
        assertEquals(0, calls.get());
    }

    @Test
    void pluckOfASingleElementGivesASingleResult() {
        EnumerableList<String> list = strings("abc");

        EnumerableList<Integer> result = list.pluck(String::length);

        assertEquals(asList(3), result);
    }

    @Test
    void pluckHandsANullElementToTheFunction() {
        EnumerableList<String> list = strings(null, "a");

        EnumerableList<String> result = list.pluck(s -> s == null ? "none" : s);

        assertEquals(asList("none", "a"), result);
    }

    @Test
    void pluckKeepsOrderAndSize() {
        EnumerableList<String> list = strings("c", "a", "b", "a");

        List<String> result = list.pluck(e -> e + "!");

        assertEquals(asList("c!", "a!", "b!", "a!"), result);
    }

    @Test
    void pluckWithNullFunctionThrowsNullPointerExceptionNamingProperty() {
        EnumerableList<String> list = strings("a");
        Function<String, String> property = null;

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.pluck(property));

        assertEquals("property", e.getMessage());
    }
}
