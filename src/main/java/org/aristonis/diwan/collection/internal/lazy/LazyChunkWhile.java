// --- about start ---
// desc: Lazy chunkWhile step: groups consecutive elements into runs while a test holds.
// outline: chunkWhile, ChunkWhileIterator
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.list.ListBridge;

/**
 * Builds the lazy step that groups consecutive elements into runs by a test. It follows the
 * eager rules: the first element of a run is never tested, the test gets a read-only live view of
 * the open run, and a closed run is never reused.
 *
 * <p>The step looks ahead by one element only. The element that the test refuses is kept as a
 * carry and opens the next run on the following pull, so the source is never asked after the
 * deciding element.
 */
final class LazyChunkWhile {

    private LazyChunkWhile() {
    }

    /**
     * Groups consecutive elements into runs, closing a run when the test refuses an element.
     *
     * @param parent the step to read
     * @param test   the test given the next element and a read-only live view of the open run;
     *               the caller has checked that it is not {@code null}
     * @param <T>    the element type
     * @return the step that yields each run as a read-only list
     */
    static <T> Pipe<EnumerableList<T>> chunkWhile(
            Pipe<T> parent, BiPredicate<? super T, ? super List<T>> test) {
        return guard -> new ChunkWhileIterator<>(guard, parent.open(guard), test);
    }

    private static final class ChunkWhileIterator<T> extends PullIterator<EnumerableList<T>> {

        private final PullIterator<T> source;
        private final BiPredicate<? super T, ? super List<T>> test;
        private T carry;
        private boolean hasCarry;
        private boolean exhausted;

        ChunkWhileIterator(PassGuard guard, PullIterator<T> source,
                BiPredicate<? super T, ? super List<T>> test) {
            super(guard);
            this.source = source;
            this.test = test;
        }

        @Override
        boolean advance() {
            if (!hasCarry && (exhausted || !source.hasNext())) {
                exhausted = true;
                return false;
            }
            // A new list per run: a closed run is never reused, so a view the test kept stays
            // valid and shows the finished run.
            List<T> run = new ArrayList<>();
            List<T> view = Collections.unmodifiableList(run);
            run.add(openingElement());
            while (source.hasNext()) {
                T element = source.next();
                if (!test.test(element, view)) {
                    carry = element;
                    hasCarry = true;
                    setNext(ListBridge.keeping(run));
                    return true;
                }
                run.add(element);
            }
            exhausted = true;
            setNext(ListBridge.keeping(run));
            return true;
        }

        private T openingElement() {
            if (!hasCarry) {
                return source.next();
            }
            T element = carry;
            carry = null;
            hasCarry = false;
            return element;
        }
    }
}
