// --- about start ---
// desc: Lazy chunkBy step: groups adjacent elements into runs while their keys are equal.
// outline: chunkBy, ChunkByIterator
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.list.ListBridge;

/**
 * Builds the lazy step that groups adjacent elements into runs by a key. Keys are compared with
 * {@link Objects#equals(Object, Object)}, and the key of an element is taken once.
 *
 * <p>The step looks ahead by one element only. The element whose key is not equal is kept as a
 * carry, with its key, and opens the next run on the following pull, so the source is never
 * asked after the deciding element. The carry and the last key live in the iterator of one
 * pass, so two passes over the same step never share them.
 */
final class LazyChunkBy {

    private LazyChunkBy() {
    }

    /**
     * Groups adjacent elements into runs, closing a run when the key of an element is not equal to
     * the key of the element before it.
     *
     * @param parent the step to read
     * @param key    the function that gives the key of an element, which may be {@code null};
     *               the caller has checked that the function is not {@code null}
     * @param <T>    the element type
     * @return the step that yields each run as a read-only list
     */
    static <T> Pipe<EnumerableList<T>> chunkBy(Pipe<T> parent, Function<? super T, ?> key) {
        return guard -> new ChunkByIterator<>(guard, parent.open(guard), key);
    }

    private static final class ChunkByIterator<T> extends PullIterator<EnumerableList<T>> {

        private final PullIterator<T> source;
        private final Function<? super T, ?> key;
        private T carry;
        private Object carryKey;
        private boolean hasCarry;
        private boolean exhausted;

        ChunkByIterator(PassGuard guard, PullIterator<T> source, Function<? super T, ?> key) {
            super(guard);
            this.source = source;
            this.key = key;
        }

        @Override
        boolean advance() {
            if (!hasCarry && (exhausted || !source.hasNext())) {
                exhausted = true;
                return false;
            }
            List<T> run = new ArrayList<>();
            T opening;
            Object lastKey;
            if (hasCarry) {
                opening = carry;
                lastKey = carryKey;
                carry = null;
                carryKey = null;
                hasCarry = false;
            } else {
                opening = source.next();
                lastKey = key.apply(opening);
            }
            run.add(opening);
            while (source.hasNext()) {
                T element = source.next();
                Object newKey = key.apply(element);
                if (!Objects.equals(newKey, lastKey)) {
                    carry = element;
                    carryKey = newKey;
                    hasCarry = true;
                    setNext(ListBridge.keeping(run));
                    return true;
                }
                run.add(element);
                lastKey = newKey;
            }
            exhausted = true;
            setNext(ListBridge.keeping(run));
            return true;
        }
    }
}
