// --- about start ---
// desc: Shared lazy test helpers: counting, closing, one-shot, throwing, failing-pass and
//       paged sources, a retained-sample check and the read-only kit for List, Set and Map.
// outline: PullCountingIterable, CloseCountingSource, OneShotSource, ThrowingSource,
//          FailingPassSource, PagedSource, weakSamples, liveSamples, assertReadOnly, rethrow
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.function.Executable;

/**
 * Sources and checks that the lazy tests share. Each test builds its own instances, so no
 * state carries over between tests. The helpers count what a pass asks of them; they do not
 * decide what the expected values are.
 */
public final class LazyFixtures {

    /** The smallest size a collection needs before the read-only kit can run. */
    private static final int MIN_READ_ONLY_SIZE = 2;

    private LazyFixtures() {
    }

    /**
     * An iterable that counts each {@code iterator()} call, each {@code hasNext()} call and
     * each {@code next()} call, and records the pulls of every pass.
     *
     * @param <T> the element type
     */
    public static final class PullCountingIterable<T> implements Iterable<T> {

        private final List<T> items;
        private final MapFixtures.Counter iterators = new MapFixtures.Counter();
        private final MapFixtures.Counter hasNextCalls = new MapFixtures.Counter();
        private final MapFixtures.Counter nextCalls = new MapFixtures.Counter();
        private final MapFixtures.Counter explicitHasNextCalls = new MapFixtures.Counter();
        private final MapFixtures.Counter explicitNextCalls = new MapFixtures.Counter();
        private final List<String> callLog = new ArrayList<>();
        private final List<Integer> pullsPerPass = new ArrayList<>();

        /**
         * Creates an iterable over a copy of the given items. The copy may hold null elements.
         *
         * @param items the elements, in iteration order
         */
        public PullCountingIterable(List<T> items) {
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
        }

        @Override
        public Iterator<T> iterator() {
            iterators.count++;
            pullsPerPass.add(0);
            return new PassIterator(pullsPerPass.size() - 1);
        }

        /**
         * Returns the number of {@code iterator()} calls so far.
         *
         * @return the iterator call count
         */
        public int iteratorCalls() {
            return iterators.count;
        }

        /**
         * Returns the number of {@code hasNext()} calls so far, over all passes.
         *
         * @return the hasNext call count
         */
        public int hasNextCalls() {
            return hasNextCalls.count;
        }

        /**
         * Returns the number of {@code next()} calls so far, over all passes.
         *
         * @return the next call count
         */
        public int nextCalls() {
            return nextCalls.count;
        }

        /**
         * Returns the {@code next()} calls of each pass, in pass order.
         *
         * @return a copy of the per-pass pull counts
         */
        public List<Integer> pullsPerPass() {
            return List.copyOf(pullsPerPass);
        }

        /**
         * Returns the {@code hasNext()} calls the caller made on the iterators, over all passes.
         * The {@code hasNext()} that {@code next()} makes internally is not counted here.
         *
         * @return the caller's hasNext call count
         */
        public int explicitHasNextCalls() {
            return explicitHasNextCalls.count;
        }

        /**
         * Returns the {@code next()} calls the caller made on the iterators, over all passes.
         *
         * @return the caller's next call count
         */
        public int explicitNextCalls() {
            return explicitNextCalls.count;
        }

        /**
         * Returns the calls the caller made on the iterators, in call order. A
         * {@code hasNext()} entry is {@code hasNext:true} or {@code hasNext:false} with the
         * answer given; a {@code next()} entry is {@code next}. The {@code hasNext()} that
         * {@code next()} makes internally is not logged.
         *
         * @return a copy of the call log
         */
        public List<String> callLog() {
            return List.copyOf(callLog);
        }

        /** Iterator of one pass; it adds to the pull count of that pass only. */
        private final class PassIterator implements Iterator<T> {

            private final int pass;
            private int index;

