// --- about start ---
// desc: Tests the eleven flat slicing calls and the newList hook they build their results with.
// --- about end ---
package org.aristonis.diwan.collection.list;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.counting;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.aristonis.diwan.collection.list.HookedListFixtures.HandWritten;
import org.aristonis.diwan.collection.list.HookedListFixtures.NullNewList;
import org.aristonis.diwan.collection.list.HookedListFixtures.Unreadable;
import org.junit.jupiter.api.Test;

class SlicingHookTest {

    private static final List<Integer> SOURCE = asList(1, 2, 3, 4, 5);

    private record Case<E>(
            String label,
            String member,
            UnaryOperator<EnumerableList<E>> call,
            List<E> expected) {
    }

    private record ErrorCase(
            String label,
            UnaryOperator<EnumerableList<Integer>> call,
            DiwanCollectionsErrorCode code,
            String argument,
            int value,
            String message) {
    }

    private static final class Plain<T> extends AbstractEnumerableList<T> {
        private final List<T> items;

        Plain(List<T> elements) {
            this.items = new ArrayList<>(elements);
        }

        @Override
        public T get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    private static final class Throwing<T> extends Counting<T> {
        Throwing(List<T> elements) {
            super(elements);
        }

        @Override
        protected EnumerableList<T> newList(List<T> elements) {
            throw new IllegalStateException("no result list");
        }
    }

    private static List<Case<Integer>> cases() {
        return asList(
                new Case<Integer>("take(2)", "take", l -> l.take(2), asList(1, 2)),
                new Case<Integer>("takeLast(2)", "takeLast", l -> l.takeLast(2), asList(4, 5)),
                new Case<Integer>("skip(3)", "skip", l -> l.skip(3), asList(4, 5)),
                new Case<Integer>("slice(1)", "slice", l -> l.slice(1), asList(2, 3, 4, 5)),
                new Case<Integer>("slice(1, 2)", "slice", l -> l.slice(1, 2), asList(2, 3)),
                new Case<Integer>("nth(2)", "nth", l -> l.nth(2), asList(1, 3, 5)),
                new Case<Integer>("nth(2, 1)", "nth", l -> l.nth(2, 1), asList(2, 4)),
                new Case<Integer>("forPage(2, 2)", "forPage", l -> l.forPage(2, 2),
                        asList(3, 4)),
                new Case<Integer>("takeUntil", "takeUntil", l -> l.takeUntil(x -> x == 3),
                        asList(1, 2)),
                new Case<Integer>("takeWhile", "takeWhile", l -> l.takeWhile(x -> x < 3),
                        asList(1, 2)),
                new Case<Integer>("skipUntil", "skipUntil", l -> l.skipUntil(x -> x == 3),
                        asList(3, 4, 5)),
                new Case<Integer>("skipWhile", "skipWhile", l -> l.skipWhile(x -> x < 3),
                        asList(3, 4, 5)));
    }

    private static List<Case<Integer>> emptyResultCases() {
        List<Integer> none = Collections.emptyList();
        return asList(
                new Case<Integer>("take(0)", "take", l -> l.take(0), none),
                new Case<Integer>("skip(10)", "skip", l -> l.skip(10), none),
                new Case<Integer>("slice(9)", "slice", l -> l.slice(9), none),
                new Case<Integer>("slice(1, 0)", "slice", l -> l.slice(1, 0), none),
                new Case<Integer>("nth(2, 9)", "nth", l -> l.nth(2, 9), none),
                new Case<Integer>("forPage(9, 2)", "forPage", l -> l.forPage(9, 2), none),
                new Case<Integer>("takeUntil", "takeUntil", l -> l.takeUntil(x -> x == 1), none),
                new Case<Integer>("takeWhile", "takeWhile", l -> l.takeWhile(x -> x > 9), none),
                new Case<Integer>("skipUntil", "skipUntil", l -> l.skipUntil(x -> x > 9), none),
                new Case<Integer>("skipWhile", "skipWhile", l -> l.skipWhile(x -> x > 0), none));
    }

    private static List<Case<Integer>> allCases() {
        List<Case<Integer>> all = new ArrayList<>(cases());
        all.addAll(emptyResultCases());
        return all;
    }

    private static List<Case<String>> nullElementCases() {
        return asList(
                new Case<String>("take(2)", "take", l -> l.take(2), asList("a", null)),
                new Case<String>("skip(1)", "skip", l -> l.skip(1), asList(null, "b")),
                new Case<String>("slice(1)", "slice", l -> l.slice(1), asList(null, "b")),
                new Case<String>("slice(1, 1)", "slice", l -> l.slice(1, 1),
                        Collections.<String>singletonList(null)),
                new Case<String>("nth(1)", "nth", l -> l.nth(1), asList("a", null, "b")),
                new Case<String>("nth(2, 1)", "nth", l -> l.nth(2, 1),
                        Collections.<String>singletonList(null)),
                new Case<String>("forPage(1, 2)", "forPage", l -> l.forPage(1, 2),
                        asList("a", null)),
                new Case<String>("takeUntil", "takeUntil", l -> l.takeUntil("b"::equals),
                        asList("a", null)),
                new Case<String>("takeWhile", "takeWhile", l -> l.takeWhile(x -> !"b".equals(x)),
                        asList("a", null)),
                new Case<String>("skipUntil", "skipUntil", l -> l.skipUntil(x -> x == null),
                        asList(null, "b")),
                new Case<String>("skipWhile", "skipWhile", l -> l.skipWhile("a"::equals),
                        asList(null, "b")));
    }

