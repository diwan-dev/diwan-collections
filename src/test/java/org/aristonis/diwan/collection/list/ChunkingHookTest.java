// --- about start ---
// desc: Tests the six nested operations: inner lists go through newList, the outer list is plain.
// outline: Chunking, Plain, cases, error cases, hook tests, plain-list tests, argument error tests
// --- about end ---
package org.aristonis.diwan.collection.list;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.aristonis.diwan.collection.list.HookedListFixtures.HandWritten;
import org.aristonis.diwan.collection.list.HookedListFixtures.NullNewList;
import org.aristonis.diwan.collection.list.HookedListFixtures.Unreadable;
import org.junit.jupiter.api.Test;

class ChunkingHookTest {

    private static final List<Integer> TEN = asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

    private interface Operation
            extends Function<EnumerableList<Integer>, EnumerableList<EnumerableList<Integer>>> {
    }

    private static final class Chunking {
        final String member;
        final Operation operation;
        final int[][] expected;

        Chunking(String member, Operation operation, int[][] expected) {
            this.member = member;
            this.operation = operation;
            this.expected = expected;
        }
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

    private static final class Reversing<T> extends AbstractEnumerableList<T> {
        private final List<T> items;

        Reversing(List<T> elements) {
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

        @Override
        protected EnumerableList<T> newList(List<T> elements) {
            Collections.reverse(elements);
            return new Reversing<>(elements);
        }
    }

    private static final class Failing {
        final String member;
        final String key;
        final int value;
        final Operation operation;

        Failing(String member, String key, int value, Operation operation) {
            this.member = member;
            this.key = key;
            this.value = value;
            this.operation = operation;
        }
    }

    private static List<Chunking> cases() {
        return asList(
                new Chunking("chunk", list -> list.chunk(3),
                        new int[][] {{1, 2, 3}, {4, 5, 6}, {7, 8, 9}, {10}}),
                new Chunking("chunkWhile",
                        list -> list.chunkWhile((element, chunk) -> element == null
                                || element % 4 != 0),
                        new int[][] {{1, 2, 3}, {4, 5, 6, 7}, {8, 9, 10}}),
                new Chunking("chunkBy",
                        list -> list.chunkBy(element -> element == null ? 0 : element / 4),
                        new int[][] {{1, 2, 3}, {4, 5, 6, 7}, {8, 9, 10}}),
                new Chunking("split", list -> list.split(3),
                        new int[][] {{1, 2, 3, 4}, {5, 6, 7}, {8, 9, 10}}),
                new Chunking("splitIn", list -> list.splitIn(3),
                        new int[][] {{1, 2, 3, 4}, {5, 6, 7, 8}, {9, 10}}),
                new Chunking("sliding", list -> list.sliding(2),
                        new int[][] {{1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 7}, {7, 8},
                            {8, 9}, {9, 10}}),
                new Chunking("sliding", list -> list.sliding(4, 3),
                        new int[][] {{1, 2, 3, 4}, {4, 5, 6, 7}, {7, 8, 9, 10}}));
    }

    private static List<Failing> failures() {
        return asList(
                new Failing("chunk", "size", 0, list -> list.chunk(0)),
                new Failing("chunk", "size", -1, list -> list.chunk(-1)),
                new Failing("split", "groups", 0, list -> list.split(0)),
                new Failing("splitIn", "groups", 0, list -> list.splitIn(0)),
                new Failing("sliding", "size", 0, list -> list.sliding(0)),
                new Failing("sliding", "size", 0, list -> list.sliding(0, 0)),
                new Failing("sliding", "step", 0, list -> list.sliding(2, 0)));
    }

    private static List<Integer> asInts(int[] values) {
        List<Integer> result = new ArrayList<>();
        for (int value : values) {
            result.add(value);
        }
        return result;
    }

    private static List<List<Integer>> expectedLists(Chunking chunking) {
        List<List<Integer>> result = new ArrayList<>();
        for (int[] inner : chunking.expected) {
            result.add(asInts(inner));
        }
        return result;
    }

    private static Counting<Integer> tenCounting() {
        return new Counting<>(TEN);
    }

    // --- the outer list ---

    @Test
    void outerListIsNotTheHookedSubclassAndIsReadOnly() {
        for (Chunking chunking : cases()) {
            Counting<Integer> receiver = tenCounting();

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            assertFalse(result instanceof Counting, chunking.member);
            assertThrows(UnsupportedOperationException.class,
                    () -> result.add(HookedListFixtures.ints(1)), chunking.member);
            assertEquals(chunking.expected.length, result.size(), chunking.member);
        }
    }

