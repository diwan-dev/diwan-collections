// --- about start ---
// desc: Tests that an adopted list iterates through its source's own iterator and fails fast.
// outline: AdoptedEnumerableListIteratorTest
// --- about end ---
package org.aristonis.diwan.collection.list;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import org.aristonis.diwan.collection.EnumerableList;
import org.junit.jupiter.api.Test;

class AdoptedEnumerableListIteratorTest {

    private static List<Integer> source() {
        return new ArrayList<>(Arrays.asList(1, 2, 3));
    }

    @Test
    void sourceChangedDuringForEachThrowsConcurrentModificationAndSkipsTheNewElement() {
        List<Integer> src = source();
        EnumerableList<Integer> list = EnumerableList.adopt(src);
        List<Integer> visited = new ArrayList<>();

        assertThrows(ConcurrentModificationException.class, () -> {
            for (Integer value : list) {
                visited.add(value);
                if (value == 1) {
                    src.add(4);
                }
            }
        });

        assertEquals(Arrays.asList(1), visited);
    }

    @Test
    void iteratorRemoveThrowsUnsupportedAndLeavesTheSourceUnchanged() {
        List<Integer> src = source();
        Iterator<Integer> iterator = EnumerableList.adopt(src).iterator();
        iterator.next();

        assertThrows(UnsupportedOperationException.class, iterator::remove);

        assertEquals(Arrays.asList(1, 2, 3), src);
    }

    @Test
    void unchangedSourceVisitsAllElementsInOrder() {
        EnumerableList<Integer> list = EnumerableList.adopt(source());
        List<Integer> visited = new ArrayList<>();

        for (Integer value : list) {
            visited.add(value);
        }

        assertEquals(Arrays.asList(1, 2, 3), visited);
    }

    @Test
    void listIteratorAndStreamOverAChangedSourceDoNotThrow() {
        List<Integer> src = source();
        EnumerableList<Integer> list = EnumerableList.adopt(src);
        ListIterator<Integer> listIterator = list.listIterator();
        listIterator.next();
        src.add(4);

        assertDoesNotThrow(listIterator::next);
        assertEquals(4, list.stream().count());
    }
}
