// --- about start ---
// desc: Tests that operation results are read-only and leave the receiver untouched.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.aristonis.diwan.collection.list.Partition;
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

    private static final String BOOM = "callback failed";

    private static void assertPropagatesAndLeavesReceiver(
            EnumerableList<String> list, Runnable call) {
        IllegalStateException thrown = assertThrows(IllegalStateException.class, call::run);

        assertEquals(BOOM, thrown.getMessage());
        assertEquals(strings("a", "b", "a"), list);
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
    void sortedByResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.sortedBy(e -> e);

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
    }

    @Test
    void sortedByWithDirectionResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.sortedBy(e -> e, SortDirection.DESC);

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
    void sortedByResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("b", "a"));
        EnumerableList<String> result = EnumerableList.of(source).sortedBy(e -> e);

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
    void sortedByOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("b", "a").sortedBy(e -> e);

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

    // read-only results of the transform and combine members

    @Test
    void filterResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.filter(e -> e.equals("a"));

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
        assertEquals(strings("a", "a"), result);
    }

    @Test
    void rejectResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.reject(e -> e.equals("a"));

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
        assertEquals(strings("b"), result);
    }

    @Test
    void concatResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.concat(asList("c"));

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
        assertEquals(strings("a", "b", "a", "c"), result);
    }

    @Test
    void reverseResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.reverse();

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
        assertEquals(strings("a", "b", "a"), result);
    }

    @Test
    void padResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.pad(5, "z");

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
        assertEquals(strings("a", "b", "a", "z", "z"), result);
    }

    @Test
    void applyWhenResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.applyWhen(true, l -> l.filter(e -> e.equals("a")));

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
        assertEquals(strings("a", "a"), result);
    }

    @Test
    void applyUnlessResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.applyUnless(false, l -> l.reverse());

        assertReadOnly(result, "x");
        assertReceiverUntouched(list, result);
        assertEquals(strings("a", "b", "a"), result);
    }

    @Test
    void mapResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<Integer> result = list.map(e -> e.length());

        assertReadOnly(result, 9);
        assertEquals(asList(1, 1, 1), result);
        assertEquals(strings("a", "b", "a"), list);
    }

    @Test
    void flatMapResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.flatMap(e -> asList(e, e));

        assertReadOnly(result, "x");
        assertEquals(asList("a", "a", "b", "b", "a", "a"), result);
        assertEquals(strings("a", "b", "a"), list);
    }

    @Test
    void zipResultIsReadOnly() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.zip(asList(1, 2, 3), (left, right) -> left + right);

        assertReadOnly(result, "x");
        assertEquals(asList("a1", "b2", "a3"), result);
        assertEquals(strings("a", "b", "a"), list);
    }

    // members that return the receiver

    @Test
    void eachReturnsTheReceiver() {
        EnumerableList<String> list = receiver();
        List<String> seen = new ArrayList<>();

        EnumerableList<String> result = list.each(seen::add);

        assertSame(list, result);
        assertEquals(asList("a", "b", "a"), seen);
    }

    @Test
    void eachWhileReturnsTheReceiver() {
        EnumerableList<String> list = receiver();
        List<String> seen = new ArrayList<>();

        EnumerableList<String> result = list.eachWhile(e -> {
            seen.add(e);
            return !e.equals("b");
        });

        assertSame(list, result);
        assertEquals(asList("a", "b"), seen);
    }

    @Test
    void tapReturnsTheReceiver() {
        EnumerableList<String> list = receiver();
        List<EnumerableList<String>> seen = new ArrayList<>();

        EnumerableList<String> result = list.tap(seen::add);

        assertSame(list, result);
        assertEquals(1, seen.size());
        assertSame(list, seen.get(0));
    }

    @Test
    void applyWhenWithFalseConditionReturnsTheReceiver() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.applyWhen(false, l -> l.reverse());

        assertSame(list, result);
    }

    @Test
    void applyUnlessWithTrueConditionReturnsTheReceiver() {
        EnumerableList<String> list = receiver();

        EnumerableList<String> result = list.applyUnless(true, l -> l.reverse());

        assertSame(list, result);
    }

    // throwing callbacks

    @Test
    void eachCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.each(e -> { throw new IllegalStateException(BOOM); }));
    }

    @Test
    void eachWhileCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.eachWhile(e -> { throw new IllegalStateException(BOOM); }));
    }

    @Test
    void filterCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.filter(e -> { throw new IllegalStateException(BOOM); }));
    }

    @Test
    void rejectCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.reject(e -> { throw new IllegalStateException(BOOM); }));
    }

    @Test
    void mapCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.map(e -> { throw new IllegalStateException(BOOM); }));
    }

    @Test
    void flatMapCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.flatMap(e -> { throw new IllegalStateException(BOOM); }));
    }

    @Test
    void zipCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.zip(asList(1, 2, 3), (left, right) -> {
                    throw new IllegalStateException(BOOM);
                }));
    }

    @Test
    void tapCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.tap(l -> { throw new IllegalStateException(BOOM); }));
    }

    @Test
    void applyWhenCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.applyWhen(true, l -> { throw new IllegalStateException(BOOM); }));
    }

    @Test
    void applyUnlessCallbackThatThrowsPropagatesAndLeavesTheReceiver() {
        EnumerableList<String> list = receiver();

        assertPropagatesAndLeavesReceiver(
                list, () -> list.applyUnless(false, l -> {
                    throw new IllegalStateException(BOOM);
                }));
    }

    // independence from the source

    @Test
    void filterResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("a", "b", "c"));
        EnumerableList<String> result = EnumerableList.of(source).filter(e -> !e.equals("b"));

        source.add("a");
        source.clear();

        assertEquals(strings("a", "c"), result);
    }

    @Test
    void concatResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("a", "b", "c"));
        EnumerableList<String> result = EnumerableList.of(source).concat(asList("z"));

        source.add("q");
        source.set(0, "q");

        assertEquals(strings("a", "b", "c", "z"), result);
    }

    @Test
    void reverseResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("a", "b", "c"));
        EnumerableList<String> result = EnumerableList.of(source).reverse();

        source.add("q");
        source.set(0, "q");

        assertEquals(strings("c", "b", "a"), result);
    }

    @Test
    void padResultIgnoresLaterChangesToTheSource() {
        List<String> source = new ArrayList<>(asList("a", "b", "c"));
        EnumerableList<String> result = EnumerableList.of(source).pad(4, "z");

        source.add("q");
        source.set(0, "q");

        assertEquals(strings("a", "b", "c", "z"), result);
    }

    // subtype receivers give a plain list

    @Test
    void filterOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("a", "b", "a").filter(e -> e.equals("a"));

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("a", "a"), result);
    }

    @Test
    void rejectOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("a", "b", "a").reject(e -> e.equals("a"));

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("b"), result);
    }

    @Test
    void concatOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("a", "b").concat(asList("c"));

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("a", "b", "c"), result);
    }

    @Test
    void reverseOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("a", "b").reverse();

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("b", "a"), result);
    }

    @Test
    void padOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("a", "b").pad(3, "z");

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("a", "b", "z"), result);
    }

    @Test
    void mapOnASubtypeGivesAPlainList() {
        EnumerableList<Integer> result = new ArrayBacked("a", "bb").map(e -> e.length());

        assertFalse(ArrayBacked.class.isInstance(result));
        assertEquals(asList(1, 2), result);
    }

    @Test
    void flatMapOnASubtypeGivesAPlainList() {
        EnumerableList<String> result = new ArrayBacked("a", "b").flatMap(e -> asList(e, e));

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("a", "a", "b", "b"), result);
    }

    @Test
    void zipOnASubtypeGivesAPlainList() {
        EnumerableList<String> result =
                new ArrayBacked("a", "b").zip(asList(1, 2), (left, right) -> left + right);

        assertFalse(result instanceof ArrayBacked);
        assertEquals(strings("a1", "b2"), result);
    }
}