    private static List<ErrorCase> errorCases() {
        return asList(
                new ErrorCase("nth(0)", l -> l.nth(0), DiwanCollectionsErrorCode.STEP_TOO_SMALL,
                        "step", 0,
                        "diwan.collections.STEP_TOO_SMALL: nth step must be at least 1: 0"),
                new ErrorCase("nth(-1)", l -> l.nth(-1), DiwanCollectionsErrorCode.STEP_TOO_SMALL,
                        "step", -1,
                        "diwan.collections.STEP_TOO_SMALL: nth step must be at least 1: -1"),
                new ErrorCase("nth(0, 1)", l -> l.nth(0, 1),
                        DiwanCollectionsErrorCode.STEP_TOO_SMALL, "step", 0,
                        "diwan.collections.STEP_TOO_SMALL: nth step must be at least 1: 0"),
                new ErrorCase("forPage(1, 0)", l -> l.forPage(1, 0),
                        DiwanCollectionsErrorCode.SIZE_TOO_SMALL, "size", 0,
                        "diwan.collections.SIZE_TOO_SMALL: forPage perPage must be at least 1: 0"),
                new ErrorCase("forPage(1, -3)", l -> l.forPage(1, -3),
                        DiwanCollectionsErrorCode.SIZE_TOO_SMALL, "size", -3,
                        "diwan.collections.SIZE_TOO_SMALL: forPage perPage must be at least 1: "
                                + "-3"));
    }

    private static void assertReadOnly(List<?> result) {
        assertThrows(UnsupportedOperationException.class, () -> result.add(null));
    }

    private static void assertPlainReadOnlyResults(EnumerableList<Integer> receiver) {
        for (Case<Integer> c : allCases()) {
            EnumerableList<Integer> result = c.call().apply(receiver);

            assertEquals(c.expected(), result, c.label());
            assertNotSame(receiver, result, c.label());
            assertReadOnly(result);
        }
    }

    private static void assertErrors(EnumerableList<Integer> receiver) {
        for (ErrorCase c : errorCases()) {
            DiwanCollectionsException error =
                    assertThrows(DiwanCollectionsException.class, () -> c.call().apply(receiver),
                            c.label());

            assertEquals(c.code(), error.errorCode(), c.label());
            assertEquals(Map.of(c.argument(), c.value()), error.context(), c.label());
            assertEquals(c.message(), error.getMessage(), c.label());
        }
    }

    @Test
    void everyFlatCallOnACountingListGivesACountingList() {
        for (Case<Integer> c : allCases()) {
            Counting<Integer> receiver = counting(1, 2, 3, 4, 5);

            EnumerableList<Integer> result = c.call().apply(receiver);

            assertTrue(result instanceof Counting, c.label());
        }
    }

    @Test
    void everyFlatCallOnACountingListHasTheRightElements() {
        for (Case<Integer> c : allCases()) {
            Counting<Integer> receiver = counting(1, 2, 3, 4, 5);

            EnumerableList<Integer> result = c.call().apply(receiver);

            assertEquals(c.expected(), result, c.label());
        }
    }

    @Test
    void everyFlatCallCallsNewListOnceWithExactlyTheResultElements() {
        for (Case<Integer> c : allCases()) {
            Counting<Integer> receiver = counting(1, 2, 3, 4, 5);

            c.call().apply(receiver);

            assertEquals(1, receiver.newListCalls(), c.label());
            assertEquals(Collections.singletonList(c.expected()), receiver.received(),
                    c.label());
        }
    }

    @Test
    void everyFlatCallGivesANewListThatIsNotTheReceiver() {
        for (Case<Integer> c : allCases()) {
            Counting<Integer> receiver = counting(1, 2, 3, 4, 5);

            EnumerableList<Integer> result = c.call().apply(receiver);

            assertNotSame(receiver, result, c.label());
            assertEquals(SOURCE, new ArrayList<>(receiver), c.label());
        }
    }

    @Test
    void everyFlatCallGivesAReadOnlyList() {
        for (Case<Integer> c : allCases()) {
            Counting<Integer> receiver = counting(1, 2, 3, 4, 5);

            EnumerableList<Integer> result = c.call().apply(receiver);

            assertReadOnly(result);
        }
    }

