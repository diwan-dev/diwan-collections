// --- about start ---
// desc: Tests unique, duplicates, diff and intersection.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.junit.jupiter.api.Test;

class EnumerableListSetTest {

    private static final Function<String, String> NULL_KEY = null;
    private static final Function<Person, String> NULL_VALUE = null;
    private static final int LARGE_SIZE = 100000;
    private static final int LARGE_OVERLAP_START = 50000;

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static EnumerableList<Object> objects(Object... items) {
        return EnumerableList.<Object>of(Arrays.<Object>asList(items));
    }

    private record Person(int id, String name) {}

    private static final class OneShot implements Iterable<String> {
        private final List<String> items;
        private boolean isUsed;

        OneShot(String... items) {
            this.items = asList(items);
        }

        @Override
        public Iterator<String> iterator() {
            if (isUsed) {
                throw new IllegalStateException("iterator() called twice");
            }
            isUsed = true;
            return items.iterator();
        }
    }

    private static final class NoContainsList extends AbstractEnumerableList<String> {
        private final String[] items;

        NoContainsList(String... items) {
            this.items = items.clone();
        }

        @Override
        public String get(int index) {
            return items[index];
        }

        @Override
        public int size() {
            return items.length;
        }

        @Override
        public boolean contains(Object o) {
            throw new AssertionError("contains must not be called");
        }
    }

    // unique()

    @Test
    void uniqueDropsRepeatedStrings() {
        EnumerableList<String> list = strings("Hello", "World", "World");

        assertEquals(asList("Hello", "World"), list.unique());
    }

    @Test
    void uniqueTreatsListElementsAsEqualByContent() {
        EnumerableList<List<Integer>> list = EnumerableList.of(asList(
                asList(1, 2), asList(1, 2), asList(2, 3), asList(3, 4), asList(2, 3)));

        assertEquals(asList(asList(1, 2), asList(2, 3), asList(3, 4)), list.unique());
    }

    @Test
    void uniqueKeepsTheFirstOccurrenceInOrder() {
        EnumerableList<String> list = strings("b", "a", "b", "c", "a");

        assertEquals(asList("b", "a", "c"), list.unique());
    }

    @Test
    void uniqueKeepsOneNullElement() {
        EnumerableList<String> list = strings((String) null, (String) null, "a");

        assertEquals(asList((String) null, "a"), list.unique());
    }

    @Test
    void uniqueOnEmptyListReturnsAnEqualNewList() {
        EnumerableList<String> list = strings();

        EnumerableList<String> result = list.unique();

        assertEquals(list, result);
        assertNotSame(list, result);
    }

    @Test
    void uniqueOnOneElementListReturnsAnEqualNewList() {
        EnumerableList<String> list = strings("a");

        EnumerableList<String> result = list.unique();

        assertEquals(list, result);
        assertNotSame(list, result);
    }

    // unique(key)

    @Test
    void uniqueByKeyReturnsTheFirstItemOfEachKeyNotTheKey() {
        Person first = new Person(1, "Taylor");
        Person second = new Person(2, "Taylor");
        Person third = new Person(3, "Abigail");
        EnumerableList<Person> people = EnumerableList.of(asList(first, second, third));

        EnumerableList<Person> result = people.unique(Person::name);

        assertEquals(2, result.size());
        assertSame(first, result.get(0));
        assertSame(third, result.get(1));
    }

    @Test
    void uniqueByKeyKeepsOnlyTheFirstItemWithANullKey() {
        Person first = new Person(1, null);
        Person second = new Person(2, null);
        Person third = new Person(3, "a");
        EnumerableList<Person> people = EnumerableList.of(asList(first, second, third));

        EnumerableList<Person> result = people.unique(Person::name);

        assertEquals(2, result.size());
        assertSame(first, result.get(0));
        assertSame(third, result.get(1));
    }

    @Test
    void uniqueByKeyCallsTheKeyOncePerElement() {
        EnumerableList<String> list = strings("a", "b", "a", "c");
        AtomicInteger calls = new AtomicInteger();

        list.unique(e -> {
            calls.incrementAndGet();
            return e;
        });

        assertEquals(4, calls.get());
    }

    @Test
    void uniqueByKeyOnEmptyListReturnsAnEmptyList() {
        EnumerableList<String> list = strings();

        EnumerableList<String> result = list.unique(e -> e);

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void uniqueByKeyRejectsNullKey() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.unique(NULL_KEY));

