// --- about start ---
// desc: Tests the hooks from a subclass in another package.
// --- about end ---
package org.aristonis.diwan.collection.external;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;
import org.aristonis.diwan.collection.AbstractEnumerableList;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.Partition;
import org.junit.jupiter.api.Test;

class ExternalSubclassHookTest {

    private static final class Tagged extends AbstractEnumerableList<String> {

        private final List<String> items;

        Tagged(List<String> items) {
            this.items = List.copyOf(items);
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
            EnumerableList<String> byDefault = super.newList(elements);
            assertEquals(elements, byDefault);
            return new Tagged(elements);
        }

        @Override
        protected Object sameness(Object element) {
            if (element instanceof String text) {
                return text.toLowerCase();
            }
            return super.sameness(element);
        }
    }

    @Test
    void uniqueReturnsTaggedAndComparesBySameness() {
        Tagged source = new Tagged(List.of("a", "A", "b"));

        EnumerableList<String> result = source.unique();

        assertInstanceOf(Tagged.class, result);
        assertEquals(List.of("a", "b"), result);
    }

    @Test
    void filterReturnsTagged() {
        Tagged source = new Tagged(List.of("a", "bb", "c"));

        EnumerableList<String> result = source.filter(text -> text.length() == 1);

        assertInstanceOf(Tagged.class, result);
        assertEquals(List.of("a", "c"), result);
    }

    @Test
    void partitionReturnsTaggedForBothHalves() {
        Tagged source = new Tagged(List.of("a", "bb", "c"));

        Partition<String> result = source.partition(text -> text.length() == 1);

        assertInstanceOf(Tagged.class, result.passed());
        assertInstanceOf(Tagged.class, result.failed());
        assertEquals(List.of("a", "c"), result.passed());
        assertEquals(List.of("bb"), result.failed());
    }

    @Test
    void diffReturnsTaggedAndComparesBySameness() {
        Tagged source = new Tagged(List.of("a", "B", "c"));

        EnumerableList<String> result = source.diff(List.of("A", "b"));

        assertInstanceOf(Tagged.class, result);
        assertEquals(List.of("c"), result);
    }

    @Test
    void intersectionReturnsTaggedAndComparesBySameness() {
        Tagged source = new Tagged(List.of("a", "B", "c"));

        EnumerableList<String> result = source.intersection(List.of("A", "b"));

        assertInstanceOf(Tagged.class, result);
        assertEquals(List.of("a", "B"), result);
    }
}
