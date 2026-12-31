// --- about start ---
// desc: Tests that element-keeping operations return the subclass type through newList.
// --- about end ---
package org.aristonis.diwan.collection.list;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.SortDirection;
import org.junit.jupiter.api.Test;

class SubclassResultTypeTest {

    private static final class Marked extends AbstractEnumerableList<String> {
        private final List<String> items;
        int newListCalls;
        int samenessCalls;

        Marked(List<String> elements) {
            this.items = new ArrayList<>(elements);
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
            newListCalls++;
            return new Marked(elements);
        }

        @Override
        protected Object sameness(Object element) {
            samenessCalls++;
            return element instanceof String ? ((String) element).toLowerCase() : element;
        }
    }

    private static final class Plain extends AbstractEnumerableList<String> {
        private final List<String> items;

        Plain(List<String> elements) {
            this.items = new ArrayList<>(elements);
        }

        @Override
        public String get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    private static Marked marked() {
        return new Marked(asList("b", "a", "c", "a"));
    }

    private static void assertKept(
            Marked source, EnumerableList<String> result, List<String> expected) {
        assertInstanceOf(Marked.class, result);
        assertEquals(expected, result);
        assertEquals(1, source.newListCalls);
    }

    private static void assertPlain(Marked source, EnumerableList<?> result, List<?> expected) {
        assertFalse(result instanceof Marked);
        assertEquals(expected, result);
        assertEquals(0, source.newListCalls);
    }

    // operations that keep the subclass

    @Test
    void sortedByKeyKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.sortedBy(s -> s);

        assertKept(source, result, asList("a", "a", "b", "c"));
    }

    @Test
    void sortedByKeyWithDirectionKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.sortedBy(s -> s, SortDirection.DESC);

        assertKept(source, result, asList("c", "b", "a", "a"));
    }

    @Test
    void sortUsingKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.sortUsing(String::compareTo);

        assertKept(source, result, asList("a", "a", "b", "c"));
    }

    @Test
    void uniqueKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.unique();

        assertKept(source, result, asList("b", "a", "c"));
    }

    @Test
    void uniqueByKeyKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.unique(s -> s);

        assertKept(source, result, asList("b", "a", "c"));
    }

    @Test
    void duplicatesKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.duplicates();

        assertKept(source, result, asList("a"));
    }

    @Test
    void diffKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.diff(asList("a"));

        assertKept(source, result, asList("b", "c"));
    }

    @Test
    void intersectionKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.intersection(asList("a"));

        assertKept(source, result, asList("a", "a"));
    }

    @Test
    void filterKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.filter(s -> !s.equals("a"));

        assertKept(source, result, asList("b", "c"));
    }

    @Test
    void rejectKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.reject(s -> s.equals("a"));

        assertKept(source, result, asList("b", "c"));
    }

    @Test
    void concatKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.concat(asList("d"));

        assertKept(source, result, asList("b", "a", "c", "a", "d"));
    }

    @Test
    void reverseKeepsTheSubclass() {
        Marked source = marked();

        EnumerableList<String> result = source.reverse();

        assertKept(source, result, asList("a", "c", "a", "b"));
    }

    @Test
    void partitionKeepsTheSubclassInBothHalves() {
        Marked source = marked();

        Partition<String> result = source.partition(s -> s.equals("a"));

        assertInstanceOf(Marked.class, result.passed());
        assertInstanceOf(Marked.class, result.failed());
        assertEquals(asList("a", "a"), result.passed());
        assertEquals(asList("b", "c"), result.failed());
        assertEquals(2, source.newListCalls);
    }

    @Test
    void emptyResultIsStillBuiltByTheHook() {
        Marked source = marked();

        EnumerableList<String> result = source.filter(s -> false);

        assertKept(source, result, asList());
        assertTrue(result.isEmpty());
    }

    // operations that give a plain list

    @Test
    void padGivesAPlainList() {
        Marked source = marked();

        EnumerableList<String> result = source.pad(6, "z");

        assertPlain(source, result, asList("b", "a", "c", "a", "z", "z"));
    }

    @Test
    void mapGivesAPlainList() {
        Marked source = marked();

        EnumerableList<String> result = source.map(s -> s + s);

        assertPlain(source, result, asList("bb", "aa", "cc", "aa"));
    }

    @Test
    void pluckGivesAPlainList() {
        Marked source = marked();

        EnumerableList<Integer> result = source.pluck(String::length);

        assertPlain(source, result, asList(1, 1, 1, 1));
    }

    @Test
    void flatMapGivesAPlainList() {
        Marked source = marked();

        EnumerableList<String> result = source.flatMap(s -> asList(s, s));

        assertPlain(source, result, asList("b", "b", "a", "a", "c", "c", "a", "a"));
    }

    @Test
    void zipGivesAPlainList() {
        Marked source = marked();

        EnumerableList<String> result =
                source.zip(asList("1", "2", "3", "4"), (left, right) -> left + right);

        assertPlain(source, result, asList("b1", "a2", "c3", "a4"));
    }

    @Test
    void zipAllGivesAPlainList() {
        Marked source = marked();

        EnumerableList<String> result =
                source.zipAll(asList("1", "2", "3", "4", "5"), (left, right) -> left + right);

        assertPlain(source, result, asList("b1", "a2", "c3", "a4", "null5"));
    }

    @Test
    void duplicatesByFunctionGivesAPlainList() {
        Marked source = marked();

        EnumerableList<String> result = source.duplicates(s -> s + "!");

        assertPlain(source, result, asList("a!"));
    }

    // subclass that overrides nothing

    @Test
    void subclassWithoutOverridesGetsPlainReadOnlyResults() {
        Plain source = new Plain(asList("b", "a", "c", "a"));

        EnumerableList<String> result = source.filter(s -> !s.equals("a"));

        assertEquals(asList("b", "c"), result);
        assertFalse(result instanceof Plain);
        assertThrows(UnsupportedOperationException.class, () -> result.add("x"));
    }

    @Test
    void subclassWithoutOverridesKeepsFirstOfEachInUnique() {
        Plain source = new Plain(asList("b", "a", "c", "a"));

        EnumerableList<String> result = source.unique();

        assertEquals(asList("b", "a", "c"), result);
    }
}
