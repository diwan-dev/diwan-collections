// --- about start ---
// desc: Tests that operations read a one-shot iterable once and need no index lookups.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.junit.jupiter.api.Test;

class EnumerableListReadOnceTest {

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static final class CountingIterable<E> implements Iterable<E> {
        private final List<E> items;
        private int iteratorCalls;

        CountingIterable(List<E> items) {
            this.items = items;
        }

        int iteratorCalls() {
            return iteratorCalls;
        }

        @Override
        public Iterator<E> iterator() {
            iteratorCalls++;
            if (iteratorCalls > 1) {
                throw new IllegalStateException("iterator() called twice");
            }
            return items.iterator();
        }
    }

    private static final class NoLookupList extends AbstractEnumerableList<String> {
        private final String[] items;

        NoLookupList(String... items) {
            this.items = items.clone();
        }

        @Override
        public String get(int index) {
            return items[index];
        }

        @Override
        public int size() {
            return items.length;
        }

        @Override
        public boolean contains(Object o) {
            throw new AssertionError("contains must not be called");
        }

        @Override
        public boolean containsAll(Collection<?> c) {
            throw new AssertionError("containsAll must not be called");
        }

        @Override
        public int indexOf(Object o) {
            throw new AssertionError("indexOf must not be called");
        }

        @Override
        public int lastIndexOf(Object o) {
            throw new AssertionError("lastIndexOf must not be called");
        }

        @Override
        public Optional<String> findFirst(Predicate<? super String> test) {
            throw new AssertionError("findFirst must not be called");
        }

        @Override
        public boolean containsWhere(Predicate<? super String> test) {
            throw new AssertionError("containsWhere must not be called");
        }

        @Override
        public boolean doesntContainWhere(Predicate<? super String> test) {
            throw new AssertionError("doesntContainWhere must not be called");
        }

        @Override
        public int search(Predicate<? super String> test) {
            throw new AssertionError("search must not be called");
        }
    }

    // one-shot iterables

    @Test
    void concatReadsAOneShotIterableOnce() {
        EnumerableList<String> list = strings("a", "b");
        CountingIterable<String> oneShot = new CountingIterable<>(asList("c", "d"));

        EnumerableList<String> result = list.concat(oneShot);

        assertEquals(asList("a", "b", "c", "d"), result);
        assertEquals(1, oneShot.iteratorCalls());
    }

    @Test
    void zipReadsAOneShotOtherOnce() {
        EnumerableList<String> list = strings("a", "b", "c");
        CountingIterable<Integer> oneShot = new CountingIterable<>(asList(1, 2, 3));

        EnumerableList<String> result = list.zip(oneShot, (s, n) -> s + n);

        assertEquals(asList("a1", "b2", "c3"), result);
        assertEquals(1, oneShot.iteratorCalls());
    }

    @Test
    void zipReadsAOneShotOtherOnceWhenOtherIsLonger() {
        EnumerableList<String> list = strings("a");
        CountingIterable<Integer> oneShot = new CountingIterable<>(asList(1, 2));

        EnumerableList<String> result = list.zip(oneShot, (s, n) -> s + n);

        assertEquals(asList("a1", "null2"), result);
        assertEquals(1, oneShot.iteratorCalls());
    }

    @Test
    void flatMapReadsEachOneShotResultOnce() {
        EnumerableList<String> list = strings("a", "b", "c");
        List<CountingIterable<String>> created = new ArrayList<>();

        EnumerableList<String> result = list.flatMap(s -> {
            CountingIterable<String> oneShot = new CountingIterable<>(asList(s + "1", s + "2"));
            created.add(oneShot);
            return oneShot;
        });

        assertEquals(asList("a1", "a2", "b1", "b2", "c1", "c2"), result);
        assertEquals(3, created.size());
        for (CountingIterable<String> oneShot : created) {
            assertEquals(1, oneShot.iteratorCalls());
        }
    }

    // no lookup on the receiver

