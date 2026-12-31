// --- about start ---
// desc: Tests shuffled() and shuffled(random).
// outline: seeded order, unseeded order, receiver, null elements, null Random, hooks
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.aristonis.diwan.collection.list.HookedListFixtures.NullNewList;
import org.junit.jupiter.api.Test;

class EnumerableListShuffledTest {

    private static final List<Integer> ONE_TO_TEN = asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

    private static EnumerableList<Integer> oneToTen() {
        return EnumerableList.of(new ArrayList<>(ONE_TO_TEN));
    }

    private static EnumerableList<String> letters() {
        List<String> all = new ArrayList<>();
        for (char c = 'a'; c <= 'z'; c++) {
            all.add(String.valueOf(c));
        }
        return EnumerableList.of(all);
    }

    private static <T> void assertReadOnly(EnumerableList<T> list, T element) {
        assertThrows(UnsupportedOperationException.class, () -> list.add(element));
        assertThrows(UnsupportedOperationException.class, () -> list.set(0, element));
        assertThrows(UnsupportedOperationException.class, () -> list.remove(0));
        assertThrows(UnsupportedOperationException.class, list::clear);
        assertThrows(UnsupportedOperationException.class, () -> list.sort(null));
    }

    // Seeded order

    @Test
    void shuffledWithSeed42GivesTheSeededOrder() {
        EnumerableList<Integer> list = oneToTen();

        EnumerableList<Integer> result = list.shuffled(new Random(42));

        assertEquals(asList(5, 7, 3, 2, 8, 10, 9, 6, 4, 1), result);
    }

    @Test
    void shuffledWithSeed43GivesAnotherSeededOrder() {
        EnumerableList<Integer> list = oneToTen();

        EnumerableList<Integer> result = list.shuffled(new Random(43));

        assertEquals(asList(5, 8, 3, 1, 2, 6, 4, 10, 9, 7), result);
        assertNotEquals(list.shuffled(new Random(42)), result);
    }

    @Test
    void shuffledWithTheSameSeedTwiceGivesEqualLists() {
        EnumerableList<Integer> list = oneToTen();

        EnumerableList<Integer> first = list.shuffled(new Random(7));
        EnumerableList<Integer> second = list.shuffled(new Random(7));

        assertEquals(first, second);
        assertNotSame(first, second);
    }

    @Test
    void shuffledOfFiveLettersWithSeed42GivesTheSeededOrder() {
        EnumerableList<String> list = EnumerableList.of(asList("a", "b", "c", "d", "e"));

        EnumerableList<String> result = list.shuffled(new Random(42));

        assertEquals(asList("b", "c", "d", "e", "a"), result);
    }

    @Test
    void shuffledUsesTheGivenRandomAndAdvancesIt() {
        Random random = new Random(42);

        oneToTen().shuffled(random);

        assertEquals(93, random.nextInt(1000));
    }

    // Unseeded order

    @Test
    void shuffledOfTwentySixLettersDiffersFromTheSourceForASeed() {
        EnumerableList<String> list = letters();

        EnumerableList<String> result = list.shuffled(new Random(42));

        assertNotEquals(new ArrayList<>(list), new ArrayList<>(result));
    }

    // The two checks below fail only when shuffles of 26 items repeat an order (odds about 1 in
    // 26!), so they are not flaky.

    @Test
    void unseededShuffledCallsAreNotAllEqualToEachOther() {
        EnumerableList<String> list = letters();

        EnumerableList<String> first = list.shuffled();
        EnumerableList<String> second = list.shuffled();
        EnumerableList<String> third = list.shuffled();

        assertTrue(!first.equals(second) || !second.equals(third));
    }

    @Test
    void unseededShuffledIsNotEqualToTheSourceInAtLeastOneOfThreeCalls() {
        EnumerableList<String> list = letters();
        List<String> source = new ArrayList<>(list);

        boolean isDifferent = false;
        for (int i = 0; i < 3; i++) {
            isDifferent = isDifferent || !source.equals(new ArrayList<>(list.shuffled()));
        }

        assertTrue(isDifferent);
    }

    @Test
    void unseededShuffledKeepsTheSameElementsAndReadOnly() {
        EnumerableList<Integer> list = oneToTen();
        List<Integer> snapshot = new ArrayList<>(list);

        EnumerableList<Integer> result = list.shuffled();

        List<Integer> sorted = new ArrayList<>(result);
        Collections.sort(sorted);
        assertEquals(ONE_TO_TEN, sorted);
        assertEquals(snapshot, new ArrayList<>(list));
        assertReadOnly(result, 99);
    }