            PassIterator(int pass) {
                this.pass = pass;
            }

            @Override
            public boolean hasNext() {
                explicitHasNextCalls.count++;
                boolean more = hasMore();
                callLog.add("hasNext:" + more);
                return more;
            }

            @Override
            public T next() {
                explicitNextCalls.count++;
                callLog.add("next");
                if (!hasMore()) {
                    throw new NoSuchElementException("pass has no more elements");
                }
                nextCalls.count++;
                pullsPerPass.set(pass, pullsPerPass.get(pass) + 1);
                return items.get(index++);
            }

            /** Answers hasNext for this pass; counts toward the all-calls hasNext count. */
            private boolean hasMore() {
                hasNextCalls.count++;
                return index < items.size();
            }
        }
    }

    /**
     * A re-iterable source that counts {@code iterator()} and {@code close()} calls. It can
     * fail on {@code iterator()} and on close with any Throwable, Error and checked exceptions
     * included, and it accepts {@code null} elements.
     *
     * @param <T> the element type
     */
    public static final class CloseCountingSource<T> implements Iterable<T>, AutoCloseable {

        private final List<T> items;
        private final Throwable iteratorFailure;
        private final Throwable closeFailure;
        private final int failCloseFrom;
        private int iteratorCalls;
        private int closeCount;

        /**
         * Creates a source whose close succeeds.
         *
         * @param items the elements, in iteration order; {@code null} elements are allowed
         */
        public CloseCountingSource(List<T> items) {
            this(items, null);
        }

        /**
         * Creates a source whose close throws the given failure on every call.
         *
         * @param items        the elements, in iteration order; {@code null} elements are
         *                     allowed
         * @param closeFailure the Throwable that {@code close()} throws, or {@code null} for a
         *                     clean close
         */
        public CloseCountingSource(List<T> items, Throwable closeFailure) {
            this(items, null, closeFailure, 1);
        }

        /**
         * Creates a source with every failure option.
         *
         * @param items           the elements, in iteration order; {@code null} elements are
         *                        allowed
         * @param iteratorFailure the Throwable that {@code iterator()} throws on every call, or
         *                        {@code null} for a working iterator
         * @param closeFailure    the Throwable that {@code close()} throws, or {@code null} for
         *                        a clean close
         * @param failCloseFrom   the number of the first {@code close()} call that throws
         *                        {@code closeFailure}; 1 fails every call
         */
        public CloseCountingSource(List<T> items, Throwable iteratorFailure,
                Throwable closeFailure, int failCloseFrom) {
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
            this.iteratorFailure = iteratorFailure;
            this.closeFailure = closeFailure;
            this.failCloseFrom = failCloseFrom;
        }

        /**
         * Creates a source whose {@code iterator()} throws the given failure and whose close
         * succeeds.
         *
         * @param items           the elements, in iteration order
         * @param iteratorFailure the Throwable that {@code iterator()} throws
         * @param <T>             the element type
         * @return the source
         */
        public static <T> CloseCountingSource<T> failingIterator(List<T> items,
                Throwable iteratorFailure) {
            return new CloseCountingSource<>(items, iteratorFailure, null, 1);
        }

        /**
         * Creates a source whose close throws the given failure from the n-th call on.
         *
         * @param items        the elements, in iteration order
         * @param failFrom     the number of the first {@code close()} call that throws
         * @param closeFailure the Throwable that {@code close()} throws
         * @param <T>          the element type
         * @return the source
         */
        public static <T> CloseCountingSource<T> failingCloseFrom(List<T> items, int failFrom,
                Throwable closeFailure) {
            return new CloseCountingSource<>(items, null, closeFailure, failFrom);
        }

        @Override
        public Iterator<T> iterator() {
            iteratorCalls++;
            if (iteratorFailure != null) {
                LazyFixtures.<RuntimeException>rethrow(iteratorFailure);
            }
            return items.iterator();
        }

