// --- about start ---
// desc: Size-based grouping pipes of a lazy chain: chunk and sliding.
// outline: chunk, sliding; ChunkIterator, SlidingIterator
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.internal.ListChunking;
import org.aristonis.diwan.collection.list.ListBridge;

/**
 * Pipes that group a lazy chain into lists of a fixed size. Each pipe pulls the upstream only
 * when its own iterator is pulled, and an argument error is thrown when the step is built, before
 * any read.
 *
 * <p>{@code chunk} reads exactly {@code size} elements per list and asks the upstream for nothing
 * after the element that completes a list. {@code sliding} yields a window as soon as it is full
 * and reads the elements between windows on the next pull. Every emitted list is read-only and
 * independent of the others. No buffer is sized from {@code size} or {@code step}, and every
 * counter is a {@code long} or an element count, so {@code Integer.MAX_VALUE} does not wrap.
 */
final class LazyChunking {

    private LazyChunking() {
    }

    /**
     * Cuts the chain into lists of {@code size} elements, the last list smaller when elements are
     * left over.
     *
     * @param parent the step to read from
     * @param size   the elements in each list, at least 1
     * @param <T>    the element type
     * @return a pipe of read-only lists in source order
     * @throws NullPointerException if {@code parent} is {@code null}
     * @throws org.aristonis.diwan.collection.exception.DiwanCollectionsSizeTooSmallException if
     *     {@code size} is below 1
     */
    static <T> Pipe<EnumerableList<T>> chunk(Pipe<T> parent, int size) {
        Objects.requireNonNull(parent, "parent");
        ListChunking.requireSize("chunk", size);
        return guard -> new ChunkIterator<>(guard, parent.open(guard), size);
    }

    /**
     * Slides a window of {@code size} elements over the chain, moving {@code step} elements each
     * time. Only full windows are yielded.
     *
     * @param parent the step to read from
     * @param size   the elements in each window, at least 1
     * @param step   the distance between window starts, at least 1
     * @param <T>    the element type
     * @return a pipe of read-only windows in source order
     * @throws NullPointerException if {@code parent} is {@code null}
     * @throws org.aristonis.diwan.collection.exception.DiwanCollectionsSizeTooSmallException if
     *     {@code size} is below 1
     * @throws org.aristonis.diwan.collection.exception.DiwanCollectionsStepTooSmallException if
     *     {@code step} is below 1 and {@code size} is valid
     */
    static <T> Pipe<EnumerableList<T>> sliding(Pipe<T> parent, int size, int step) {
        Objects.requireNonNull(parent, "parent");
        ListChunking.requireSize("sliding", size);
        ListChunking.requireStep("sliding", step);
        return guard -> new SlidingIterator<>(guard, parent.open(guard), size, step);
    }

    private static final class ChunkIterator<T> extends PullIterator<EnumerableList<T>> {

        private final PullIterator<T> source;
        private final int size;
        private boolean upstreamDone;

        ChunkIterator(PassGuard guard, PullIterator<T> source, int size) {
            super(guard);
            this.source = source;
            this.size = size;
        }

        @Override
        boolean advance() {
            if (upstreamDone) {
                return false;
            }
            List<T> buffer = new ArrayList<>();
            while (buffer.size() < size && source.hasNext()) {
                buffer.add(source.next());
            }
            if (buffer.size() < size) {
                upstreamDone = true;
            }
            if (buffer.isEmpty()) {
                return false;
            }
            setNext(ListBridge.keeping(buffer));
            return true;
        }
    }

    private static final class SlidingIterator<T> extends PullIterator<EnumerableList<T>> {

        private final PullIterator<T> source;
        private final int size;
        private final int step;
        private final List<T> window = new ArrayList<>();
        private long pendingSkip;
        private boolean primed;

        SlidingIterator(PassGuard guard, PullIterator<T> source, int size, int step) {
            super(guard);
            this.source = source;
            this.size = size;
            this.step = step;
        }

        @Override
        boolean advance() {
            if (primed && !dropPreviousWindow()) {
                return false;
            }
            while (window.size() < size && source.hasNext()) {
                window.add(source.next());
            }
            if (window.size() < size) {
                return false;
            }
            primed = true;
            setNext(ListBridge.copying(window));
            return true;
        }

        private boolean dropPreviousWindow() {
            if (step >= size) {
                window.clear();
                pendingSkip = (long) step - size;
            } else {
                window.subList(0, step).clear();
            }
            while (pendingSkip > 0 && source.hasNext()) {
                source.next();
                pendingSkip--;
            }
            return pendingSkip == 0;
        }
    }
}