    @Test
    void resultIsNotTheReceiverAndTheReceiverIsUnchanged() {
        for (Chunking chunking : cases()) {
            Counting<Integer> receiver = tenCounting();

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            assertNotSame(receiver, result, chunking.member);
            assertEquals(TEN, new ArrayList<>(receiver), chunking.member);
        }
    }

    // --- the inner lists ---

    @Test
    void everyInnerListIsACountingListWithTheRightElements() {
        for (Chunking chunking : cases()) {
            Counting<Integer> receiver = tenCounting();

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            List<List<Integer>> expected = expectedLists(chunking);
            assertEquals(expected.size(), result.size(), chunking.member);
            for (int i = 0; i < expected.size(); i++) {
                assertTrue(result.get(i) instanceof Counting, chunking.member);
                assertEquals(expected.get(i), result.get(i), chunking.member);
            }
        }
    }

    @Test
    void newListIsCalledOncePerInnerList() {
        for (Chunking chunking : cases()) {
            Counting<Integer> receiver = tenCounting();

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            assertEquals(result.size(), receiver.newListCalls(), chunking.member);
            assertEquals(chunking.expected.length, receiver.newListCalls(), chunking.member);
        }
    }

    @Test
    void newListReceivesTheInnerContentsInOuterListOrder() {
        for (Chunking chunking : cases()) {
            Counting<Integer> receiver = tenCounting();

            chunking.operation.apply(receiver);

            assertEquals(expectedLists(chunking), receiver.received(), chunking.member);
        }
    }

    @Test
    void everyInnerListIsADifferentObject() {
        for (Chunking chunking : cases()) {
            Counting<Integer> receiver = tenCounting();

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            for (int i = 0; i < result.size(); i++) {
                for (int j = i + 1; j < result.size(); j++) {
                    assertNotSame(result.get(i), result.get(j), chunking.member);
                }
                assertNotSame(receiver, result.get(i), chunking.member);
            }
        }
    }

    @Test
    void innerListsOfAHookedReceiverAreReadOnly() {
        for (Chunking chunking : cases()) {
            Counting<Integer> receiver = tenCounting();

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            for (EnumerableList<Integer> inner : result) {
                assertThrows(UnsupportedOperationException.class, () -> inner.add(1),
                        chunking.member);
            }
        }
    }

    // --- null elements and empty receivers ---

    @Test
    void aNullElementIsKeptInAnInnerList() {
        for (Chunking chunking : cases()) {
            Counting<Integer> receiver =
                    new Counting<>(asList(1, null, 3, 4, 5, 6, 7, 8, 9, 10));

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            boolean isNullKept = false;
            for (EnumerableList<Integer> inner : result) {
                isNullKept = isNullKept || inner.contains(null);
            }
            assertTrue(isNullKept, chunking.member);
        }
    }

    @Test
    void anEmptyReceiverGivesAnEmptyResultAndNoNewListCall() {
        for (Chunking chunking : cases()) {
            Counting<Integer> receiver = new Counting<>(new ArrayList<Integer>());

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            assertEquals(new ArrayList<>(), result, chunking.member);
            assertEquals(0, receiver.newListCalls(), chunking.member);
        }
    }

    @Test
    void aReceiverShorterThanTheWindowGivesAnEmptyResultAndNoNewListCall() {
        Counting<Integer> receiver = HookedListFixtures.counting(1, 2);

        EnumerableList<EnumerableList<Integer>> result = receiver.sliding(3);

        assertEquals(new ArrayList<>(), result);
        assertEquals(0, receiver.newListCalls());
    }

    // --- a null from newList ---

    @Test
    void aNullNewListResultFailsWithNullCallbackResultNamingTheMethod() {
        for (Chunking chunking : cases()) {
            NullNewList<Integer> receiver = new NullNewList<>(TEN);

            DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                    () -> chunking.operation.apply(receiver), chunking.member);

            assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
            assertEquals(Map.of("member", chunking.member, "argument", "newList"),
                    error.context(), chunking.member);
            assertTrue(error.getMessage()
                    .startsWith("diwan.collections.NULL_CALLBACK_RESULT: "), chunking.member);
            assertEquals(TEN, new ArrayList<>(receiver), chunking.member);
        }
    }

