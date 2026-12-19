// --- about start ---
// desc: Tests that every lazy step gives the items of the same call on an EnumerableList.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class LazyEnumerableParityTest {

    private static final List<Object> SIX = list(1, 2, 3, 4, 5, 6);
    private static final List<Object> FALSY = list(0, "", false, List.of(), null, 1);
    private static final List<Object> NULL_MIDDLE = list(1, null, 3);
    private static final List<Object> NULL_FIRST = list(null, 2, 3);
    private static final List<Object> NULL_PAIRS = list(null, 1, null, 2);
    private static final List<Object> EMPTY = list();

    private static final Predicate<Object> ALWAYS = x -> true;
    private static final Predicate<Object> NEVER = x -> false;
    private static final Predicate<Object> IS_NULL = Objects::isNull;
    private static final Predicate<Object> NOT_NULL = Objects::nonNull;
    private static final Predicate<Object> IS_EVEN = x -> (Integer) x % 2 == 0;

    private static List<Object> list(Object... values) {
        return Arrays.asList(values);
    }

    private static Predicate<Object> lessThan(int bound) {
        return x -> (Integer) x < bound;
    }

    private static Predicate<Object> greaterThan(int bound) {
        return x -> (Integer) x > bound;
    }

    private static Predicate<Object> equalTo(Object value) {
        return x -> Objects.equals(x, value);
    }

    /** One step, applied the eager way on a list and the lazy way on a view. */
    private record Step(
            String name,
            Function<EnumerableList<Object>, EnumerableList<Object>> eager,
            Function<LazyEnumerable<Object>, LazyEnumerable<Object>> lazy) {}

    /** One table row: a step over a source with the hard-written items it must give. */
    private record Case(String label, Step step, List<Object> source, List<Object> expected) {

        Case {
            if (step.name().contains("(0)") && !label.contains("zero count")) {
                throw new IllegalArgumentException("a count of 0 needs a zero count label");
            }
        }

        static Case gives(String label, Step step, List<Object> source, Object... expected) {
            if (expected.length == 0) {
                throw new IllegalArgumentException("use givesNothing for an empty result");
            }
            return new Case(label, step, source, Arrays.asList(expected));
        }

        static Case givesNothing(String label, Step step, List<Object> source) {
            return new Case("empty result, " + label, step, source, List.of());
        }

        String name() {
            return step.name() + " over " + label;
        }
    }

    private static Step identity() {
        return new Step("identity", l -> l, v -> v);
    }

    private static Step filter(String what, Predicate<Object> test) {
        return new Step("filter " + what, l -> l.filter(test), v -> v.filter(test));
    }

    private static Step reject(String what, Predicate<Object> test) {
        return new Step("reject " + what, l -> l.reject(test), v -> v.reject(test));
    }

    private static Step map(String what, Function<Object, Object> mapper) {
        return new Step("map " + what, l -> l.map(mapper), v -> v.map(mapper));
    }

    private static Step flatMap(String what, Function<Object, Iterable<Object>> mapper) {
        return new Step("flatMap " + what, l -> l.flatMap(mapper), v -> v.flatMap(mapper));
    }

    private static Step concat(String what, List<Object> items) {
        return new Step("concat " + what, l -> l.concat(items), v -> v.concat(items));
    }

    private static Step take(int count) {
        return new Step("take(" + count + ")", l -> l.take(count), v -> v.take(count));
    }

    private static Step skip(int count) {
        return new Step("skip(" + count + ")", l -> l.skip(count), v -> v.skip(count));
    }

    private static Step takeWhile(String what, Predicate<Object> test) {
        return new Step("takeWhile " + what, l -> l.takeWhile(test), v -> v.takeWhile(test));
    }

    private static Step takeUntil(String what, Predicate<Object> test) {
        return new Step("takeUntil " + what, l -> l.takeUntil(test), v -> v.takeUntil(test));
    }

    private static Step skipWhile(String what, Predicate<Object> test) {
        return new Step("skipWhile " + what, l -> l.skipWhile(test), v -> v.skipWhile(test));
    }

    private static Step skipUntil(String what, Predicate<Object> test) {
        return new Step("skipUntil " + what, l -> l.skipUntil(test), v -> v.skipUntil(test));
    }

    private static List<Case> sixCases() {
        return List.of(
                Case.gives("six", filter("above 2", greaterThan(2)), SIX, 3, 4, 5, 6),
                Case.gives("six", reject("even", IS_EVEN), SIX, 1, 3, 5),
                Case.gives("six", map("times ten", x -> (Integer) x * 10), SIX,
                        10, 20, 30, 40, 50, 60),
                Case.gives("six", flatMap("twice", x -> List.of(x, x)), SIX,
                        1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6),
                Case.gives("six", concat("seven and eight", list(7, 8)), SIX,
                        1, 2, 3, 4, 5, 6, 7, 8),
                Case.gives("six", take(3), SIX, 1, 2, 3),
                Case.gives("six", skip(2), SIX, 3, 4, 5, 6),
                Case.gives("six", take(-2), SIX, 5, 6),
                Case.gives("six", skip(-2), SIX, 5, 6),
                Case.gives("six", takeWhile("below 4", lessThan(4)), SIX, 1, 2, 3),
                Case.gives("six", takeUntil("equal 4", equalTo(4)), SIX, 1, 2, 3),
                Case.gives("six", skipWhile("below 4", lessThan(4)), SIX, 4, 5, 6),
                Case.gives("six", skipUntil("equal 4", equalTo(4)), SIX, 4, 5, 6));
    }

    private static List<Case> countCases() {
        List<Case> cases = new ArrayList<>();
        cases.add(Case.givesNothing("zero count", take(0), SIX));
        cases.add(Case.gives("zero count", skip(0), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.gives("one", take(1), SIX, 1));
        cases.add(Case.gives("one", skip(1), SIX, 2, 3, 4, 5, 6));
        cases.add(Case.gives("size", take(6), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.givesNothing("size", skip(6), SIX));
        cases.add(Case.gives("size plus one", take(7), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.givesNothing("size plus one", skip(7), SIX));
        cases.add(Case.gives("minus one", take(-1), SIX, 6));
        cases.add(Case.gives("minus one", skip(-1), SIX, 6));
        cases.add(Case.gives("minus size", take(-6), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.gives("minus size", skip(-6), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.gives("minus size minus one", take(-7), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.gives("minus size minus one", skip(-7), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.gives("min int", take(Integer.MIN_VALUE), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.gives("min int", skip(Integer.MIN_VALUE), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.gives("max int", take(Integer.MAX_VALUE), SIX, 1, 2, 3, 4, 5, 6));
        cases.add(Case.givesNothing("max int", skip(Integer.MAX_VALUE), SIX));
        cases.add(Case.gives("two items", take(-2), list(1, 2), 1, 2));
        cases.add(Case.gives("two items", skip(-5), list(1, 2), 1, 2));
        return cases;
    }

    private static List<Case> nullAndFalsyCases() {
        List<Case> cases = new ArrayList<>();
        Predicate<Object> notOne = x -> !Integer.valueOf(1).equals(x);
        cases.add(Case.gives("falsy values", filter("not one", notOne), FALSY,
                0, "", false, List.of(), null));
        cases.add(Case.gives("falsy values", reject("one", equalTo(1)), FALSY,
                0, "", false, List.of(), null));
        cases.add(Case.gives("falsy values", filter("always", ALWAYS), FALSY,
                0, "", false, List.of(), null, 1));
        cases.add(Case.gives("falsy values", take(3), FALSY, 0, "", false));
        cases.add(Case.gives("falsy values", skip(4), FALSY, null, 1));
        cases.add(Case.gives("null middle", filter("not null", NOT_NULL), NULL_MIDDLE, 1, 3));
        cases.add(Case.gives("null middle", reject("null", IS_NULL), NULL_MIDDLE, 1, 3));
        cases.add(Case.gives("null middle", filter("null", IS_NULL), NULL_MIDDLE,
                (Object) null));
        cases.add(Case.gives("null elements", map("null to text", x -> x == null ? "n" : x),
                NULL_PAIRS, "n", 1, "n", 2));
        cases.add(Case.gives("a null mapper result",
                map("null for two", x -> Integer.valueOf(2).equals(x) ? null : (Integer) x * 10),
                list(1, 2, 3), 10, null, 30));
        cases.add(Case.gives("null elements",
                flatMap("single", x -> Collections.singletonList(x)), NULL_PAIRS,
                null, 1, null, 2));
        cases.add(Case.gives("null elements", concat("null and two", list(null, 2)),
                list(null, 1), null, 1, null, 2));
        cases.add(Case.gives("null middle", take(2), NULL_MIDDLE, 1, null));
        cases.add(Case.gives("null middle", skip(1), NULL_MIDDLE, null, 3));
        cases.add(Case.gives("null middle", take(-2), NULL_MIDDLE, null, 3));
        cases.add(Case.gives("null middle", skip(-2), NULL_MIDDLE, null, 3));
        cases.add(Case.gives("null middle", take(10), NULL_MIDDLE, 1, null, 3));
        return cases;
    }

    private static List<Case> nullPredicateCases() {
        List<Case> cases = new ArrayList<>();
        cases.add(Case.gives("null middle", takeWhile("not null", NOT_NULL), NULL_MIDDLE, 1));
        cases.add(Case.gives("null middle", takeWhile("always", ALWAYS), NULL_MIDDLE,
                1, null, 3));
        cases.add(Case.gives("null middle", takeUntil("null", IS_NULL), NULL_MIDDLE, 1));
        cases.add(Case.gives("null middle", takeUntil("never", NEVER), NULL_MIDDLE,
                1, null, 3));
        cases.add(Case.gives("null middle", skipWhile("not null", NOT_NULL), NULL_MIDDLE,
                null, 3));
        cases.add(Case.gives("null middle", skipWhile("null", IS_NULL), NULL_MIDDLE,
                1, null, 3));
        cases.add(Case.gives("null middle", skipUntil("null", IS_NULL), NULL_MIDDLE, null, 3));
        cases.add(Case.gives("null middle", skipUntil("not null", NOT_NULL), NULL_MIDDLE,
                1, null, 3));
        cases.add(Case.gives("null first", takeWhile("null", IS_NULL), NULL_FIRST,
                (Object) null));
        cases.add(Case.gives("null first", takeUntil("not null", NOT_NULL), NULL_FIRST,
                (Object) null));
        cases.add(Case.gives("null first", skipWhile("null", IS_NULL), NULL_FIRST, 2, 3));
        cases.add(Case.gives("null first", skipUntil("not null", NOT_NULL), NULL_FIRST, 2, 3));
        cases.add(Case.givesNothing("null first", takeWhile("not null", NOT_NULL), NULL_FIRST));
        cases.add(Case.givesNothing("null first", skipWhile("always", ALWAYS), NULL_FIRST));
        return cases;
    }

    private static List<Case> predicateCases() {
        return List.of(
                Case.gives("six", filter("even", IS_EVEN), SIX, 2, 4, 6),
                Case.gives("three", reject("above 1", greaterThan(1)), list(1, 2, 3), 1),
                Case.gives("three", flatMap("odd only", x -> (Integer) x % 2 == 1
                        ? List.of(x) : List.of()), list(1, 2, 3), 1, 3),
                Case.gives("three", concat("nothing", List.of()), list(1, 2, 3), 1, 2, 3),
                Case.gives("three", concat("a seven", list(7)), list(1, 2, 3), 1, 2, 3, 7),
                Case.givesNothing("six", takeWhile("above 3", greaterThan(3)), SIX),
                Case.gives("six", takeUntil("always", NEVER), SIX, 1, 2, 3, 4, 5, 6),
                Case.givesNothing("six", skipWhile("always", ALWAYS), SIX),
                Case.givesNothing("six", skipUntil("never", NEVER), SIX));
    }

    private static List<Case> emptySourceCases() {
        List<Step> steps = List.of(
                filter("always", ALWAYS), reject("never", NEVER), map("same", x -> x),
                flatMap("single", x -> Collections.singletonList(x)),
                concat("nothing", List.of()), take(1), skip(1), take(-1), skip(-1),
                take(Integer.MIN_VALUE), skip(Integer.MAX_VALUE),
                takeWhile("always", ALWAYS), takeUntil("never", NEVER),
                skipWhile("never", NEVER), skipUntil("never", NEVER));
        List<Case> cases = new ArrayList<>();
        for (Step step : steps) {
            cases.add(Case.givesNothing("an empty source", step, EMPTY));
        }
        cases.add(Case.givesNothing("zero count on an empty source", take(0), EMPTY));
        cases.add(Case.givesNothing("zero count on an empty source", skip(0), EMPTY));
        cases.add(Case.gives("an empty source", concat("seven", list(7)), EMPTY, 7));
        return cases;
    }

    private static List<Case> allCases() {
        List<Case> cases = new ArrayList<>();
        cases.addAll(sixCases());
        cases.addAll(countCases());
        cases.addAll(nullAndFalsyCases());
        cases.addAll(nullPredicateCases());
        cases.addAll(predicateCases());
        cases.addAll(emptySourceCases());
        return cases;
    }

    private static void assertExpectedListed(Case row) {
        if (row.label().startsWith("empty result")) {
            assertTrue(row.expected().isEmpty(), () -> "expected list holds items: " + row.name());
        } else {
            assertFalse(row.expected().isEmpty(), () -> "expected list is empty: " + row.name());
        }
    }

    private static void assertParity(Case row) {
        assertExpectedListed(row);
        List<Object> eager = row.step().eager().apply(EnumerableList.of(row.source()));
        assertEquals(row.expected(), eager, () -> "eager result of " + row.name());
        List<Object> lazy = row.step().lazy()
                .apply(EnumerableList.of(row.source()).lazy()).toList();
        assertEquals(row.expected(), lazy, () -> "lazy result of " + row.name());
    }

    @TestFactory
    Stream<DynamicTest> lazyStepGivesTheItemsOfTheListCall() {
        return allCases().stream()
                .map(row -> dynamicTest(row.name(), () -> assertParity(row)));
    }

    @Test
    void identityStepFailsAStepSpecificAssertion() {
        Case wrong = Case.gives("six", identity(), SIX, 1, 2);

        assertThrows(AssertionError.class, () -> assertParity(wrong));
    }

    @Test
    void identityStepPassesWhenTheExpectedItemsAreTheSource() {
        Case same = Case.gives("six", identity(), SIX, 1, 2, 3, 4, 5, 6);

        assertParity(same);
    }

    @Test
    void emptyExpectationFailsForAStepThatGivesItems() {
        Case wrong = Case.givesNothing("six", take(3), SIX);

        assertThrows(AssertionError.class, () -> assertParity(wrong));
    }

    @TestFactory
    Stream<DynamicTest> removeAfterNextIsRefusedAndLeavesTheSourceAlone() {
        return sixCases().stream().map(row -> dynamicTest(row.name(), () -> {
            assertExpectedListed(row);
            List<Object> source = new ArrayList<>(SIX);
            Iterator<Object> iterator = row.step().lazy()
                    .apply(LazyEnumerable.from(source)).iterator();
            assertTrue(iterator.hasNext());
            iterator.next();

            assertThrows(UnsupportedOperationException.class, iterator::remove);

            assertEquals(SIX, source);
        }));
    }

    @TestFactory
    Stream<DynamicTest> hasNextTwiceReadsNothingMoreFromTheSource() {
        return sixCases().stream().map(row -> dynamicTest(row.name(), () -> {
            assertExpectedListed(row);
            PullCountingIterable<Object> source = new PullCountingIterable<>(SIX);
            Iterator<Object> iterator = row.step().lazy()
                    .apply(LazyEnumerable.from(source)).iterator();
            assertTrue(iterator.hasNext());
            int hasNextCalls = source.hasNextCalls();
            int nextCalls = source.nextCalls();
            int iteratorCalls = source.iteratorCalls();

            assertTrue(iterator.hasNext());

            assertEquals(hasNextCalls, source.hasNextCalls());
            assertEquals(nextCalls, source.nextCalls());
            assertEquals(iteratorCalls, source.iteratorCalls());
            assertEquals(row.expected().get(0), iterator.next());
        }));
    }

    @TestFactory
    Stream<DynamicTest> nextWithoutHasNextGivesTheSameItemsAndThenEnds() {
        return sixCases().stream().map(row -> dynamicTest(row.name(), () -> {
            assertExpectedListed(row);
            Iterator<Object> iterator = row.step().lazy()
                    .apply(LazyEnumerable.from(SIX)).iterator();
            List<Object> seen = new ArrayList<>();

            for (int i = 0; i < row.expected().size(); i++) {
                seen.add(iterator.next());
            }

            assertEquals(row.expected(), seen);
            assertThrows(NoSuchElementException.class, iterator::next);
        }));
    }
}