        @Override
        public void close() {
            closeCount++;
            if (closeFailure != null && closeCount >= failCloseFrom) {
                LazyFixtures.<RuntimeException>rethrow(closeFailure);
            }
        }

        /**
         * Returns the number of {@code iterator()} calls so far, failed calls included.
         *
         * @return the iterator call count
         */
        public int iteratorCalls() {
            return iteratorCalls;
        }

        /**
         * Returns the number of {@code close()} calls so far.
         *
         * @return the close call count
         */
        public int closeCount() {
            return closeCount;
        }
    }

    /**
     * A source that may be read once: the first {@code iterator()} call works and any later
     * call throws {@link IllegalStateException}.
     *
     * @param <T> the element type
     */
    public static final class OneShotSource<T> implements Iterable<T> {

        private final List<T> items;
        private boolean read;

        /**
         * Creates a one-shot source. The copy may hold null elements.
         *
         * @param items the elements, in iteration order
         */
        public OneShotSource(List<T> items) {
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
        }

        @Override
        public Iterator<T> iterator() {
            if (read) {
                throw new IllegalStateException("one-shot source was already read");
            }
            read = true;
            return items.iterator();
        }
    }

    /**
     * A source whose {@code iterator()} throws the given failure at the start of every pass,
     * before any element is read.
     *
     * @param <T> the element type
     */
    public static final class ThrowingSource<T> implements Iterable<T> {

        private final Throwable failure;

        /**
         * Creates a source that fails when a pass starts.
         *
         * @param failure the Throwable that {@code iterator()} throws
         */
        public ThrowingSource(Throwable failure) {
            this.failure = failure;
        }

        @Override
        public Iterator<T> iterator() {
            LazyFixtures.<RuntimeException>rethrow(failure);
            return Collections.emptyIterator();
        }
    }

    /**
     * A re-iterable source whose every pass fails after a given number of items. The failure is
     * thrown by {@code hasNext()} or by {@code next()}, chosen by the factory method. Each pass
     * starts from the first item, so each pass fails at the same point.
     *
     * @param <T> the element type
     */
    public static final class FailingPassSource<T> implements Iterable<T> {

        private final List<T> items;
        private final int failAfter;
        private final Throwable failure;
        private final boolean failInHasNext;
        private int iteratorCalls;

        private FailingPassSource(List<T> items, int failAfter, Throwable failure,
                boolean failInHasNext) {
            if (failAfter < 0 || failAfter > items.size()) {
                throw new IllegalArgumentException(
                        "failAfter must be between 0 and " + items.size() + ", got " + failAfter);
            }
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
            this.failAfter = failAfter;
            this.failure = failure;
            this.failInHasNext = failInHasNext;
        }

        /**
         * Creates a source whose {@code hasNext()} throws once {@code failAfter} items have been
         * returned.
         *
         * @param items     the elements, in iteration order; {@code null} elements are allowed
         * @param failAfter the number of items each pass returns before {@code hasNext()} throws
         * @param failure   the Throwable that {@code hasNext()} throws
         * @param <T>       the element type
         * @return the source
         * @throws IllegalArgumentException if {@code failAfter} is negative or larger than the
         *                                  number of items
         */
        public static <T> FailingPassSource<T> failingInHasNext(List<T> items, int failAfter,
                Throwable failure) {
            return new FailingPassSource<>(items, failAfter, failure, true);
        }

        /**
         * Creates a source whose {@code next()} throws once {@code failAfter} items have been
         * returned.
         *
         * @param items     the elements, in iteration order; {@code null} elements are allowed
         * @param failAfter the number of items each pass returns before {@code next()} throws
         * @param failure   the Throwable that {@code next()} throws
         * @param <T>       the element type
         * @return the source
         * @throws IllegalArgumentException if {@code failAfter} is negative or larger than the
         *                                  number of items
         */
        public static <T> FailingPassSource<T> failingInNext(List<T> items, int failAfter,
                Throwable failure) {
            return new FailingPassSource<>(items, failAfter, failure, false);
        }

