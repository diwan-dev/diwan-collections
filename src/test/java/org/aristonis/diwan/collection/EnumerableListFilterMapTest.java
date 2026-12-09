// --- about start ---
// desc: Tests filter, reject, map and flatMap.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class EnumerableListFilterMapTest {

    private record Person(int id, String name) {}

    private record Hobbyist(String name, List<String> hobbies) {}

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static final Predicate<Integer> IS_EVEN = x -> x % 2 == 0;

    // filter(test)

    @Test
    void filterKeepsTheMatchingRecord() {
        EnumerableList<Person> people =
                EnumerableList.of(asList(new Person(1, "a"), new Person(2, "b"),
                        new Person(3, "c")));

        EnumerableList<Person> result = people.filter(p -> p.id() == 2);

        assertEquals(asList(new Person(2, "b")), result);
    }

    @Test
    void filterKeepsTheEvenNumbersInOrder() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3, 4);

        EnumerableList<Integer> result = list.filter(IS_EVEN);

        assertEquals(asList(2, 4), result);
    }

    @Test
    void filterDropsNullElementsWithANonNullTest() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, null, 2));

        EnumerableList<Integer> result = list.filter(Objects::nonNull);

        assertEquals(asList(1, 2), result);
    }

    @Test
    void filterLeavesTheReceiverWithItsContent() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3, 4);

        list.filter(IS_EVEN);

        assertEquals(asList(1, 2, 3, 4), list);
    }

    @Test
    void filterResultRejectsAdd() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3, 4);

        EnumerableList<Integer> result = list.filter(IS_EVEN);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void filterOfAnEmptyListNeverCallsThePredicate() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<String> result = list.filter(e -> {
            calls.incrementAndGet();
            return true;
        });

        assertTrue(result.isEmpty());
        assertEquals(0, calls.get());
    }

    @Test
    void filterWhenNothingMatchesGivesAnEmptyList() {
        EnumerableList<String> list = strings("a", "b");

        EnumerableList<String> result = list.filter(e -> false);

        assertTrue(result.isEmpty());
    }

    @Test
    void filterWhenEverythingMatchesGivesAnEqualCopy() {
        EnumerableList<String> list = strings("a", "b");

        EnumerableList<String> result = list.filter(e -> true);

        assertEquals(list, result);
        assertNotSame(list, result);
    }

    @Test
    void filterPassesANullElementToThePredicateAndKeepsItWhenTrue() {
        EnumerableList<String> list = EnumerableList.of(asList("a", (String) null, "b"));
        AtomicInteger nullsSeen = new AtomicInteger();

        EnumerableList<String> result = list.filter(e -> {
            if (e == null) {
                nullsSeen.incrementAndGet();
            }
            return e == null;
        });

        assertEquals(1, nullsSeen.get());
        assertEquals(asList((String) null), result);
    }

    @Test
    void filterWithANullPredicateThrowsNamingTheParameter() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.filter(null));

        assertEquals("test", e.getMessage());
    }

    // reject(test)

    @Test
    void rejectDropsTheEvenNumbers() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3, 4);

        EnumerableList<Integer> result = list.reject(IS_EVEN);

        assertEquals(asList(1, 3), result);
    }

    @Test
    void rejectWithAlwaysFalseReturnsEveryElementInOrder() {
        EnumerableList<Integer> list = EnumerableList.make(3, 1, 2);

        EnumerableList<Integer> result = list.reject(x -> false);

        assertEquals(asList(3, 1, 2), result);
    }

    @Test
    void rejectEqualsFilterWithTheNegatedPredicate() {
        List<EnumerableList<Integer>> lists = asList(
                EnumerableList.<Integer>make(),
                EnumerableList.make(1, 2, 3, 4, 5),
                EnumerableList.of(asList(4, null, 7, 8)));
        List<Predicate<Integer>> predicates = asList(x -> x != null && x % 2 == 0,
                x -> x != null && x > 3, x -> true);

        for (EnumerableList<Integer> list : lists) {
            for (Predicate<Integer> predicate : predicates) {
                assertEquals(list.filter(predicate.negate()), list.reject(predicate));
            }
        }
    }

    @Test
    void rejectOfAnEmptyListGivesAnEmptyList() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<String> result = list.reject(e -> {
            calls.incrementAndGet();
            return false;
        });

        assertTrue(result.isEmpty());
        assertEquals(0, calls.get());
    }

    @Test
    void rejectKeepsTheSurvivorsInReceiverOrder() {
        EnumerableList<String> list = strings("d", "a", "c", "b");

        EnumerableList<String> result = list.reject(e -> e.equals("a"));

        assertEquals(asList("d", "c", "b"), result);
    }

    @Test
    void rejectPassesANullElementToThePredicate() {
        EnumerableList<String> list = EnumerableList.of(asList("a", (String) null, "b"));
        AtomicInteger nullsSeen = new AtomicInteger();

        EnumerableList<String> result = list.reject(e -> {
            if (e == null) {
                nullsSeen.incrementAndGet();
            }
            return e == null;
        });

        assertEquals(1, nullsSeen.get());
        assertEquals(asList("a", "b"), result);
    }

    @Test
    void rejectWithANullPredicateThrowsNamingTheParameter() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.reject(null));

        assertEquals("test", e.getMessage());
    }

    // map(mapper)

    @Test
    void mapDoublesEachNumberAndLeavesTheReceiver() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3);

        EnumerableList<Integer> result = list.map(x -> x * 2);

        assertEquals(asList(2, 4, 6), result);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void mapChangesTheElementType() {
        EnumerableList<String> list = strings("a", "bb");

        EnumerableList<Integer> result = list.map(String::length);

        assertEquals(asList(1, 2), result);
    }

    @Test
    void mapEqualsPluckForTheSameFunction() {
        EnumerableList<Person> people =
                EnumerableList.of(asList(new Person(1, "a"), new Person(2, "b")));

        EnumerableList<Integer> mapped = people.map(Person::id);
        EnumerableList<Integer> plucked = people.pluck(Person::id);

        assertEquals(plucked, mapped);
    }

    @Test
    void mapOfAnEmptyListNeverCallsTheFunction() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<Integer> result = list.map(e -> {
            calls.incrementAndGet();
            return 1;
        });

        assertTrue(result.isEmpty());
        assertEquals(0, calls.get());
    }

    @Test
    void mapKeepsANullResultAsANullElement() {
        EnumerableList<String> list = strings("a", "b");

        EnumerableList<String> result = list.map(e -> e.equals("a") ? null : e);

        assertEquals(asList((String) null, "b"), result);
    }

    @Test
    void mapPassesANullElementToTheFunction() {
        EnumerableList<String> list = EnumerableList.of(asList("a", (String) null));

        EnumerableList<String> result = list.map(e -> e == null ? "none" : e);

        assertEquals(asList("a", "none"), result);
    }

    @Test
    void mapWithANullFunctionThrowsMapperWhilePluckStillThrowsProperty() {
        EnumerableList<String> list = strings("a");

        NullPointerException mapError =
                assertThrows(NullPointerException.class, () -> list.map(null));
        NullPointerException pluckError =
                assertThrows(NullPointerException.class, () -> list.pluck(null));

        assertEquals("mapper", mapError.getMessage());
        assertEquals("property", pluckError.getMessage());
    }

    // flatMap(mapper)

    @Test
    void flatMapJoinsTheListsOfEachRecord() {
        EnumerableList<Hobbyist> people = EnumerableList.of(asList(
                new Hobbyist("x", asList("a", "b")),
                new Hobbyist("y", Collections.<String>emptyList()),
                new Hobbyist("z", asList("c"))));

        EnumerableList<String> result = people.flatMap(p -> p.hobbies());

        assertEquals(asList("a", "b", "c"), result);
    }

    @Test
    void flatMapAcceptsAnyIterableAsAResult() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2);

        EnumerableList<Integer> result = list.flatMap(x -> {
            Set<Integer> set = new LinkedHashSet<>();
            set.add(x);
            set.add(x * 10);
            return set;
        });

        assertEquals(asList(1, 10, 2, 20), result);
    }

    @Test
    void flatMapKeepsANullInsideAResult() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2);

        EnumerableList<String> result =
                list.flatMap(x -> x == 1 ? asList("a", (String) null) : asList("b"));

        assertEquals(asList("a", null, "b"), result);
    }

    @Test
    void flatMapThrowsNamingTheIndexOfANullResult() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3);

        DiwanCollectionsException e = assertThrows(
                DiwanCollectionsException.class,
                () -> list.<String>flatMap(x -> x == 3 ? null : asList("a")));

        assertEquals(
                "diwan.collections.NULL_FLAT_MAP_RESULT: flatMap result is null at index 2",
                e.getMessage());
        assertEquals(DiwanCollectionsErrorCode.NULL_FLAT_MAP_RESULT, e.errorCode());
        assertEquals(Collections.singletonMap("index", 2), e.context());
    }

    @Test
    void flatMapThrowsAtIndexZeroWhenTheFirstResultIsNull() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2);

        DiwanCollectionsException e = assertThrows(
                DiwanCollectionsException.class, () -> list.<String>flatMap(x -> null));

        assertEquals(
                "diwan.collections.NULL_FLAT_MAP_RESULT: flatMap result is null at index 0",
                e.getMessage());
        assertEquals(DiwanCollectionsErrorCode.NULL_FLAT_MAP_RESULT, e.errorCode());
        assertEquals(Collections.singletonMap("index", 0), e.context());
    }

    @Test
    void flatMapOfAnEmptyListGivesAnEmptyList() {
        EnumerableList<Integer> list = EnumerableList.make();
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<String> result = list.flatMap(x -> {
            calls.incrementAndGet();
            return asList("a");
        });

        assertTrue(result.isEmpty());
        assertEquals(0, calls.get());
    }

    @Test
    void flatMapWhenEveryResultIsEmptyGivesAnEmptyList() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3);

        EnumerableList<String> result = list.flatMap(x -> Collections.<String>emptyList());

        assertTrue(result.isEmpty());
    }

    @Test
    void flatMapWithANullFunctionThrowsNamingTheParameter() {
        EnumerableList<Integer> list = EnumerableList.make(1);

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.<String>flatMap(null));

        assertEquals("mapper", e.getMessage());
    }

    @Test
    void flatMapIteratesEachReturnedIterableExactlyOnce() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3);
        AtomicInteger iteratorCalls = new AtomicInteger();

        EnumerableList<String> result = list.flatMap(x -> (Iterable<String>) () -> {
            iteratorCalls.incrementAndGet();
            Iterator<String> inner = asList("v" + x).iterator();
            return inner;
        });

        assertEquals(asList("v1", "v2", "v3"), result);
        assertEquals(3, iteratorCalls.get());
    }

    @Test
    void flatMapLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2);

        list.flatMap(x -> asList("a", "b"));

        assertEquals(asList(1, 2), list);
    }
}