    @Test
    void anEmptyResultStillCallsNewListOnce() {
        for (Case<Integer> c : emptyResultCases()) {
            Counting<Integer> receiver = counting(1, 2, 3, 4, 5);

            EnumerableList<Integer> result = c.call().apply(receiver);

            assertTrue(result.isEmpty(), c.label());
            assertEquals(1, receiver.newListCalls(), c.label());
            assertEquals(Collections.singletonList(Collections.<Integer>emptyList()),
                    receiver.received(), c.label());
        }
    }

    @Test
    void anEmptyReceiverStillCallsNewListOnceAndGivesAnEmptyResult() {
        for (Case<Integer> c : allCases()) {
            Counting<Integer> receiver = counting();

            EnumerableList<Integer> result = c.call().apply(receiver);

            assertTrue(result.isEmpty(), c.label());
            assertTrue(result instanceof Counting, c.label());
            assertEquals(1, receiver.newListCalls(), c.label());
            assertNotSame(receiver, result, c.label());
        }
    }

    @Test
    void twoCallsGiveTwoDifferentResultObjects() {
        for (Case<Integer> c : allCases()) {
            Counting<Integer> receiver = counting(1, 2, 3, 4, 5);

            EnumerableList<Integer> first = c.call().apply(receiver);
            EnumerableList<Integer> second = c.call().apply(receiver);

            assertNotSame(first, second, c.label());
            assertEquals(first, second, c.label());
            assertEquals(2, receiver.newListCalls(), c.label());
        }
    }

    @Test
    void everyFlatCallKeepsANullElement() {
        for (Case<String> c : nullElementCases()) {
            Counting<String> receiver = new Counting<>(asList("a", null, "b"));

            EnumerableList<String> result = c.call().apply(receiver);

            assertEquals(c.expected(), result, c.label());
            assertEquals(asList("a", null, "b"), new ArrayList<>(receiver), c.label());
        }
    }

    @Test
    void everyFlatCallOnAPlainListGivesAPlainReadOnlyList() {
        for (Case<Integer> c : allCases()) {
            EnumerableList<Integer> receiver = ints(1, 2, 3, 4, 5);

            EnumerableList<Integer> result = c.call().apply(receiver);

            assertEquals(c.expected(), result, c.label());
            assertNotSame(receiver, result, c.label());
            assertReadOnly(result);
            assertEquals(SOURCE, receiver, c.label());
        }
    }

    @Test
    void everyFlatCallOnAnEmptyPlainListGivesAnEmptyReadOnlyList() {
        for (Case<Integer> c : allCases()) {
            EnumerableList<Integer> receiver = EnumerableList.empty();

            EnumerableList<Integer> result = c.call().apply(receiver);

            assertTrue(result.isEmpty(), c.label());
            assertNotSame(receiver, result, c.label());
            assertReadOnly(result);
        }
    }

    @Test
    void everyFlatCallOnAHandWrittenListGivesAPlainReadOnlyList() {
        assertPlainReadOnlyResults(new HandWritten<>(SOURCE));
    }

    @Test
    void everyFlatCallOnASubclassWithoutNewListGivesAPlainReadOnlyList() {
        assertPlainReadOnlyResults(new Plain<>(SOURCE));
    }

    @Test
    void everyFlatCallRejectsANullNewListResult() {
        for (Case<Integer> c : allCases()) {
            NullNewList<Integer> receiver = new NullNewList<>(SOURCE);

            DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                    () -> c.call().apply(receiver), c.label());

            assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode(),
                    c.label());
            assertEquals(Map.of("member", c.member(), "argument", "newList"), error.context(),
                    c.label());
            assertEquals(1, receiver.newListCalls(), c.label());
        }
    }

    @Test
    void aNewListThatThrowsPropagatesUnchanged() {
        for (Case<Integer> c : allCases()) {
            Throwing<Integer> receiver = new Throwing<>(SOURCE);

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> c.call().apply(receiver), c.label());

            assertEquals("no result list", error.getMessage(), c.label());
        }
    }

    @Test
    void anArgumentErrorThrowsBeforeNewListIsCalled() {
        for (ErrorCase c : errorCases()) {
            Counting<Integer> receiver = counting(1, 2, 3, 4, 5);

            assertThrows(DiwanCollectionsException.class, () -> c.call().apply(receiver),
                    c.label());

            assertEquals(0, receiver.newListCalls(), c.label());
            assertEquals(SOURCE, new ArrayList<>(receiver), c.label());
        }
    }

    @Test
    void anArgumentErrorHasTheCodeContextAndMessageOnANonEmptyList() {
        assertErrors(ints(1, 2, 3, 4, 5));
    }

    @Test
    void anArgumentErrorHasTheCodeContextAndMessageOnAnEmptyList() {
        assertErrors(EnumerableList.empty());
    }

    @Test
    void anArgumentErrorIsThrownWithoutReadingTheList() {
        assertErrors(new Unreadable<>());
    }
}
