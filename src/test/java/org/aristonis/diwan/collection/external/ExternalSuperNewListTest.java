// --- about start ---
// desc: Tests the default newList hook called through super from a subclass in another package.
// outline: ExternalSuperNewListTest (nested Capturing list); tests for filter results built
//   from the default newList.
// --- about end ---
package org.aristonis.diwan.collection.external;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.aristonis.diwan.collection.AbstractEnumerableList;
import org.aristonis.diwan.collection.EnumerableList;
import org.junit.jupiter.api.Test;

class ExternalSuperNewListTest {

    private static final class Capturing extends AbstractEnumerableList<String> {

        private final List<String> items;
        private List<String> captured;

        Capturing(List<String> items) {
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
            captured = elements;
            return super.newList(elements);
        }
    }

    @Test
    void filterKeepsMatchingElementsInOrder() {
        Capturing source = new Capturing(Arrays.asList("a", "bb", "c", "dd"));

        EnumerableList<String> result = source.filter(text -> text.length() == 1);

        assertEquals(Arrays.asList("a", "c"), result);
    }

    @Test
    void nullElementsPassThroughFilter() {
        Capturing source = new Capturing(Arrays.asList("a", null, "b"));

        EnumerableList<String> result = source.filter(text -> true);

        assertEquals(Arrays.asList("a", null, "b"), result);
    }

    @Test
    void resultIsNotTheReceiver() {
        Capturing source = new Capturing(Arrays.asList("a", "b"));

        EnumerableList<String> result = source.filter(text -> true);

        assertNotSame(source, result);
    }

    @Test
    void secondCallReturnsDifferentObject() {
        Capturing source = new Capturing(Arrays.asList("a", "b"));

        EnumerableList<String> first = source.filter(text -> true);
        EnumerableList<String> second = source.filter(text -> true);

        assertNotSame(first, second);
    }

    @Test
    void laterChangeToCapturedListShowsInResult() {
        Capturing source = new Capturing(Arrays.asList("a", "b"));
        EnumerableList<String> result = source.filter(text -> true);

        source.captured.add("c");

        assertEquals(3, result.size());
        assertEquals("c", result.get(2));
    }
}
