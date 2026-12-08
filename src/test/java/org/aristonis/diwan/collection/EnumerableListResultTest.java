package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnumerableListResultTest {

    private static final class ArrayBacked extends AbstractEnumerableList<String> {
        private final String[] items;

        ArrayBacked(String... items) {
            this.items = items;
        }

        @Override
        public String get(int index) {
            return items[index];
        }

        @Override
        public int size() {
            return items.length;
        }
    }

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static EnumerableList<String> receiver() {
        return strings("a", "b", "a");
    }

    private static <T> void assertReadOnly(EnumerableList<T> list, T element) {
        List<Runnable> mutators = asList(
                () -> list.add(element),
                () -> list.add(0, element),
                () -> list.set(0, element),
                () -> list.remove(0),
                () -> list.clear(),
                () -> list.sort(null),
                () -> list.removeIf(e -> true),
                () -> list.replaceAll(e -> e));
        for (Runnable mutator : mutators) {
            assertThrows(UnsupportedOperationException.class, mutator::run);
        }
    }

    private static void assertReceiverUntouched(EnumerableList<String> receiver, EnumerableList<?> result) {
        assertNotSame(receiver, result);
        assertEquals(strings("a", "b", "a"), receiver);
    }

    // read-only results

    @Test
    void sortByResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.sortBy(e -> e);

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
    }

    @Test
    void sortByWithDirectionResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.sortBy(e -> e, SortDirection.DESC);

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
    }

    @Test
    void sortUsingResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.sortUsing(Comparator.reverseOrder());

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
    }

    @Test
    void uniqueResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.unique();

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
    }

    @Test
    void uniqueWithKeyResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.unique(e -> e);

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
    }

    @Test
    void duplicatesResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.duplicates();

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
    }

    @Test
    void duplicatesWithValueResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<Integer> result = list.duplicates(e -> e.length());

        assertReadOnly(result, 9);
        assertEquals(asList(1, 1), result);
        assertEquals(strings("a", "b", "a"), list);
    }

    @Test
    void diffResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.diff(asList("a"));

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
    }

    @Test
    void intersectionResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.intersection(asList("a"));

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
    }

    @Test
    void pluckResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<Integer> result = list.pluck(e -> e.length());

        assertReadOnly(result, 9);
        assertEquals(asList(1, 1, 1), result);
        assertEquals(strings("a", "b", "a"), list);
    }

    @Test
    void partitionPassedPartIsReadOnly() {
        EnumerableList<String> list = receiver();

        Partition<String> parts = list.partition(e -> e.equals("a"));

        assertReadOnly(parts.passed(), "x");
        assertReceiverUntouched(list, parts.passed());
    }

    @Test
    void partitionFailedPartIsReadOnly() {
        EnumerableList<String> list = receiver();

        Partition<String> parts = list.partition(e -> e.equals("a"));

        assertReadOnly(parts.failed(), "x");
        assertReceiverUntouched(list, parts.failed());
    }

    // independence from the source

    @Test
    void sortByResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("b", "a"));
        EnumerableList<String> result = EnumerableList.of(source).sortBy(e -> e);

        source.add("z");
        source.set(0, "q");

        assertEquals(strings("a", "b"), result);
    }

    @Test
    void uniqueResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("a", "a", "b"));
        EnumerableList<String> result = EnumerableList.of(source).unique();

        source.clear();

        assertEquals(strings("a", "b"), result);
    }

    @Test
    void diffResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("a", "b", "c"));
        EnumerableList<String> result = EnumerableList.of(source).diff(asList("b"));

        source.add("d");

        assertEquals(strings("a", "c"), result);
    }

    @Test
    void partitionResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("a", "b"));
        Partition<String> parts = EnumerableList.of(source).partition(e -> e.equals("a"));

        source.add("a");
        source.remove("b");

        assertEquals(strings("a"), parts.passed());
        assertEquals(strings("b"), parts.failed());
    }

    @Test
    void pluckResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("aa", "b"));
        EnumerableList<Integer> result = EnumerableList.of(source).pluck(e -> e.length());

        source.add("cccc");

        assertEquals(asList(2, 1), result);
    }

    // subtype receivers give a plain list

    @Test
    void sortByOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("b", "a").sortBy(e -> e);

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("a", "b"), result);
    }

    @Test
    void uniqueOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("a", "a", "b").unique();

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("a", "b"), result);
    }

    @Test
    void diffOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("a", "b", "c").diff(asList("b"));

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("a", "c"), result);
    }

    @Test
    void partitionOnASubtypeGivesPlainLists() {
        Partition<String> parts = new ArrayBacked("a", "b").partition(e -> e.equals("a"));

        assertFalse(parts.passed() instanceof ArrayBacked);
        assertFalse(parts.failed() instanceof ArrayBacked);
        assertEquals(strings("a"), parts.passed());
        assertEquals(strings("b"), parts.failed());
    }
}