    // Content

    @Test
    void shuffledKeepsDuplicatesAsTheSameMultiset() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 1, 2, 2, 3));

        EnumerableList<Integer> result = list.shuffled(new Random(5));

        List<Integer> sorted = new ArrayList<>(result);
        Collections.sort(sorted);
        assertEquals(asList(1, 1, 2, 2, 3), sorted);
        assertEquals(5, result.size());
    }

    @Test
    void shuffledKeepsNullElements() {
        EnumerableList<String> list = EnumerableList.of(asList(null, "a", null, "b"));

        EnumerableList<String> result = list.shuffled(new Random(42));

        assertEquals(asList("b", "a", null, null), result);
    }

    // Receiver

    @Test
    void shuffledLeavesTheReceiverUnchangedAndReturnsAnotherInstance() {
        EnumerableList<Integer> list = oneToTen();
        List<Integer> snapshot = new ArrayList<>(ONE_TO_TEN);

        EnumerableList<Integer> result = list.shuffled(new Random(42));

        assertNotSame(list, result);
        assertEquals(snapshot, new ArrayList<>(list));
    }

    @Test
    void shuffledOfAnEmptyListIsAnEmptyListThatIsNotTheReceiver() {
        EnumerableList<String> list = EnumerableList.of(new ArrayList<>());

        EnumerableList<String> result = list.shuffled(new Random(42));

        assertEquals(new ArrayList<String>(), new ArrayList<>(result));
        assertNotSame(list, result);
    }

    @Test
    void shuffledOfOneElementIsThatElementInAnotherInstance() {
        EnumerableList<String> list = EnumerableList.of(asList("x"));

        EnumerableList<String> result = list.shuffled(new Random(42));

        assertEquals(asList("x"), result);
        assertNotSame(list, result);
    }

    @Test
    void shuffledOfTwoElementsWithSeed42KeepsTheOrder() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2));

        EnumerableList<Integer> result = list.shuffled(new Random(42));

        assertEquals(asList(1, 2), result);
    }

    @Test
    void shuffledResultIsReadOnlyAndIndependentOfALaterChangeToTheReceiver() {
        List<Integer> backing = new ArrayList<>(ONE_TO_TEN);
        EnumerableList<Integer> list = EnumerableList.of(backing);
        EnumerableList<Integer> result = list.shuffled(new Random(42));
        List<Integer> expected = new ArrayList<>(result);

        backing.set(0, 99);

        assertReadOnly(result, 99);
        assertEquals(expected, new ArrayList<>(result));
    }

    // Null Random

    @Test
    void shuffledWithANullRandomThrowsANamedExceptionOnEverySize() {
        List<EnumerableList<Integer>> receivers = asList(
                oneToTen(), EnumerableList.of(new ArrayList<>()), EnumerableList.of(asList(1)));

        for (EnumerableList<Integer> receiver : receivers) {
            List<Integer> snapshot = new ArrayList<>(receiver);

            NullPointerException error = assertThrows(NullPointerException.class,
                    () -> receiver.shuffled((Random) null));

            assertEquals("random", error.getMessage());
            assertEquals(snapshot, new ArrayList<>(receiver));
        }
    }

    // Hooks

    @Test
    void shuffledOfAHookedListGivesThatTypeAndCallsNewListOnce() {
        Counting<Integer> receiver = new Counting<>(ONE_TO_TEN);

        EnumerableList<Integer> result = receiver.shuffled(new Random(42));

        assertTrue(result instanceof Counting);
        assertEquals(1, receiver.newListCalls());
        assertEquals(asList(5, 7, 3, 2, 8, 10, 9, 6, 4, 1), result);
    }

    @Test
    void shuffledWithANullNewListResultNamesShuffled() {
        NullNewList<Integer> receiver = new NullNewList<>(ONE_TO_TEN);

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> receiver.shuffled(new Random(42)));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals("shuffled", error.context().get("member"));
        assertEquals("newList", error.context().get("argument"));
        assertEquals(ONE_TO_TEN, new ArrayList<>(receiver));
    }

    @Test
    void shuffledOfAPlainFixtureListGivesAPlainReadOnlyList() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3, 4, 5);

        EnumerableList<Integer> result = list.shuffled(new Random(1));

        assertEquals(5, result.size());
        List<Integer> sourceSorted = new ArrayList<>(list);
        List<Integer> resultSorted = new ArrayList<>(result);
        Collections.sort(sourceSorted);
        Collections.sort(resultSorted);
        assertEquals(sourceSorted, resultSorted);
        assertReadOnly(result, 99);
    }
}