    @Test
    void filterWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "bb", "c");

        assertEquals(asList("bb"), list.filter(s -> s.length() > 1));
    }

    @Test
    void rejectWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "bb", "c");

        assertEquals(asList("a", "c"), list.reject(s -> s.length() > 1));
    }

    @Test
    void mapWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "bb");

        assertEquals(asList(1, 2), list.map(String::length));
    }

    @Test
    void flatMapWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");

        assertEquals(asList("a", "a", "b", "b"), list.flatMap(s -> asList(s, s)));
    }

    @Test
    void eachWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");
        List<String> seen = new ArrayList<>();

        EnumerableList<String> result = list.each(seen::add);

        assertEquals(asList("a", "b"), seen);
        assertSame(list, result);
    }

    @Test
    void eachWhileWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b", "c");
        List<String> seen = new ArrayList<>();

        EnumerableList<String> result = list.eachWhile(s -> {
            seen.add(s);
            return !s.equals("b");
        });

        assertEquals(asList("a", "b"), seen);
        assertSame(list, result);
    }

    @Test
    void tapWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");
        List<EnumerableList<String>> seen = new ArrayList<>();

        EnumerableList<String> result = list.tap(seen::add);

        assertEquals(1, seen.size());
        assertSame(list, seen.get(0));
        assertSame(list, result);
    }

    @Test
    void pipeWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b", "c");

        int size = list.pipe(EnumerableList::size);

        assertEquals(3, size);
    }

    @Test
    void applyWhenWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");

        EnumerableList<String> result = list.applyWhen(true, l -> l.map(s -> s + "!"));

        assertEquals(asList("a!", "b!"), result);
    }

    @Test
    void applyWhenWithOtherwiseWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");

        EnumerableList<String> result =
                list.applyWhen(false, l -> l.map(s -> s + "!"), l -> l.reverse());

        assertEquals(asList("b", "a"), result);
    }

    @Test
    void applyUnlessWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");

        EnumerableList<String> result = list.applyUnless(false, l -> l.map(s -> s + "!"));

        assertEquals(asList("a!", "b!"), result);
    }

    @Test
    void applyUnlessWithOtherwiseWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");

        EnumerableList<String> result =
                list.applyUnless(true, l -> l.map(s -> s + "!"), l -> l.reverse());

        assertEquals(asList("b", "a"), result);
    }

    @Test
    void concatWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");

        assertEquals(asList("a", "b", "c"), list.concat(asList("c")));
    }

    @Test
    void reverseWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b", "c");

        assertEquals(asList("c", "b", "a"), list.reverse());
    }

    @Test
    void zipWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");

        assertEquals(asList("a1", "b2"), list.zip(asList(1, 2), (s, n) -> s + n));
    }

    @Test
    void padWorksWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b");

        assertEquals(asList("a", "b", "x", "x"), list.pad(4, "x"));
        assertEquals(asList("x", "x", "a", "b"), list.pad(-4, "x"));
    }

    @Test
    void flatSubsetMethodsFinishWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b", "c", "d", "e");

        assertEquals(2, list.take(2).size());
        assertEquals(4, list.skip(1).size());
        assertEquals(4, list.slice(1).size());
        assertEquals(1, list.slice(1, 1).size());
        assertEquals(3, list.nth(2).size());
        assertEquals(2, list.nth(2, 1).size());
        assertEquals(2, list.forPage(1, 2).size());
        assertEquals(2, list.takeUntil(s -> s.equals("c")).size());
        assertEquals(2, list.takeWhile(s -> !s.equals("c")).size());
        assertEquals(3, list.skipUntil(s -> s.equals("c")).size());
        assertEquals(3, list.skipWhile(s -> !s.equals("c")).size());
    }

    @Test
    void nestedMethodsFinishWithoutLookups() {
        NoLookupList list = new NoLookupList("a", "b", "c", "d", "e");

        assertEquals(asList(2, 2, 1), list.chunk(2).map(List::size));
        assertEquals(
                asList(2, 2, 1),
                list.chunkWhile((item, chunk) -> chunk.size() < 2).map(List::size));
        assertEquals(asList(3, 2), list.split(2).map(List::size));
        assertEquals(asList(3, 2), list.splitIn(2).map(List::size));
        assertEquals(asList(2, 2, 2, 2), list.sliding(2).map(List::size));
        assertEquals(asList(2, 2, 2, 2), list.sliding(2, 1).map(List::size));
    }
}
