// --- about start ---
// desc: Tests that an operation on a plain list keeps its working list as the result.
// outline: Receiver, keep on a plain source, plain-list results, subclass results, a null newList,
//   chunkWhile closed runs, result survival, element-keeping results
// --- about end ---
package org.aristonis.diwan.collection.internal;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.RandomAccess;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.aristonis.diwan.collection.list.HookedListFixtures.NullNewList;
import org.aristonis.diwan.collection.list.ListBridge;
import org.aristonis.diwan.collection.list.Partition;
import org.junit.jupiter.api.Test;

class ListKeepPathTest {

    /** A subclass that does not override {@code newList}. */
    private static final class Receiver<T> extends AbstractEnumerableList<T> {

        private final List<T> items;

        Receiver(List<T> elements) {
            this.items = new ArrayList<>(elements);
        }

        List<T> items() {
            return items;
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

    private static EnumerableList<Integer> plain(int... values) {
        return HookedListFixtures.ints(values);
    }

    private static <T> void assertKept(List<T> expected, EnumerableList<T> result) {
        assertEquals(expected, result);
        assertThrows(UnsupportedOperationException.class, () -> result.add(null));
        assertSame(result, EnumerableList.of(result));
    }

    // --- keep on a plain source ---

    @Test
    void keepOnAPlainSourceReturnsTheWorkingListContentsReadOnly() {
        List<Integer> working = new ArrayList<>(asList(3, 4));

        EnumerableList<Integer> result = ListResults.keep(plain(1, 2), working, "member");

        assertEquals(asList(3, 4), result);
        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void keepOnAPlainSourceReturnsAListThatOfGivesBackUnchanged() {
        List<Integer> working = new ArrayList<>(asList(3, 4));

        EnumerableList<Integer> result = ListResults.keep(plain(1, 2), working, "member");

        assertSame(result, EnumerableList.of(result));
    }

    @Test
    void keepOnAPlainSourceReadsTheWorkingListWithoutACopy() {
        List<Integer> working = new ArrayList<>(asList(3, 4));
        EnumerableList<Integer> result = ListResults.keep(plain(1, 2), working, "member");

        working.add(5);

        assertEquals(3, result.size());
    }

    // --- results of operations on a plain list ---

    @Test
    void filterOnAPlainListKeepsTheMatchingElementsInOrder() {
        EnumerableList<Integer> result = plain(1, 2, 3, 4).filter(x -> x % 2 == 0);

        assertKept(asList(2, 4), result);
    }

    @Test
    void sortedByOnAPlainListKeepsTheSortedElements() {
        EnumerableList<Integer> result = plain(3, 1, 2).sortedBy(x -> x);

        assertKept(asList(1, 2, 3), result);
    }

    @Test
    void takeOnAPlainListKeepsTheFirstElements() {
        EnumerableList<Integer> result = plain(1, 2, 3).take(2);

        assertKept(asList(1, 2), result);
    }

    @Test
    void chunkOnAPlainListKeepsEveryPieceReadOnly() {
        EnumerableList<EnumerableList<Integer>> result = plain(1, 2, 3).chunk(2);

        assertEquals(asList(asList(1, 2), asList(3)), result);
        for (EnumerableList<Integer> piece : result) {
            assertKept(piece, piece);
        }
    }

    // --- groupBy on a plain list ---

    @Test
    void groupByOnAPlainListGivesReadOnlyGroupsThatOfGivesBackUnchanged() {
        EnumerableMap<Integer, EnumerableList<Integer>> groups =
                plain(1, 2, 3, 4).groupBy(x -> x % 2);

        assertKept(asList(1, 3), groups.get(1));
        assertKept(asList(2, 4), groups.get(0));
    }

    @Test
    void groupByResultIgnoresALaterChangeToTheReceiver() {
        List<Integer> working = new ArrayList<>(asList(1, 2, 3, 4));
        EnumerableMap<Integer, EnumerableList<Integer>> groups =
                ListResults.keep(plain(1, 2), working, "member").groupBy(x -> x % 2);
        Map<Integer, List<Integer>> expected = new LinkedHashMap<>();
        expected.put(1, asList(1, 3));
        expected.put(0, asList(2, 4));

        working.add(6);

        assertEquals(expected, groups);
    }

    // --- a subclass that does not override newList ---

    @Test
    void sortedByOnASubclassWithoutANewListOverrideReturnsANewList() {
        Receiver<Integer> receiver = new Receiver<>(asList(3, 1, 2));

        EnumerableList<Integer> result = receiver.sortedBy(x -> x);

        assertEquals(asList(1, 2, 3), result);
        assertNotSame(receiver, result);
    }

    @Test
    void reverseOnASubclassWithoutANewListOverrideReturnsANewList() {
        Receiver<Integer> receiver = new Receiver<>(asList(1, 2, 3));

        EnumerableList<Integer> result = receiver.reverse();

        assertEquals(asList(3, 2, 1), result);
        assertNotSame(receiver, result);
    }

    // --- a result does not change when the receiver changes ---

    @Test
    void sortedByResultIgnoresALaterChangeToTheReceiver() {
        Receiver<Integer> receiver = new Receiver<>(asList(3, 1, 2));
        EnumerableList<Integer> result = receiver.sortedBy(x -> x);

        receiver.items().add(0);
        receiver.items().set(0, 9);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void reverseResultIgnoresALaterChangeToTheReceiver() {
        Receiver<Integer> receiver = new Receiver<>(asList(1, 2, 3));
        EnumerableList<Integer> result = receiver.reverse();

        receiver.items().add(4);
        receiver.items().set(0, 9);

        assertEquals(asList(3, 2, 1), result);
    }

    @Test
    void fullRangeTakeResultIgnoresALaterChangeToTheReceiver() {
        Receiver<Integer> receiver = new Receiver<>(asList(1, 2, 3));
        EnumerableList<Integer> result = receiver.take(3);

        receiver.items().add(4);
        receiver.items().set(0, 9);

        assertEquals(asList(1, 2, 3), result);
    }

    // --- a result on a plain list is random access ---

    @Test
    void filterResultOnAPlainListIsRandomAccess() {
        EnumerableList<Integer> result = plain(1, 2, 3, 4).filter(x -> x % 2 == 0);

        assertTrue(result instanceof RandomAccess);
    }

    // --- a null from newList ---

    @Test
    void aNullNewListResultFailsWithNullCallbackResultNamingFilterAndNewList() {
        NullNewList<Integer> source = new NullNewList<>(asList(1, 2));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> ListResults.keep(source, new ArrayList<>(asList(1)), "filter"));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "filter", "argument", "newList"), error.context());
    }

