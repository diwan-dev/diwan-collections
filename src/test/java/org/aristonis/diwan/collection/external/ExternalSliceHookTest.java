// --- about start ---
// desc: Tests the slicing and chunking hooks from a subclass in another package.
// --- about end ---
package org.aristonis.diwan.collection.external;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.aristonis.diwan.collection.AbstractEnumerableList;
import org.aristonis.diwan.collection.EnumerableList;
import org.junit.jupiter.api.Test;

class ExternalSliceHookTest {

    private static final class Tagged extends AbstractEnumerableList<String> {

        private final List<String> items;

        Tagged(List<String> items) {
            this.items = new ArrayList<>(items);
        }

        @Override
        public String get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        protected EnumerableList<String> newList(List<String> elements) {
            return new Tagged(elements);
        }
    }

    private static Tagged tagged(String... values) {
        return new Tagged(Arrays.asList(values));
    }

    @Test
    void takeReturnsSubclassType() {
        Tagged source = tagged("a", "b", "c");

        EnumerableList<String> result = source.take(2);

        assertInstanceOf(Tagged.class, result);
    }

    @Test
    void skipReturnsSubclassType() {
        Tagged source = tagged("a", "b", "c");

        EnumerableList<String> result = source.skip(1);

        assertInstanceOf(Tagged.class, result);
    }

    @Test
    void takeWhileReturnsSubclassType() {
        Tagged source = tagged("a", "b", "c");

        EnumerableList<String> result = source.takeWhile(element -> true);

        assertInstanceOf(Tagged.class, result);
    }

    @Test
    void chunkReturnsPlainOuterList() {
        Tagged source = tagged("a", "b", "c");

        Object chunks = source.chunk(2);

        assertFalse(chunks instanceof Tagged);
    }

    @Test
    void chunkInnerListsAreSubclassType() {
        Tagged source = tagged("a", "b", "c");

        EnumerableList<EnumerableList<String>> chunks = source.chunk(2);

        assertEquals(2, chunks.size());
        for (EnumerableList<String> inner : chunks) {
            assertInstanceOf(Tagged.class, inner);
        }
    }

    @Test
    void slidingInnerListsAreSubclassType() {
        Tagged source = tagged("a", "b", "c");

        EnumerableList<EnumerableList<String>> windows = source.sliding(2);

        assertEquals(2, windows.size());
        for (EnumerableList<String> window : windows) {
            assertInstanceOf(Tagged.class, window);
        }
    }
}
