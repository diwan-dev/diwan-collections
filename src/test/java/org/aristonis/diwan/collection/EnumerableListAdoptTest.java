// --- about start ---
// desc: Tests the adopt factory: contents, nulls, read-only behavior, RandomAccess and sources.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.RandomAccess;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class EnumerableListAdoptTest {

    private static final String READ_ONLY_MESSAGE = "read-only";

    private static List<String> backing() {
        return new ArrayList<>(Arrays.asList("a", "b", "c"));
    }

    private static void assertRejectsChange(Executable change) {
        UnsupportedOperationException thrown =
                assertThrows(UnsupportedOperationException.class, change);

        assertEquals(READ_ONLY_MESSAGE, thrown.getMessage());
    }

    private static void assertBackingUnchanged(List<String> backing) {
        assertEquals(Arrays.asList("a", "b", "c"), backing);
    }

    @Test
    void adoptKeepsSize() {
        EnumerableList<String> list = EnumerableList.adopt(backing());

        assertEquals(3, list.size());
    }

    @Test
    void adoptReturnsElementsByIndex() {
        EnumerableList<String> list = EnumerableList.adopt(backing());

        assertEquals("a", list.get(0));
        assertEquals("b", list.get(1));
        assertEquals("c", list.get(2));
    }

    @Test
    void adoptIteratesInOrder() {
        EnumerableList<String> list = EnumerableList.adopt(backing());

        List<String> seen = new ArrayList<>();
        for (String element : list) {
            seen.add(element);
        }

        assertEquals(Arrays.asList("a", "b", "c"), seen);
    }

    @Test
    void adoptEqualsAnEqualListBothWays() {
        EnumerableList<String> list = EnumerableList.adopt(backing());
        List<String> other = Arrays.asList("a", "b", "c");

        assertTrue(list.equals(other));
        assertTrue(other.equals(list));
    }

    @Test
    void adoptHasTheHashCodeOfAnEqualList() {
        EnumerableList<String> list = EnumerableList.adopt(backing());

        assertEquals(Arrays.asList("a", "b", "c").hashCode(), list.hashCode());
    }

    @Test
    void adoptPrintsLikeAList() {
        EnumerableList<String> list = EnumerableList.adopt(backing());

        assertEquals("[a, b, c]", list.toString());
    }

    @Test
    void adoptOfAnEmptyListHasSizeZero() {
        EnumerableList<String> list = EnumerableList.adopt(new ArrayList<String>());

        assertEquals(0, list.size());
    }

    @Test
    void adoptOfAnEmptyListReportsIsEmpty() {
        EnumerableList<String> list = EnumerableList.adopt(new ArrayList<String>());

        assertTrue(list.isEmpty());
    }

    @Test
    void adoptOfAnEmptyListIteratesNothing() {
        EnumerableList<String> list = EnumerableList.adopt(new ArrayList<String>());

        assertFalse(list.iterator().hasNext());
    }

    @Test
    void adoptOfAnEmptyListEqualsAnEmptyList() {
        EnumerableList<String> list = EnumerableList.adopt(new ArrayList<String>());

        assertEquals(new ArrayList<String>(), list);
    }

    @Test
    void adoptOfAnEmptyListRejectsAdd() {
        EnumerableList<String> list = EnumerableList.adopt(new ArrayList<String>());

        assertThrows(UnsupportedOperationException.class, () -> list.add("x"));
    }

    @Test
    void adoptKeepsNullElementsInPlace() {
        EnumerableList<String> list = EnumerableList.adopt(
                new ArrayList<>(Arrays.asList("a", null, "b")));

        assertEquals(3, list.size());
        assertNull(list.get(1));
    }

    @Test
    void adoptFindsNullByIndexOf() {
        EnumerableList<String> list = EnumerableList.adopt(
                new ArrayList<>(Arrays.asList("a", null, "b")));

        assertEquals(1, list.indexOf(null));
    }

    @Test
    void adoptWithNullEqualsAnEqualListWithTheSameHashCode() {
        EnumerableList<String> list = EnumerableList.adopt(
                new ArrayList<>(Arrays.asList("a", null, "b")));
        List<String> other = Arrays.asList("a", null, "b");

        assertEquals(other, list);
        assertEquals(other.hashCode(), list.hashCode());
    }

    @Test
    void adoptRejectsANullListWithANamedNullPointerException() {
        NullPointerException thrown = assertThrows(NullPointerException.class,
                () -> EnumerableList.adopt((List<String>) null));

        assertEquals("elements", thrown.getMessage());
        assertFalse(((Object) thrown) instanceof DiwanCollectionsException);
    }

    @Test
    void adoptRejectsAdd() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.add("x"));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsAddAtIndex() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.add(0, "x"));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsAddAll() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.addAll(Arrays.asList("x")));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsAddAllAtIndex() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.addAll(0, Arrays.asList("x")));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsRemoveByObject() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.remove((Object) "a"));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsRemoveByIndex() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.remove(0));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsRemoveAll() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.removeAll(Arrays.asList("a")));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsRetainAll() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.retainAll(Arrays.asList("a")));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsRemoveIf() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.removeIf(e -> true));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsReplaceAll() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.replaceAll(e -> "x"));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsSort() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.sort(null));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsSet() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(() -> list.set(0, "x"));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptRejectsClear() {
        List<String> backing = backing();
        EnumerableList<String> list = EnumerableList.adopt(backing);

        assertRejectsChange(list::clear);
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptIteratorRejectsRemove() {
        List<String> backing = backing();
        Iterator<String> iterator = EnumerableList.adopt(backing).iterator();
        iterator.next();

        assertRejectsChange(iterator::remove);
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptListIteratorRejectsSet() {
        List<String> backing = backing();
        ListIterator<String> iterator = EnumerableList.adopt(backing).listIterator();
        iterator.next();

        assertRejectsChange(() -> iterator.set("x"));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptListIteratorRejectsAdd() {
        List<String> backing = backing();
        ListIterator<String> iterator = EnumerableList.adopt(backing).listIterator();

        assertRejectsChange(() -> iterator.add("x"));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptListIteratorRejectsRemove() {
        List<String> backing = backing();
        ListIterator<String> iterator = EnumerableList.adopt(backing).listIterator();
        iterator.next();

        assertRejectsChange(iterator::remove);
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptSubListRejectsSet() {
        List<String> backing = backing();
        List<String> sub = EnumerableList.adopt(backing).subList(0, 1);

        // The sub-list is the JDK unmodifiable view, so its exception carries no message.
        assertThrows(UnsupportedOperationException.class, () -> sub.set(0, "x"));
        assertBackingUnchanged(backing);
    }

    @Test
    void adoptOfAnArrayListIsRandomAccess() {
        EnumerableList<String> list = EnumerableList.adopt(backing());

        assertTrue(list instanceof RandomAccess);
    }

    @Test
    void adoptOfALinkedListHasSizeAndElements() {
        EnumerableList<String> list = EnumerableList.adopt(
                new LinkedList<>(Arrays.asList("a", "b", "c")));

        assertEquals(3, list.size());
        assertEquals("b", list.get(1));
    }

    @Test
    void adoptOfALinkedListIsStillMarkedRandomAccess() {
        EnumerableList<String> list = EnumerableList.adopt(
                new LinkedList<>(Arrays.asList("a", "b", "c")));

        assertTrue(list instanceof RandomAccess);
    }

    @Test
    void adoptOfAnArraysAsListKeepsTheArrayElements() {
        String[] array = {"a", "b", "c"};

        EnumerableList<String> list = EnumerableList.adopt(Arrays.asList(array));

        assertEquals(Arrays.asList("a", "b", "c"), list);
    }

    @Test
    void adoptOfAnArraysAsListRejectsSet() {
        String[] array = {"a", "b", "c"};
        EnumerableList<String> list = EnumerableList.adopt(Arrays.asList(array));

        assertRejectsChange(() -> list.set(0, "x"));
        assertEquals("a", array[0]);
    }
}