        @Override
        public Iterator<T> iterator() {
            iteratorCalls++;
            return new FailingPassIterator();
        }

        /**
         * Returns the number of {@code iterator()} calls so far, over all passes.
         *
         * @return the iterator call count
         */
        public int iteratorCalls() {
            return iteratorCalls;
        }

        /** Iterator of one pass; it fails at the same point on every pass. */
        private final class FailingPassIterator implements Iterator<T> {

            private int index;

            @Override
            public boolean hasNext() {
                if (failInHasNext && index == failAfter) {
                    LazyFixtures.<RuntimeException>rethrow(failure);
                }
                return index < items.size();
            }

            @Override
            public T next() {
                if (!failInHasNext && index == failAfter) {
                    LazyFixtures.<RuntimeException>rethrow(failure);
                }
                if (index >= items.size()) {
                    throw new NoSuchElementException("pass has no more elements");
                }
                return items.get(index++);
            }
        }
    }

    /**
     * A paged source: each page is fetched by one counted query, made when {@code hasNext()}
     * needs the next element and the current page is used up.
     *
     * @param <T> the element type
     */
    public static final class PagedSource<T> implements Iterable<T> {

        private final List<List<T>> pages;
        private int pageQueries;

        /**
         * Creates a paged source over the given pages, in page order. The copy may hold null
         * elements.
         *
         * @param pages the pages; each page holds its elements in order
         */
        public PagedSource(List<List<T>> pages) {
            this.pages = Collections.unmodifiableList(new ArrayList<>(pages));
        }

        @Override
        public Iterator<T> iterator() {
            return new PageIterator();
        }

        /**
         * Returns the number of page queries made so far, over all passes.
         *
         * @return the page query count
         */
        public int pageQueries() {
            return pageQueries;
        }

        /** Iterator of one pass; it runs one page query per page it fetches. */
        private final class PageIterator implements Iterator<T> {

            private int nextPage;
            private Iterator<T> current = Collections.emptyIterator();

            @Override
            public boolean hasNext() {
                while (!current.hasNext() && nextPage < pages.size()) {
                    pageQueries++;
                    current = pages.get(nextPage++).iterator();
                }
                return current.hasNext();
            }

            @Override
            public T next() {
                if (!hasNext()) {
                    throw new NoSuchElementException("pass has no more elements");
                }
                return current.next();
            }
        }
    }

    /**
     * Holds each element through a weak reference, so a test can check whether the elements
     * are still retained after the caller has dropped them.
     *
     * @param items the elements to watch
     * @param <T>   the element type
     * @return one weak reference per element, in iteration order
     */
    public static <T> List<WeakReference<T>> weakSamples(Iterable<? extends T> items) {
        List<WeakReference<T>> samples = new ArrayList<>();
        for (T item : items) {
            samples.add(new WeakReference<>(item));
        }
        return List.copyOf(samples);
    }

    /**
     * Counts the samples whose element is still reachable.
     *
     * @param samples the references made by {@link #weakSamples(Iterable)}
     * @return the number of references that have not been cleared
     */
    public static int liveSamples(List<? extends WeakReference<?>> samples) {
        int live = 0;
        for (WeakReference<?> sample : samples) {
            if (sample.get() != null) {
                live++;
            }
        }
        return live;
    }

    /**
     * Checks that every mutator of a list is refused with {@link UnsupportedOperationException}:
     * add, remove, set, sort, replaceAll, clear, iterator remove, list iterator set and a
     * sublist clear. The list must have at least two elements, so each mutator has a real
     * element to act on. The kit runs on the list itself; it does not change the list.
     *
     * @param list the read-only list to check
     * @param <T>  the element type
     */
    public static <T> void assertReadOnly(EnumerableList<T> list) {
        assertReadOnly((List<T>) list);
    }