        assertEquals("key", e.getMessage());
    }

    // duplicates()

    @Test
    void duplicatesReturnsEachRepeatedValueOncePerExtraOccurrence() {
        EnumerableList<Object> list = objects(1, 2, 1, "laravel", null, "laravel", "php", null);

        assertEquals(Arrays.<Object>asList(1, "laravel", null), list.duplicates());
    }

    @Test
    void duplicatesListsAValueSeenThreeTimesTwice() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 1, 1));

        assertEquals(asList(1, 1), list.duplicates());
    }

    @Test
    void duplicatesIsEmptyWhenNothingRepeats() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals(Collections.emptyList(), list.duplicates());
    }

    @Test
    void duplicatesOnEmptyListIsEmpty() {
        EnumerableList<String> list = strings();

        assertEquals(Collections.emptyList(), list.duplicates());
    }

    @Test
    void duplicatesOnOneElementListIsEmpty() {
        EnumerableList<String> list = strings("a");

        assertEquals(Collections.emptyList(), list.duplicates());
    }

    // duplicates(value)

    @Test
    void duplicatesByValueReturnsMappedValuesOfTheMappedType() {
        EnumerableList<Person> people = EnumerableList.of(asList(
                new Person(1, "laravel"), new Person(2, "laravel"), new Person(3, "php")));

        EnumerableList<String> result = people.duplicates(Person::name);

        assertEquals(asList("laravel"), result);
    }

    @Test
    void duplicatesByValueOnEmptyListIsEmpty() {
        EnumerableList<Person> people = EnumerableList.of(Collections.<Person>emptyList());

        assertEquals(Collections.emptyList(), people.duplicates(Person::name));
    }

    @Test
    void duplicatesByValueCountsANullMappedValueAsAValue() {
        EnumerableList<Person> people = EnumerableList.of(asList(new Person(1, null), new Person(2, null)));

        assertEquals(asList((String) null), people.duplicates(Person::name));
    }

    @Test
    void duplicatesByValueRejectsNullFunction() {
        EnumerableList<Person> people = EnumerableList.of(asList(new Person(1, "a")));

        NullPointerException e = assertThrows(NullPointerException.class, () -> people.duplicates(NULL_VALUE));

        assertEquals("value", e.getMessage());
    }

    // diff(others)

    @Test
    void diffRemovesEveryOccurrenceOfArgumentValues() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2, 2, 3, 4));

        assertEquals(asList(1, 3), list.diff(asList(2, 4)));
    }

    @Test
    void diffKeepsRepeatsOfValuesNotInTheArgument() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 1, 2));

        assertEquals(asList(1, 1), list.diff(asList(2)));
    }

    @Test
    void diffRemovesSharedStrings() {
        EnumerableList<String> list = strings("Hello", "World");

        assertEquals(asList("Hello"), list.diff(asList("World", "x")));
    }

    @Test
    void diffComparesStringsCaseSensitively() {
        EnumerableList<String> list = strings("en_GB", "fr", "HR");

        assertEquals(asList("en_GB", "fr", "HR"), list.diff(asList("en_gb", "hr")));
    }

    @Test
    void diffGivesTheSameResultForListAndSetArguments() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2, 3, 4));

        assertEquals(list.diff(asList(2, 3)), list.diff(new HashSet<>(asList(2, 3))));
    }

    @Test
    void diffIgnoresRepeatsInTheArgument() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 1, 2));

        assertEquals(asList(1, 1), list.diff(asList(2, 2)));
    }

    @Test
    void diffWorksWhenTheArgumentIsLongerThanTheReceiver() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2));

        assertEquals(asList(1), list.diff(asList(2, 3, 4, 5, 6)));
    }

    @Test
    void diffWithEmptyArgumentReturnsAnEqualNewList() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2));

        EnumerableList<Integer> result = list.diff(Collections.emptyList());

        assertEquals(list, result);
        assertNotSame(list, result);
    }

    @Test
    void diffOnEmptyReceiverIsEmpty() {
        EnumerableList<Integer> list = EnumerableList.of(Collections.<Integer>emptyList());

        assertEquals(Collections.emptyList(), list.diff(asList(1, 2)));
    }

    @Test
    void diffUsesEqualsSoIntegerOneAndLongOneDiffer() {
        EnumerableList<Object> list = objects(1);

        assertEquals(Arrays.<Object>asList(1), list.diff(asList(1L)));
    }

    @Test
    void diffWithNullInTheArgumentRemovesNullElements() {
        EnumerableList<String> list = strings((String) null, "a", (String) null);

        assertEquals(asList("a"), list.diff(asList((String) null)));
    }

    @Test
    void diffAcceptsAOneShotIterable() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals(asList("a", "c"), list.diff(new OneShot("b")));
    }

    @Test
    void diffWithItselfIsEmptyAndLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2, 2));

        EnumerableList<Integer> result = list.diff(list);

        assertEquals(Collections.emptyList(), result);
        assertEquals(asList(1, 2, 2), list);
    }

    @Test
    void diffRejectsNullArgument() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.diff(null));

        assertEquals("others", e.getMessage());
    }

    // intersection(others)

    @Test
    void intersectionKeepsReceiverOrderAndRepeats() {
        EnumerableList<String> list = strings("a", "b", "b", "c");

        assertEquals(asList("b", "b", "c"), list.intersection(asList("b", "c", "d")));
    }

    @Test
    void intersectionWithEmptyArgumentIsEmpty() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2, 3));

        assertEquals(Collections.emptyList(), list.intersection(Collections.emptyList()));
    }

    @Test
    void intersectionKeepsSharedStrings() {
        EnumerableList<String> list = strings("Hello", "World");

        assertEquals(asList("World"), list.intersection(asList("World", "x")));
    }

    @Test
    void intersectionIgnoresRepeatsInTheArgument() {
        EnumerableList<String> list = strings("a", "a", "b");

        assertEquals(asList("a", "a"), list.intersection(asList("a", "a", "a")));
    }

    @Test
    void intersectionOfDisjointListsIsEmpty() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2));

        assertEquals(Collections.emptyList(), list.intersection(asList(3, 4)));
    }

    @Test
    void intersectionWithExactlyOneMatchKeepsOnlyThatValue() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals(asList("b"), list.intersection(asList("b", "x")));
    }

    @Test
    void intersectionOnEmptyReceiverIsEmpty() {
        EnumerableList<Integer> list = EnumerableList.of(Collections.<Integer>emptyList());

        assertEquals(Collections.emptyList(), list.intersection(asList(1, 2)));
    }

    @Test
    void intersectionWorksWhenTheArgumentIsLongerThanTheReceiver() {
        EnumerableList<Integer> list = EnumerableList.of(asList(2, 9));

        assertEquals(asList(2), list.intersection(asList(1, 2, 3, 4, 5, 6)));
    }

    @Test
    void intersectionAcceptsSetAndOneShotArguments() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals(asList("a", "c"), list.intersection(new HashSet<>(asList("a", "c"))));
        assertEquals(asList("a", "c"), list.intersection(new OneShot("a", "c")));
    }

    @Test
    void intersectionKeepsNullElementsWhenTheArgumentHoldsNull() {
        EnumerableList<String> list = strings((String) null, "a");

        assertEquals(asList((String) null), list.intersection(asList((String) null)));
    }

    @Test
    void intersectionWithItselfReturnsANewListWithTheSameContents() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2, 2));

        EnumerableList<Integer> result = list.intersection(list);

        assertEquals(asList(1, 2, 2), result);
        assertNotSame(list, result);
        assertEquals(asList(1, 2, 2), list);
    }

    @Test
    void intersectionRejectsNullArgument() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.intersection(null));

        assertEquals("others", e.getMessage());
    }

    // no contains on the receiver

    @Test
    void uniqueAndDuplicatesNeverCallContainsOnTheReceiver() {
        NoContainsList list = new NoContainsList("a", "b", "a", "c", "b");

        assertEquals(asList("a", "b", "c"), list.unique());
        assertEquals(asList("a", "b", "c"), list.unique(e -> e));
        assertEquals(asList("a", "b"), list.duplicates());
        assertEquals(asList("a", "b"), list.duplicates(e -> e));
    }

    @Test
    void diffAndIntersectionNeverCallContainsOnTheReceiver() {
        NoContainsList list = new NoContainsList("a", "b", "c", "b");

        assertEquals(asList("a", "c"), list.diff(asList("b")));
        assertEquals(asList("b", "b"), list.intersection(asList("b", "z")));
    }

    @Test
    void diffAndIntersectionHandleTwoListsOfOneHundredThousandElements() {
        EnumerableList<Integer> left = EnumerableList.range(0, LARGE_SIZE - 1);
        EnumerableList<Integer> right = EnumerableList.range(LARGE_OVERLAP_START, LARGE_SIZE + LARGE_OVERLAP_START - 1);

        EnumerableList<Integer> difference = left.diff(right);
        EnumerableList<Integer> common = left.intersection(right);

        assertEquals(LARGE_OVERLAP_START, difference.size());
        assertEquals(0, difference.get(0));
        assertEquals(LARGE_OVERLAP_START - 1, difference.get(difference.size() - 1));
        assertEquals(LARGE_OVERLAP_START, common.size());
    }
}
