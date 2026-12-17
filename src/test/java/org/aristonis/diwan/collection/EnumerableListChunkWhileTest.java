// --- about start ---
// desc: Tests chunkWhile(test).
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListChunkWhileTest {

    private static EnumerableList<String> letters(String... items) {
        return HookedListFixtures.strings(items);
    }

    // Documented examples

    @Test
    void chunkWhileGroupsRunsOfEqualLetters() {
        EnumerableList<String> list = letters("A", "A", "B", "B", "C", "C", "C");

        EnumerableList<EnumerableList<String>> result =
                list.chunkWhile((value, chunk) -> value.equals(chunk.get(chunk.size() - 1)));

        assertEquals(3, result.size());
        assertEquals(asList("A", "A"), result.get(0));
        assertEquals(asList("B", "B"), result.get(1));
        assertEquals(asList("C", "C", "C"), result.get(2));
    }

    @Test
    void chunkWhileGroupsRunsOfConsecutiveNumbers() {
        EnumerableList<Integer> list = HookedListFixtures.ints(
                1, 4, 9, 10, 11, 12, 15, 16, 19, 20, 21);

        EnumerableList<EnumerableList<Integer>> result =
                list.chunkWhile((value, chunk) -> value == chunk.get(chunk.size() - 1) + 1);

        assertEquals(5, result.size());
        assertEquals(asList(1), result.get(0));
        assertEquals(asList(4), result.get(1));
        assertEquals(asList(9, 10, 11, 12), result.get(2));
        assertEquals(asList(15, 16), result.get(3));
        assertEquals(asList(19, 20, 21), result.get(4));
    }

    // Extremes

    @Test
    void chunkWhileDoesNotCallTheTestForTheFirstElement() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3, 4);
        int[] calls = {0};

        list.chunkWhile((value, chunk) -> {
            calls[0]++;
            return true;
        });

        assertEquals(3, calls[0]);
    }

    @Test
    void chunkWhileOnAnEmptyListGivesNoChunks() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<EnumerableList<Integer>> result = list.chunkWhile((value, chunk) -> true);

        assertTrue(result.isEmpty());
    }

    @Test
    void chunkWhileOnOneElementGivesOneChunkWithoutCallingTheTest() {
        EnumerableList<Integer> list = HookedListFixtures.ints(7);
        int[] calls = {0};

        EnumerableList<EnumerableList<Integer>> result = list.chunkWhile((value, chunk) -> {
            calls[0]++;
            return false;
        });

        assertEquals(1, result.size());
        assertEquals(asList(7), result.get(0));
        assertEquals(0, calls[0]);
    }

    @Test
    void chunkWhileWithAnAlwaysFalseTestGivesOneListPerElement() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3);

        EnumerableList<EnumerableList<Integer>> result = list.chunkWhile((value, chunk) -> false);

        assertEquals(3, result.size());
        assertEquals(asList(1), result.get(0));
        assertEquals(asList(2), result.get(1));
        assertEquals(asList(3), result.get(2));
    }

    @Test
    void chunkWhileWithAnAlwaysTrueTestGivesOneList() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3);

        EnumerableList<EnumerableList<Integer>> result = list.chunkWhile((value, chunk) -> true);

        assertEquals(1, result.size());
        assertEquals(asList(1, 2, 3), result.get(0));
    }

    // The chunk argument

    @Test
    void chunkWhileGivesTheTestAChunkThatRejectsChanges() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2);
        List<Boolean> rejected = new ArrayList<>();

        list.chunkWhile((value, chunk) -> {
            try {
                chunk.add(99);
                rejected.add(false);
            } catch (UnsupportedOperationException expected) {
                rejected.add(true);
            }
            return true;
        });

        assertEquals(asList(true), rejected);
    }

    @Test
    void chunkWhileLeavesTheChunkUnchangedAfterARejectedChange() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2);

        EnumerableList<EnumerableList<Integer>> result = list.chunkWhile((value, chunk) -> {
            assertThrows(UnsupportedOperationException.class, () -> chunk.add(99));
            return true;
        });

        assertEquals(asList(1, 2), result.get(0));
    }

    @Test
    void chunkWhileGivesTheTestAChunkThatGrowsWithTheChunk() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3, 4);
        List<Integer> sizes = new ArrayList<>();

        list.chunkWhile((value, chunk) -> {
            sizes.add(chunk.size());
            return true;
        });

        assertEquals(asList(1, 2, 3), sizes);
    }

    @Test
    void chunkWhileStartsTheChunkSizeOverAfterAChunkCloses() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 10, 11, 12);
        List<Integer> sizes = new ArrayList<>();

        list.chunkWhile((value, chunk) -> {
            sizes.add(chunk.size());
            return value < 5 == chunk.get(0) < 5;
        });

        assertEquals(asList(1, 2, 1, 2), sizes);
    }

    @Test
    void chunkWhileKeepsAViewOfTheFirstChunkEqualToTheFinishedFirstChunk() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 10, 11);
        List<List<Integer>> views = new ArrayList<>();

        EnumerableList<EnumerableList<Integer>> result = list.chunkWhile((value, chunk) -> {
            views.add(chunk);
            return value < 5 == chunk.get(0) < 5;
        });

        assertEquals(asList(1, 2), views.get(0));
        assertEquals(result.get(0), views.get(0));
        assertEquals(asList(1, 2), views.get(1));
        assertEquals(asList(10, 11), views.get(2));
        assertEquals(result.get(1), views.get(2));
    }

    // Nulls, errors, receiver and results

    @Test
    void chunkWhilePassesANullElementToTheTestAndKeepsIt() {
        EnumerableList<String> list = letters("a", null, "b");
        List<String> seen = new ArrayList<>();

        EnumerableList<EnumerableList<String>> result = list.chunkWhile((value, chunk) -> {
            seen.add(value);
            return value == null;
        });

        assertEquals(asList(null, "b"), seen);
        assertEquals(2, result.size());
        assertEquals(asList("a", null), result.get(0));
        assertEquals(asList("b"), result.get(1));
    }

    @Test
    void chunkWhileLetsAThrowingTestPassThroughAndLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3);
        IllegalStateException failure = new IllegalStateException("boom");

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> list.chunkWhile((value, chunk) -> {
                    throw failure;
                }));

        assertEquals(failure, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void chunkWhileLeavesTheReceiverUnchangedAndReturnsAnotherInstance() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 5);

        EnumerableList<EnumerableList<Integer>> result =
                list.chunkWhile((value, chunk) -> value == chunk.get(chunk.size() - 1) + 1);

        assertNotSame(list, result);
        assertEquals(asList(1, 2, 5), list);
    }

    @Test
    void chunkWhileReturnsAReadOnlyOuterListAndReadOnlyInnerLists() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 5);

        EnumerableList<EnumerableList<Integer>> result =
                list.chunkWhile((value, chunk) -> value == chunk.get(chunk.size() - 1) + 1);

        EnumerableList<Integer> extra = HookedListFixtures.ints(9);
        assertThrows(UnsupportedOperationException.class, () -> result.add(extra));
        assertThrows(UnsupportedOperationException.class, () -> result.get(0).add(9));
    }

    @Test
    void chunkWhileOnASubclassGivesDistinctInnerListsOfTheSubclass() {
        Counting<Integer> list = HookedListFixtures.counting(1, 2, 5, 6);

        EnumerableList<EnumerableList<Integer>> result =
                list.chunkWhile((value, chunk) -> value == chunk.get(chunk.size() - 1) + 1);

        assertEquals(2, result.size());
        assertNotSame(result.get(0), result.get(1));
        assertEquals(asList(1, 2), result.get(0));
        assertEquals(asList(5, 6), result.get(1));
        assertTrue(list.newListCalls() >= 2);
    }
}
