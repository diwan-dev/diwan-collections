// --- about start ---
// desc: Tests LazyLastN: last n, short and empty sources, huge counts, whole source read first,
//   null elements and the close at the end of the read.
// outline: LazyLastNTest
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Tests {@link LazyLastN} over a test-local counting source. */
class LazyLastNTest {

    private static final class CountingSource extends PullIterator<Integer> {

        private final List<Integer> items;
        private int index;
        private int pulls;

        CountingSource(PassGuard guard, List<Integer> items) {
            super(guard);
            this.items = items;
        }

        @Override
        boolean advance() {
            if (index < items.size()) {
                pulls++;
                setNext(items.get(index++));
                return true;
            }
            return false;
        }
    }

    private static List<Integer> drain(PullIterator<Integer> it) {
        List<Integer> out = new ArrayList<>();
        while (it.hasNext()) {
            out.add(it.next());
        }
        return out;
    }

    private static List<Integer> lastOf(long count, Integer... items) {
        PassGuard guard = new PassGuard(null);
        CountingSource source = new CountingSource(guard, Arrays.asList(items));
        return drain(LazyLastN.lastOf(source, guard, count));
    }

    @Test
    void yieldsLastTwoOfSixInOrder() {
        assertEquals(Arrays.asList(5, 6), lastOf(2, 1, 2, 3, 4, 5, 6));
    }

    @Test
    void yieldsWholeSourceWhenCountIsLarger() {
        assertEquals(Arrays.asList(1, 2), lastOf(5, 1, 2));
    }

    @Test
    void yieldsNothingForEmptySource() {
        assertTrue(lastOf(3).isEmpty());
    }

    @Test
    void handlesIntegerMaxValueCountWithoutLargeBuffer() {
        assertEquals(Arrays.asList(1, 2, 3), lastOf(Integer.MAX_VALUE, 1, 2, 3));
    }

    @Test
    void handlesIntegerMinValueCountWidenedThroughLong() {
        long count = -(long) Integer.MIN_VALUE;

        assertEquals(Arrays.asList(1, 2, 3), lastOf(count, 1, 2, 3));
    }

    @Test
    void readsWholeSourceBeforeTheFirstItem() {
        PassGuard guard = new PassGuard(null);
        CountingSource source = new CountingSource(guard, List.of(1, 2, 3, 4, 5, 6));
        PullIterator<Integer> it = LazyLastN.lastOf(source, guard, 2);

        assertTrue(it.hasNext());

        assertEquals(6, source.pulls);
        assertEquals(5, it.next());
    }

    @Test
    void keepsNullElements() {
        assertEquals(Arrays.asList(null, null), lastOf(2, 1, null, null));
    }

    @Test
    void closesSourceOnceAtTheEndOfTheRead() {
        AtomicInteger closes = new AtomicInteger();
        PassGuard guard = new PassGuard(closes::incrementAndGet);
        guard.markStarted();
        CountingSource source = new CountingSource(guard, List.of(1, 2, 3));
        PullIterator<Integer> it = LazyLastN.lastOf(source, guard, 2);

        it.hasNext();

        assertEquals(1, closes.get());
        assertEquals(Arrays.asList(2, 3), drain(it));
        assertEquals(1, closes.get());
    }
}
