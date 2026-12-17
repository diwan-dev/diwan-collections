// --- about start ---
// desc: Tests that flip maps each list element to its index in the list.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListFlipTest {

    @Test
    void flipMapsEachElementToItsIndex() {
        EnumerableList<String> list = EnumerableList.make("a", "b", "c");

        EnumerableMap<String, Integer> result = list.flip();

        LinkedHashMap<String, Integer> expected = MapFixtures.mapOf("a", 0, "b", 1, "c", 2);
        assertEquals(expected, result);
    }

    @Test
    void flipKeepsListOrderAsKeyOrder() {
        EnumerableList<String> list = EnumerableList.make("c", "a", "b");

        EnumerableMap<String, Integer> result = list.flip();

        assertEquals(asList("c", "a", "b"), new ArrayList<>(result.keySet()));
    }

    @Test
    void flipMapsDuplicateElementToItsLastIndex() {
        EnumerableList<String> list = EnumerableList.make("a", "b", "a");

        EnumerableMap<String, Integer> result = list.flip();

        LinkedHashMap<String, Integer> expected = MapFixtures.mapOf("a", 2, "b", 1);
        assertEquals(expected, result);
    }

    @Test
    void flipKeepsFirstPositionOfDuplicateElement() {
        EnumerableList<String> list = EnumerableList.make("a", "b", "a");

        EnumerableMap<String, Integer> result = list.flip();

        assertEquals(asList("a", "b"), new ArrayList<>(result.keySet()));
    }

    @Test
    void flipMapsNullElementToItsIndex() {
        EnumerableList<String> list = EnumerableList.make("a", null);

        EnumerableMap<String, Integer> result = list.flip();

        assertEquals(1, result.get(null));
    }

    @Test
    void flipKeepsNullElementAsKey() {
        EnumerableList<String> list = EnumerableList.make("a", null);

        EnumerableMap<String, Integer> result = list.flip();

        assertTrue(result.containsKey(null));
    }

    @Test
    void flipOfEmptyListGivesEmptyMap() {
        EnumerableList<String> list = EnumerableList.make();

        EnumerableMap<String, Integer> result = list.flip();

        assertTrue(result.isEmpty());
    }

    @Test
    void flipLeavesSourceListUnchanged() {
        EnumerableList<String> list = EnumerableList.make("a", "b", "c");

        list.flip();

        assertEquals(asList("a", "b", "c"), list.toList());
    }

    @Test
    void flipResultRejectsPut() {
        EnumerableList<String> list = EnumerableList.make("a", "b");
        EnumerableMap<String, Integer> result = list.flip();

        assertThrows(UnsupportedOperationException.class, () -> result.put("z", 9));
    }

    @Test
    void flipResultIsReturnedUnchangedByOf() {
        EnumerableList<String> list = EnumerableList.make("a", "b");
        EnumerableMap<String, Integer> result = list.flip();

        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void flipDoesNotCallNewListOnHookedList() {
        HookedListFixtures.Counting<Integer> list = HookedListFixtures.counting(1, 2, 3);

        list.flip();

        assertEquals(0, list.newListCalls());
    }
}
