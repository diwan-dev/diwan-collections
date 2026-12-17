// --- about start ---
// desc: Tests the lookups: findFirst, findLast, lastWhere, firstOrFail, sole, containsWhere,
//   doesntContainWhere, isNotEmpty and search.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.junit.jupiter.api.Test;

class EnumerableListAccessTest {

    private static final Predicate<String> NULL_TEST = null;

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    // findFirst(predicate)

    @Test
    void findFirstWithPredicateReturnsEmptyOnEmptyList() {
        EnumerableList<String> list = strings();

        assertFalse(list.findFirst(e -> true).isPresent());
    }

    @Test
    void findFirstWithPredicateReturnsTheSingleMatch() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals(Optional.of("b"), list.findFirst(e -> e.equals("b")));
    }

    @Test
    void findFirstWithPredicateReturnsFirstOfSeveralMatches() {
        EnumerableList<String> list = strings("a", "bb", "bc");

        assertEquals(Optional.of("bb"), list.findFirst(e -> e.startsWith("b")));
    }

    @Test
    void findFirstWithPredicateReturnsEmptyWhenNothingMatches() {
        EnumerableList<String> list = strings("a", "b");

        assertFalse(list.findFirst(e -> e.equals("z")).isPresent());
    }

    @Test
    void findFirstWithPredicateReturnsEmptyWhenFirstMatchIsNullEvenIfLaterMatchExists() {
        EnumerableList<String> list = strings(null, "b");

        assertEquals(Optional.empty(), list.findFirst(e -> true));
    }

    @Test
    void findFirstWithPredicateSkipsNullElementsThePredicateRejects() {
        EnumerableList<String> list = strings(null, "b");

        assertEquals(Optional.of("b"), list.findFirst(e -> e != null));
    }

    // findLast()

    @Test
    void findLastReturnsEmptyOnEmptyList() {
        EnumerableList<String> list = strings();

        assertFalse(list.findLast().isPresent());
    }

    @Test
    void findLastReturnsTheSingleElement() {
        EnumerableList<String> list = strings("a");

        assertEquals(Optional.of("a"), list.findLast());
    }

    @Test
    void findLastReturnsTheLastOfSeveralElements() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals(Optional.of("c"), list.findLast());
    }

    @Test
    void findLastReturnsEmptyWhenLastElementIsNull() {
        EnumerableList<String> list = strings("a", null);

        assertFalse(list.findLast().isPresent());
    }

    // lastWhere

    @Test
    void lastWhereReturnsEmptyOnEmptyList() {
        EnumerableList<String> list = strings();

        assertFalse(list.lastWhere(e -> true).isPresent());
    }

    @Test
    void lastWhereReturnsTheSingleMatch() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals(Optional.of("b"), list.lastWhere(e -> e.equals("b")));
    }

    @Test
    void lastWhereReturnsLastOfSeveralMatches() {
        EnumerableList<String> list = strings("ba", "a", "bb", "c");

        assertEquals(Optional.of("bb"), list.lastWhere(e -> e.startsWith("b")));
    }

    @Test
    void lastWhereReturnsEmptyWhenNothingMatches() {
        EnumerableList<String> list = strings("a", "b");

        assertFalse(list.lastWhere(e -> e.equals("z")).isPresent());
    }

    @Test
    void lastWhereReturnsEmptyWhenLastMatchIsNullEvenIfEarlierMatchExists() {
        EnumerableList<String> list = strings("a", null);

        assertEquals(Optional.empty(), list.lastWhere(e -> true));
    }

    // firstOrFail()

    @Test
    void firstOrFailReturnsTheSingleElement() {
        EnumerableList<String> list = strings("a");

        assertEquals("a", list.firstOrFail());
    }

    @Test
    void firstOrFailReturnsTheFirstOfSeveralElements() {
        EnumerableList<String> list = strings("a", "b");

        assertEquals("a", list.firstOrFail());
    }

    @Test
    void firstOrFailReturnsNullWhenFirstElementIsNull() {
        EnumerableList<String> list = strings(null, "b");

        assertNull(list.firstOrFail());
    }

    @Test
    void firstOrFailThrowsItemNotFoundOnEmptyList() {
        EnumerableList<String> list = strings();

        DiwanCollectionsItemNotFoundException thrown =
                assertThrows(DiwanCollectionsItemNotFoundException.class, list::firstOrFail);

        assertEquals("diwan.collections.ITEM_NOT_FOUND: No item was found.", thrown.getMessage());
        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown.errorCode());
        assertTrue(thrown.context().isEmpty());
    }

    // firstOrFail(predicate)

    @Test
    void firstOrFailWithPredicateStopsAtFirstMatch() {
        EnumerableList<Integer> list = EnumerableList.of(asList(1, 2, 3));
        AtomicInteger calls = new AtomicInteger();

        Integer result = list.firstOrFail(x -> {
            calls.incrementAndGet();
            return x >= 2;
        });

        assertEquals(2, result);
        assertEquals(2, calls.get());
    }

    @Test
    void firstOrFailWithPredicateReturnsFirstOfSeveralMatches() {
        EnumerableList<String> list = strings("a", "bb", "bc");

        assertEquals("bb", list.firstOrFail(e -> e.startsWith("b")));
    }

    @Test
    void firstOrFailWithPredicateReturnsNullWhenMatchIsNull() {
        EnumerableList<String> list = strings("a", null, "b");

        assertNull(list.firstOrFail(e -> e == null));
    }

    @Test
    void firstOrFailWithPredicateThrowsItemNotFoundWhenNothingMatches() {
        EnumerableList<String> list = strings("a", "b");

        DiwanCollectionsItemNotFoundException thrown =
                assertThrows(DiwanCollectionsItemNotFoundException.class,
                        () -> list.firstOrFail(e -> e.equals("z")));

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown.errorCode());
        assertTrue(thrown.context().isEmpty());
    }

    @Test
    void firstOrFailWithPredicateThrowsItemNotFoundOnEmptyList() {
        EnumerableList<String> list = strings();

        DiwanCollectionsItemNotFoundException thrown =
                assertThrows(
                        DiwanCollectionsItemNotFoundException.class,
                        () -> list.firstOrFail(e -> true));

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown.errorCode());
        assertTrue(thrown.context().isEmpty());
    }

    // sole()

    @Test
    void soleReturnsTheOnlyElement() {
        EnumerableList<String> list = strings("a");

        assertEquals("a", list.sole());
    }

    @Test
    void soleReturnsNullWhenTheOnlyElementIsNull() {
        EnumerableList<String> list = strings((String) null);

        assertNull(list.sole());
    }

    @Test
    void soleThrowsItemNotFoundOnEmptyList() {
        EnumerableList<String> list = strings();

        DiwanCollectionsItemNotFoundException thrown =
                assertThrows(DiwanCollectionsItemNotFoundException.class, list::sole);

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown.errorCode());
        assertTrue(thrown.context().isEmpty());
    }

    @Test
    void soleThrowsMultipleItemsFoundWithCountWhenTwoElements() {
        EnumerableList<String> list = strings("a", "b");

        DiwanCollectionsMultipleItemsFoundException thrown =
                assertThrows(DiwanCollectionsMultipleItemsFoundException.class, list::sole);

        assertEquals(2, thrown.getCount());
        assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, thrown.errorCode());
        assertEquals(Map.of("count", 2), thrown.context());
    }

    @Test
    void soleThrowsMultipleItemsFoundWhenElementsAreNull() {
        EnumerableList<String> list = strings(null, null);

        DiwanCollectionsMultipleItemsFoundException thrown =
                assertThrows(DiwanCollectionsMultipleItemsFoundException.class, list::sole);

        assertEquals(2, thrown.getCount());
    }

    // sole(predicate)

    @Test
    void soleWithPredicateReturnsTheOnlyMatch() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals("b", list.sole(e -> e.equals("b")));
    }

    @Test
    void soleWithPredicateReturnsNullWhenTheOnlyMatchIsNull() {
        EnumerableList<String> list = strings("a", null, "b");

        assertNull(list.sole(e -> e == null));
    }

    @Test
    void soleWithPredicateCountsNullMatchAmongMatches() {
        EnumerableList<String> list = strings(null, "a");

        DiwanCollectionsMultipleItemsFoundException thrown =
                assertThrows(
                        DiwanCollectionsMultipleItemsFoundException.class,
                        () -> list.sole(e -> true));

        assertEquals(2, thrown.getCount());
        assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, thrown.errorCode());
        assertEquals(Map.of("count", 2), thrown.context());
    }

    @Test
    void soleWithPredicateThrowsMultipleItemsFoundWithCountWhenThreeMatch() {
        EnumerableList<String> list = strings("a", "b", "c", "d");

        DiwanCollectionsMultipleItemsFoundException thrown =
                assertThrows(
                        DiwanCollectionsMultipleItemsFoundException.class,
                        () -> list.sole(e -> !e.equals("d")));

        assertEquals(3, thrown.getCount());
        assertEquals("diwan.collections.MULTIPLE_ITEMS_FOUND: 3 items were found.",
                thrown.getMessage());
        assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, thrown.errorCode());
        assertEquals(Map.of("count", 3), thrown.context());
    }

    @Test
    void soleWithPredicateThrowsItemNotFoundWhenNothingMatches() {
        EnumerableList<String> list = strings("a", "b");

        DiwanCollectionsItemNotFoundException thrown =
                assertThrows(
                        DiwanCollectionsItemNotFoundException.class,
                        () -> list.sole(e -> e.equals("z")));

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown.errorCode());
        assertTrue(thrown.context().isEmpty());
    }

    @Test
    void soleWithPredicateThrowsItemNotFoundOnEmptyList() {
        EnumerableList<String> list = strings();

        DiwanCollectionsItemNotFoundException thrown =
                assertThrows(
                        DiwanCollectionsItemNotFoundException.class, () -> list.sole(e -> true));

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, thrown.errorCode());
        assertTrue(thrown.context().isEmpty());
    }

    // containsWhere / doesntContainWhere

    @Test
    void containsWhereIsTrueWhenOneElementMatches() {
        EnumerableList<String> list = strings("a", "b");

        assertTrue(list.containsWhere(e -> e.equals("b")));
    }

    @Test
    void containsWhereIsTrueWhenSeveralElementsMatch() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertTrue(list.containsWhere(e -> !e.equals("a")));
    }

    @Test
    void containsWhereIsFalseWhenNothingMatches() {
        EnumerableList<String> list = strings("a", "b");

        assertFalse(list.containsWhere(e -> e.equals("z")));
    }

    @Test
    void containsWhereIsFalseOnEmptyList() {
        EnumerableList<String> list = strings();

        assertFalse(list.containsWhere(e -> true));
    }

    @Test
    void containsWhereIsTrueWhenANullElementMatches() {
        EnumerableList<String> list = strings("a", null);

        assertTrue(list.containsWhere(e -> e == null));
    }

    @Test
    void doesntContainWhereIsFalseWhenOneElementMatches() {
        EnumerableList<String> list = strings("a", "b");

        assertFalse(list.doesntContainWhere(e -> e.equals("b")));
    }

    @Test
    void doesntContainWhereIsFalseWhenSeveralElementsMatch() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertFalse(list.doesntContainWhere(e -> !e.equals("a")));
    }

    @Test
    void doesntContainWhereIsTrueWhenNothingMatches() {
        EnumerableList<String> list = strings("a", "b");

        assertTrue(list.doesntContainWhere(e -> e.equals("z")));
    }

    @Test
    void doesntContainWhereIsTrueOnEmptyList() {
        EnumerableList<String> list = strings();

        assertTrue(list.doesntContainWhere(e -> true));
    }

    @Test
    void doesntContainWhereIsFalseWhenANullElementMatches() {
        EnumerableList<String> list = strings("a", null);

        assertFalse(list.doesntContainWhere(e -> e == null));
    }

    // isNotEmpty

    @Test
    void isNotEmptyIsTrueForNonEmptyList() {
        EnumerableList<String> list = strings("a", "b");

        assertTrue(list.isNotEmpty());
    }

    @Test
    void isNotEmptyIsTrueForListHoldingOnlyNull() {
        EnumerableList<String> list = strings((String) null);

        assertTrue(list.isNotEmpty());
    }

    @Test
    void isNotEmptyIsFalseForEmptyList() {
        EnumerableList<String> list = strings();

        assertFalse(list.isNotEmpty());
    }

    // search

    @Test
    void searchReturnsIndexOfTheSingleMatch() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals(1, list.search(e -> e.equals("b")));
    }

    @Test
    void searchReturnsIndexOfFirstOfSeveralMatches() {
        EnumerableList<String> list = strings("a", "bb", "bc");

        assertEquals(1, list.search(e -> e.startsWith("b")));
    }

    @Test
    void searchReturnsMinusOneWhenNothingMatches() {
        EnumerableList<String> list = strings("a", "b");

        assertEquals(-1, list.search(e -> e.equals("z")));
    }

    @Test
    void searchReturnsMinusOneOnEmptyList() {
        EnumerableList<String> list = strings();

        assertEquals(-1, list.search(e -> true));
    }

    @Test
    void searchFindsIndexOfNullElement() {
        EnumerableList<String> list = strings("a", null, "b");

        assertEquals(1, list.search(e -> e == null));
    }

    // null predicate

    @Test
    void findFirstWithNullPredicateThrowsNullPointerOnEmptyList() {
        EnumerableList<String> list = strings();

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.findFirst(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void findFirstWithNullPredicateThrowsNullPointerOnNonEmptyList() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.findFirst(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void lastWhereWithNullPredicateThrowsNullPointerOnEmptyList() {
        EnumerableList<String> list = strings();

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.lastWhere(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void lastWhereWithNullPredicateThrowsNullPointerOnNonEmptyList() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.lastWhere(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void firstOrFailWithNullPredicateThrowsNullPointerOnEmptyList() {
        EnumerableList<String> list = strings();

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.firstOrFail(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void firstOrFailWithNullPredicateThrowsNullPointerOnNonEmptyList() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.firstOrFail(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void soleWithNullPredicateThrowsNullPointerOnEmptyList() {
        EnumerableList<String> list = strings();

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.sole(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void soleWithNullPredicateThrowsNullPointerOnNonEmptyList() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.sole(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void containsWhereWithNullPredicateThrowsNullPointerOnEmptyList() {
        EnumerableList<String> list = strings();

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.containsWhere(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void containsWhereWithNullPredicateThrowsNullPointerOnNonEmptyList() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.containsWhere(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void doesntContainWhereWithNullPredicateThrowsNullPointerOnEmptyList() {
        EnumerableList<String> list = strings();

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.doesntContainWhere(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void doesntContainWhereWithNullPredicateThrowsNullPointerOnNonEmptyList() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.doesntContainWhere(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void searchWithNullPredicateThrowsNullPointerOnEmptyList() {
        EnumerableList<String> list = strings();

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.search(NULL_TEST));
        assertEquals("test", e.getMessage());
    }

    @Test
    void searchWithNullPredicateThrowsNullPointerOnNonEmptyList() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.search(NULL_TEST));
        assertEquals("test", e.getMessage());
    }
}
