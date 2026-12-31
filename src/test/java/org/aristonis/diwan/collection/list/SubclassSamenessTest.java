// --- about start ---
// desc: Tests that unique, duplicates, diff and intersection compare by the sameness hook.
// --- about end ---
package org.aristonis.diwan.collection.list;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.aristonis.diwan.collection.EnumerableList;
import org.junit.jupiter.api.Test;

class SubclassSamenessTest {

    private static final int SMALL_COUNT = 5;
    private static final int OTHER_COUNT = 3;
    private static final int LARGE_COUNT = 50;

    private static class Base extends AbstractEnumerableList<String> {
        private final List<String> items;
        int newListCalls;
        int samenessCalls;

        Base(List<String> elements) {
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

    private static final class Marked extends Base {
        Marked(List<String> elements) {
            super(elements);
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

    private static final class AlwaysNull extends Base {
        AlwaysNull(List<String> elements) {
            super(elements);
        }

        @Override
        protected EnumerableList<String> newList(List<String> elements) {
            return new AlwaysNull(elements);
        }

        @Override
        protected Object sameness(Object element) {
            return null;
        }
    }

    private static List<String> numbered(int count) {
        List<String> values = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            values.add("V" + i);
        }
        return values;
    }

    private static List<String> numberedLower(int count) {
        List<String> values = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            values.add("v" + i);
        }
        return values;
    }

    @Test
    void uniqueKeepsTheFirstElementOfEachSamenessGroup() {
        Marked list = new Marked(asList("A", "a", "B", "b", "A"));

        EnumerableList<String> result = list.unique();

        assertEquals(asList("A", "B"), result);
    }

    @Test
    void uniqueOnAPlainListComparesByEquals() {
        EnumerableList<String> list = EnumerableList.of(asList("x", "X"));

        EnumerableList<String> result = list.unique();

        assertEquals(asList("x", "X"), result);
    }

    @Test
    void duplicatesFindsRepeatsBySameness() {
        Marked list = new Marked(asList("A", "a", "B"));

        EnumerableList<String> result = list.duplicates();

        assertEquals(asList("a"), result);
    }

    @Test
    void diffAppliesSamenessToTheOtherIterableToo() {
        Marked list = new Marked(asList("A", "B", "a"));

        EnumerableList<String> result = list.diff(asList("a"));

        assertEquals(asList("B"), result);
    }

    @Test
    void intersectionAppliesSamenessToTheOtherIterableToo() {
        Marked list = new Marked(asList("A", "B", "a"));

        EnumerableList<String> result = list.intersection(asList("a"));

        assertEquals(asList("A", "a"), result);
    }

    @Test
    void aNullSamenessKeyFallsBackToTheElement() {
        AlwaysNull list = new AlwaysNull(asList("x", "x", "y"));

        EnumerableList<String> result = list.unique();

        assertEquals(asList("x", "y"), result);
    }

    @Test
    void aNullElementIsItsOwnKey() {
        Marked list = new Marked(asList(null, "a", null, "A"));

        EnumerableList<String> result = list.unique();

        assertEquals(asList(null, "a"), result);
    }

    @Test
    void uniqueWithAKeyFunctionNeverCallsSameness() {
        Marked list = new Marked(asList("A", "a", "B"));

        list.unique(s -> s);

        assertEquals(0, list.samenessCalls);
    }

    @Test
    void duplicatesWithAFunctionNeverCallsSameness() {
        Marked list = new Marked(asList("A", "a", "B", "B"));

        list.duplicates(s -> s);

        assertEquals(0, list.samenessCalls);
    }

    @Test
    void containsIndexOfAndEqualsNeverCallSameness() {
        Marked list = new Marked(asList("A", "a", "B"));

        list.contains("a");
        list.indexOf("B");
        list.equals(asList("A", "a", "B"));

        assertEquals(0, list.samenessCalls);
    }

    @Test
    void uniqueCallsSamenessOncePerElement() {
        Marked list = new Marked(numbered(SMALL_COUNT));

        list.unique();

        assertEquals(SMALL_COUNT, list.samenessCalls);
    }

    @Test
    void uniqueCallsSamenessOncePerElementOnALargerList() {
        Marked list = new Marked(numbered(LARGE_COUNT));

        list.unique();

        assertEquals(LARGE_COUNT, list.samenessCalls);
    }

    @Test
    void diffCallsSamenessOncePerElementOfBothSides() {
        Marked list = new Marked(numbered(SMALL_COUNT));

        list.diff(numberedLower(OTHER_COUNT));

        assertEquals(SMALL_COUNT + OTHER_COUNT, list.samenessCalls);
    }

    @Test
    void diffCallsSamenessOncePerElementOfBothSidesOnLargerLists() {
        Marked list = new Marked(numbered(LARGE_COUNT));

        list.diff(numberedLower(LARGE_COUNT));

        assertEquals(LARGE_COUNT + LARGE_COUNT, list.samenessCalls);
    }
}