    // --- a plain or hand-written receiver ---

    @Test
    void aPlainReceiverGivesPlainReadOnlyInnerLists() {
        for (Chunking chunking : cases()) {
            EnumerableList<Integer> receiver =
                    HookedListFixtures.ints(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            assertPlainReadOnly(chunking, result);
        }
    }

    @Test
    void aHandWrittenReceiverGivesPlainReadOnlyOuterAndInnerLists() {
        for (Chunking chunking : cases()) {
            EnumerableList<Integer> receiver = new HandWritten<>(TEN);

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            assertPlainReadOnly(chunking, result);
            assertEquals(TEN, new ArrayList<>(receiver), chunking.member);
        }
    }

    @Test
    void anAbstractListWithoutANewListOverrideGivesPlainReadOnlyOuterAndInnerLists() {
        for (Chunking chunking : cases()) {
            EnumerableList<Integer> receiver = new Plain<>(TEN);

            EnumerableList<EnumerableList<Integer>> result = chunking.operation.apply(receiver);

            assertPlainReadOnly(chunking, result);
            assertEquals(TEN, new ArrayList<>(receiver), chunking.member);
        }
    }

    private static void assertPlainReadOnly(
            Chunking chunking, EnumerableList<EnumerableList<Integer>> result) {
        List<List<Integer>> expected = expectedLists(chunking);
        assertEquals(expected.size(), result.size(), chunking.member);
        assertThrows(UnsupportedOperationException.class,
                () -> result.add(HookedListFixtures.ints(1)), chunking.member);
        for (int i = 0; i < expected.size(); i++) {
            EnumerableList<Integer> inner = result.get(i);
            assertEquals(expected.get(i), inner, chunking.member);
            assertFalse(inner instanceof Counting, chunking.member);
            assertThrows(UnsupportedOperationException.class, () -> inner.add(1),
                    chunking.member);
        }
    }

    // --- a hook that changes its argument ---

    @Test
    void slidingWindowsKeepTheirOwnElementsWhenNewListReversesItsArgument() {
        Reversing<Integer> receiver = new Reversing<>(asList(1, 2, 3));

        EnumerableList<EnumerableList<Integer>> result = receiver.sliding(2);

        assertEquals(2, result.size());
        assertEquals(asList(2, 1), result.get(0));
        assertEquals(asList(3, 2), result.get(1));
    }

    @Test
    void chunksKeepTheirOwnElementsWhenNewListReversesItsArgument() {
        Reversing<Integer> receiver = new Reversing<>(asList(1, 2, 3));

        EnumerableList<EnumerableList<Integer>> result = receiver.chunk(2);

        assertEquals(2, result.size());
        assertEquals(asList(2, 1), result.get(0));
        assertEquals(asList(3), result.get(1));
    }

    // --- wrong arguments ---

    @Test
    void aWrongArgumentFailsOnANonEmptyList() {
        for (Failing failing : failures()) {
            Counting<Integer> receiver = tenCounting();

            assertArgumentError(failing, receiver);

            assertEquals(0, receiver.newListCalls(), failing.member);
            assertEquals(TEN, new ArrayList<>(receiver), failing.member);
        }
    }

    @Test
    void aWrongArgumentFailsOnAnEmptyList() {
        for (Failing failing : failures()) {
            assertArgumentError(failing, EnumerableList.<Integer>empty());
        }
    }

    @Test
    void aWrongArgumentFailsBeforeTheListIsRead() {
        for (Failing failing : failures()) {
            assertArgumentError(failing, new Unreadable<Integer>());
        }
    }

    private static void assertArgumentError(Failing failing, EnumerableList<Integer> receiver) {
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> failing.operation.apply(receiver), failing.member + " " + failing.key);

        DiwanCollectionsErrorCode code = failing.key.equals("groups")
                ? DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL
                : failing.key.equals("step")
                        ? DiwanCollectionsErrorCode.STEP_TOO_SMALL
                        : DiwanCollectionsErrorCode.SIZE_TOO_SMALL;
        assertEquals(code, error.errorCode());
        assertEquals(Map.of(failing.key, failing.value), error.context());
        assertEquals("diwan.collections." + code.name() + ": " + failing.member + " "
                + failing.key + " must be at least 1: " + failing.value, error.getMessage());
    }
}