    // --- chunkWhile closed runs ---

    @Test
    void chunkWhileKeepsClosedRunsAndTheViewTheTestKeptUnchanged() {
        List<List<Integer>> views = new ArrayList<>();

        EnumerableList<EnumerableList<Integer>> result = plain(1, 2, 4, 5).chunkWhile(
                (element, view) -> {
                    views.add(view);
                    return element - view.get(view.size() - 1) == 1;
                });

        assertEquals(asList(asList(1, 2), asList(4, 5)), result);
        assertEquals(asList(1, 2), views.get(0));
    }

    @Test
    void chunkWhileKeepsEveryViewAsItsRunAndLaterRunsDoNotChangeAnEarlierView() {
        List<List<Integer>> views = new ArrayList<>();

        EnumerableList<EnumerableList<Integer>> result = plain(1, 2, 4, 5, 9).chunkWhile(
                (element, view) -> {
                    views.add(view);
                    return element - view.get(view.size() - 1) == 1;
                });

        assertEquals(asList(1, 2), result.get(0));
        assertEquals(asList(1, 2), views.get(0));
        assertEquals(asList(4, 5), views.get(2));
        assertEquals(asList(asList(1, 2), asList(4, 5), asList(9)), result);
    }

    // --- keeping rejects null ---

    @Test
    void keepingRejectsNullWithANamedNullPointerException() {
        NullPointerException error = assertThrows(NullPointerException.class,
                () -> ListBridge.keeping(null));

        assertEquals("elements", error.getMessage());
    }

    // --- element-keeping results keep their content ---

    @Test
    void sortedByKeepsTheElementsSorted() {
        assertEquals(asList(1, 2, 3), plain(2, 3, 1).sortedBy(x -> x));
    }

    @Test
    void uniqueKeepsTheFirstOfEachElement() {
        assertEquals(asList(1, 2, 3), plain(1, 2, 1, 3, 2).unique());
    }

    @Test
    void duplicatesKeepsTheRepeatedElements() {
        assertEquals(asList(2, 3), plain(1, 2, 2, 3, 3).duplicates());
    }

    @Test
    void diffKeepsTheElementsNotInTheOther() {
        assertEquals(asList(1, 3), plain(1, 2, 3, 4).diff(asList(2, 4)));
    }

    @Test
    void intersectionKeepsTheElementsInTheOther() {
        assertEquals(asList(2, 4), plain(1, 2, 3, 4).intersection(asList(2, 4, 6)));
    }

    @Test
    void filterKeepsTheMatchingElements() {
        assertEquals(asList(1, 3), plain(1, 2, 3, 4).filter(x -> x % 2 == 1));
    }

    @Test
    void rejectDropsTheMatchingElements() {
        assertEquals(asList(2, 4), plain(1, 2, 3, 4).reject(x -> x % 2 == 1));
    }

    @Test
    void concatAppendsTheItems() {
        assertEquals(asList(1, 2, 3, 4), plain(1, 2).concat(asList(3, 4)));
    }

    @Test
    void reverseReversesTheOrder() {
        assertEquals(asList(3, 2, 1), plain(1, 2, 3).reverse());
    }

    @Test
    void partitionSplitsIntoPassedAndFailed() {
        Partition<Integer> parts = plain(1, 2, 3, 4).partition(x -> x > 2);

        assertEquals(asList(3, 4), parts.passed());
        assertEquals(asList(1, 2), parts.failed());
    }

    @Test
    void takeKeepsTheFirstElements() {
        assertEquals(asList(1, 2), plain(1, 2, 3).take(2));
    }

    @Test
    void skipDropsTheFirstElements() {
        assertEquals(asList(3, 4), plain(1, 2, 3, 4).skip(2));
    }

    @Test
    void sliceKeepsTheRequestedRange() {
        assertEquals(asList(2, 3), plain(1, 2, 3, 4).slice(1, 2));
    }

    @Test
    void takeUntilKeepsTheElementsBeforeTheFirstMatch() {
        assertEquals(asList(1, 2), plain(1, 2, 3, 4).takeUntil(x -> x == 3));
    }

    @Test
    void skipWhileDropsTheElementsWhileTheyMatch() {
        assertEquals(asList(2, 3), plain(1, 1, 2, 3).skipWhile(x -> x == 1));
    }

    @Test
    void chunkSplitsIntoPiecesOfTheSize() {
        assertEquals(asList(asList(1, 2), asList(3, 4)), plain(1, 2, 3, 4).chunk(2));
    }

    @Test
    void slidingBuildsOverlappingWindows() {
        assertEquals(asList(asList(1, 2), asList(2, 3)), plain(1, 2, 3).sliding(2));
    }

    @Test
    void modeKeepsTheMostFrequentElements() {
        assertEquals(asList(2, 3), plain(1, 2, 2, 3, 3).mode());
    }
}
