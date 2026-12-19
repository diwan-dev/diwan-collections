// --- about start ---
// desc: Tests that lazy() on an Enumerable returns a view and reads nothing.
// outline: EnumerableLazyEntryTest
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.AbstractList;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnumerableLazyEntryTest {

    /** A list that counts its {@code iterator()} calls. */
    private static final class CountingList extends AbstractList<Integer> {

        private final List<Integer> items = List.of(1, 2, 3);
        private int iteratorCalls;

        @Override
        public Integer get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        public Iterator<Integer> iterator() {
            iteratorCalls++;
            return items.iterator();
        }
    }

    @Test
    void lazyOnAnEnumerableListReadsNothingAndKeepsItems() {
        CountingList source = new CountingList();
        EnumerableList<Integer> list = EnumerableList.adopt(source);

        LazyEnumerable<Integer> view = list.lazy();

        assertNotNull(view);
        assertEquals(0, source.iteratorCalls);
        assertEquals(List.of(1, 2, 3), view.toList());
    }

    @Test
    void lazyOnALambdaEnumerableReadsNothingAndKeepsItems() {
        int[] iteratorCalls = {0};
        Enumerable<Integer> source = () -> {
            iteratorCalls[0]++;
            return List.of(1, 2, 3).iterator();
        };

        LazyEnumerable<Integer> view = source.lazy();

        assertNotNull(view);
        assertEquals(0, iteratorCalls[0]);
        assertEquals(List.of(1, 2, 3), view.toList());
    }
}