    /**
     * Checks that every mutator of a plain list is refused with
     * {@link UnsupportedOperationException}: add, remove, set, sort, replaceAll, clear,
     * iterator remove, list iterator set and a sublist clear. The list must have at least two
     * elements. The kit runs on the list itself; it does not change the list.
     *
     * @param list the read-only list to check
     * @param <T>  the element type
     */
    public static <T> void assertReadOnly(List<T> list) {
        assertAtLeastTwo(list.size());
        T first = list.get(0);
        T second = list.get(1);
        List<Executable> mutators = List.of(
                () -> list.add(first),
                () -> list.remove(first),
                () -> list.set(0, second),
                () -> list.sort(null),
                () -> list.replaceAll(UnaryOperator.identity()),
                () -> list.clear(),
                () -> {
                    Iterator<T> iterator = list.iterator();
                    iterator.next();
                    iterator.remove();
                },
                () -> {
                    ListIterator<T> listIterator = list.listIterator();
                    listIterator.next();
                    listIterator.set(second);
                },
                () -> list.subList(0, 1).clear());
        assertAllRefused(mutators);
    }

    /**
     * Checks that every mutator of a set is refused with {@link UnsupportedOperationException}:
     * add, remove, clear and iterator remove. The set must have at least two elements.
     *
     * @param set the read-only set to check
     * @param <T> the element type
     */
    public static <T> void assertReadOnly(Set<T> set) {
        assertAtLeastTwo(set.size());
        T first = set.iterator().next();
        List<Executable> mutators = List.of(
                () -> set.add(first),
                () -> set.remove(first),
                () -> set.clear(),
                () -> {
                    Iterator<T> iterator = set.iterator();
                    iterator.next();
                    iterator.remove();
                });
        assertAllRefused(mutators);
    }

    /**
     * Checks that every mutator of a map is refused with {@link UnsupportedOperationException}:
     * put, remove, clear, entry set value, key, value and entry view remove, and entry iterator
     * remove. Then it runs the list kit on every value that is an {@link EnumerableList}, so
     * nested lists of a grouped map are checked too. The map must have at least two entries.
     *
     * @param map the read-only map to check
     * @param <K> the key type
     * @param <V> the value type
     */
    public static <K, V> void assertReadOnly(Map<K, V> map) {
        assertAtLeastTwo(map.size());
        Map.Entry<K, V> entry = map.entrySet().iterator().next();
        K key = entry.getKey();
        V value = entry.getValue();
        List<Executable> mutators = List.of(
                () -> map.put(key, value),
                () -> map.remove(key),
                () -> map.clear(),
                () -> entry.setValue(value),
                () -> map.keySet().remove(key),
                () -> map.values().remove(value),
                () -> map.entrySet().remove(entry),
                () -> {
                    Iterator<Map.Entry<K, V>> iterator = map.entrySet().iterator();
                    iterator.next();
                    iterator.remove();
                });
        assertAllRefused(mutators);
        for (V nested : map.values()) {
            if (nested instanceof EnumerableList<?>) {
                assertReadOnly((EnumerableList<?>) nested);
            }
        }
    }

    private static void assertAtLeastTwo(int size) {
        assertTrue(size >= MIN_READ_ONLY_SIZE,
                () -> "read-only kit needs at least two elements, got " + size);
    }

    private static void assertAllRefused(List<Executable> mutators) {
        for (Executable mutator : mutators) {
            assertThrows(UnsupportedOperationException.class, mutator);
        }
    }

    /**
     * Rethrows a Throwable unchanged, without wrapping it, so a test can make a source or a
     * close fail with any type.
     *
     * @param failure the Throwable to throw
     * @param <E>     the type the compiler sees; callers name {@code RuntimeException}
     * @throws E always, with {@code failure}
     */
    @SuppressWarnings("unchecked")
    private static <E extends Throwable> void rethrow(Throwable failure) throws E {
        throw (E) failure;
    }
}
