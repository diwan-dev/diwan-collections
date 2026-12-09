// --- about start ---
// desc: Tests that adopt hands a list over without copying it or doing any per-element work.
// outline: EnumerableListAdoptNoCopyTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.AbstractList;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class EnumerableListAdoptNoCopyTest {

    private static final int BIG_SIZE = 100_000;

    private static final class RecordingList<T> extends AbstractList<T> {

        private final int size;
        private final IntFunction<T> generator;
        private int getCalls;
        private int iteratorCalls;
        private int listIteratorCalls;
        private int toArrayCalls;
        private int streamCalls;
        private int subListCalls;
        private int forEachCalls;
        private int spliteratorCalls;

        RecordingList(int size, IntFunction<T> generator) {
            this.size = size;
            this.generator = generator;
        }

        @Override
        public T get(int index) {
            getCalls++;
            return generator.apply(index);
        }

        @Override
        public int size() {
            return size;
        }

        @Override
        public Iterator<T> iterator() {
            iteratorCalls++;
            return super.iterator();
        }

        @Override
        public ListIterator<T> listIterator() {
            listIteratorCalls++;
            return super.listIterator();
        }

        @Override
        public ListIterator<T> listIterator(int index) {
            listIteratorCalls++;
            return super.listIterator(index);
        }

        @Override
        public Object[] toArray() {
            toArrayCalls++;
            return super.toArray();
        }

        @Override
        public <E> E[] toArray(E[] array) {
            toArrayCalls++;
            return super.toArray(array);
        }

        @Override
        public Stream<T> stream() {
            streamCalls++;
            return super.stream();
        }

        @Override
        public List<T> subList(int fromIndex, int toIndex) {
            subListCalls++;
            return super.subList(fromIndex, toIndex);
        }

        @Override
        public void forEach(Consumer<? super T> action) {
            forEachCalls++;
            super.forEach(action);
        }

        @Override
        public Spliterator<T> spliterator() {
            spliteratorCalls++;
            return super.spliterator();
        }

        int getCalls() {
            return getCalls;
        }

        int iteratorCalls() {
            return iteratorCalls;
        }

        int listIteratorCalls() {
            return listIteratorCalls;
        }

        int toArrayCalls() {
            return toArrayCalls;
        }

        int streamCalls() {
            return streamCalls;
        }

        int subListCalls() {
            return subListCalls;
        }

        int forEachCalls() {
            return forEachCalls;
        }

        int spliteratorCalls() {
            return spliteratorCalls;
        }
    }

    @Test
    void adoptingASmallListReadsItOnlyThroughSizeAndGet() {
        RecordingList<String> source = new RecordingList<>(3, index -> "v" + index);

        EnumerableList<String> result = EnumerableList.adopt(source);
        int size = result.size();
        List<String> read = asList(result.get(0), result.get(1), result.get(2));

        assertEquals(3, size);
        assertEquals(asList("v0", "v1", "v2"), read);
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.listIteratorCalls());
        assertEquals(0, source.toArrayCalls());
        assertEquals(0, source.streamCalls());
        assertEquals(0, source.subListCalls());
        assertEquals(0, source.forEachCalls());
        assertEquals(0, source.spliteratorCalls());
    }

    @Test
    void adoptingALargeListDoesNoPerElementWork() {
        RecordingList<Integer> source = new RecordingList<>(BIG_SIZE, index -> index);

        EnumerableList.adopt(source);

        assertEquals(0, source.getCalls());
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.toArrayCalls());
        assertEquals(0, source.streamCalls());
    }

    @Test
    void adoptingALargeListReportsItsSizeWithoutReadingElements() {
        RecordingList<Integer> source = new RecordingList<>(BIG_SIZE, index -> index);

        EnumerableList<Integer> result = EnumerableList.adopt(source);

        assertEquals(BIG_SIZE, result.size());
        assertEquals(0, source.getCalls());
    }
}
