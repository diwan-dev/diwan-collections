// --- about start ---
// desc: Takes, skips and slices a list into a flat subset, behind the subset members.
// outline: slice, take, takeLast, skip, nth, forPage, takeUntil, takeWhile, skipUntil, skipWhile
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsCountTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSizeTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsStepTooSmallException;

/** Holds the loops that take, skip and slice a list into a flat subset. */
public final class ListSlicing {

    private ListSlicing() {
    }

    /**
     * Returns the elements from an offset to the end.
     *
     * @param source the list to read
     * @param offset the start; below zero it counts from the end, and it is clamped to the list
     * @param <T> the element type
     * @return the elements from the offset on, in source order
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> slice(List<T> source, int offset) {
        return tail(source, offset, 1, "slice");
    }

    /**
     * Returns a run of elements from an offset.
     *
     * @param source the list to read
     * @param offset the start; below zero it counts from the end, and it is clamped to the list
     * @param length the most elements to take; below zero it stops that many before the end
     * @param <T> the element type
     * @return the selected elements, in source order
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> slice(List<T> source, int offset, int length) {
        return window(source, offset, length, 1, "slice");
    }

    // Every number below is a long: Integer.MIN_VALUE cannot be negated or added to without
    // overflow, and the next kept position can pass the int range with a huge step.

    /**
     * Resolves a signed offset to a start position inside the list.
     *
     * @param size the element count of the list
     * @param offset the signed offset
     * @return the start position, from zero to the size
     */
    private static long startOf(int size, long offset) {
        return offset >= 0 ? Math.min(offset, size) : Math.max(size + offset, 0);
    }

    /**
     * Collects the elements from an offset to the end.
     *
     * @param source the list to read
     * @param offset the signed start offset
     * @param step the distance between kept positions
     * @param member the name of the running operation, used in the error
     * @param <T> the element type
     * @return the kept elements
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    private static <T> EnumerableList<T> tail(
            List<T> source, long offset, int step, String member) {
        long start = startOf(source.size(), offset);
        return collect(source, start, source.size(), step, member);
    }

    /**
     * Collects a window of elements from an offset.
     *
     * @param source the list to read
     * @param offset the signed start offset
     * @param length the most elements to take; below zero it stops that many before the end
     * @param step the distance between kept positions
     * @param member the name of the running operation, used in the error
     * @param <T> the element type
     * @return the kept elements
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    private static <T> EnumerableList<T> window(
            List<T> source, long offset, long length, int step, String member) {
        int size = source.size();
        long start = startOf(size, offset);
        long end = length >= 0 ? Math.min(start + length, size) : size + length;
        return collect(source, start, end, step, member);
    }

    /**
     * Reads the list once and keeps every step-th element from the start up to the end.
     *
     * @param source the list to read
     * @param start the first position to keep
     * @param end the position where reading stops, exclusive
     * @param step the distance between kept positions
     * @param member the name of the running operation, used in the error
     * @param <T> the element type
     * @return the kept elements
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    private static <T> EnumerableList<T> collect(
            List<T> source, long start, long end, int step, String member) {
        List<T> working = new ArrayList<>();
        if (end > start) {
            Iterator<T> iterator = source.iterator();
            long position = 0;
            long next = start;
            while (position < end && iterator.hasNext()) {
                T element = iterator.next();
                if (position == next) {
                    working.add(element);
                    next += step;
                }
                position++;
            }
        }
        return ListResults.keep(source, working, member);
    }

    /**
     * Takes the first elements, up to a count.
     *
     * @param source the list to read
     * @param count the most elements to take, at least zero
     * @param <T> the element type
     * @return the first elements, in source order
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> take(List<T> source, int count) {
        requireCount("take", count);
        return window(source, 0, count, 1, "take");
    }

    /**
     * Takes the last elements, up to a count.
     *
     * @param source the list to read
     * @param count the most elements to take, at least zero
     * @param <T> the element type
     * @return the last elements, in source order
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> takeLast(List<T> source, int count) {
        requireCount("takeLast", count);
        return window(source, -(long) count, count, 1, "takeLast");
    }

    /**
     * Leaves out the first elements, up to a count.
     *
     * @param source the list to read
     * @param count the number of leading elements to leave out, at least zero
     * @param <T> the element type
     * @return the elements after the skipped ones, in source order
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> skip(List<T> source, int count) {
        requireCount("skip", count);
        return tail(source, count, 1, "skip");
    }

    private static void requireCount(String member, int count) {
        if (count < 0) {
            throw new DiwanCollectionsCountTooSmallException(member, count);
        }
    }

    /**
     * Keeps every step-th element from an offset.
     *
     * @param source the list to read
     * @param step the distance between kept positions, at least one
     * @param offset the signed position of the first kept element; below zero it counts from
     *     the end
     * @param <T> the element type
     * @return the kept elements, in source order
     * @throws DiwanCollectionsStepTooSmallException if the step is below
     *     one, or with {@link DiwanCollectionsNullCallbackResultException} if {@code newList}
     *     returns {@code null}
     */
    public static <T> EnumerableList<T> nth(List<T> source, int step, int offset) {
        if (step < 1) {
            throw new DiwanCollectionsStepTooSmallException("nth", step);
        }
        return tail(source, offset, step, "nth");
    }

    /**
     * Keeps every step-th element from the start.
     *
     * @param source the list to read
     * @param step the distance between kept positions, at least one
     * @param <T> the element type
     * @return the kept elements, in source order
     * @throws DiwanCollectionsStepTooSmallException if the step is below
     *     one, or with {@link DiwanCollectionsNullCallbackResultException} if {@code newList}
     *     returns {@code null}
     */
    public static <T> EnumerableList<T> nth(List<T> source, int step) {
        return nth(source, step, 0);
    }

    /**
     * Keeps one page of elements, counting pages from 1.
     *
     * @param source the list to read
     * @param page the page number, starting at 1; a page of 0 or less is the first page
     * @param perPage the number of elements on a full page, at least one
     * @param <T> the element type
     * @return the elements of the page, in source order
     * @throws DiwanCollectionsSizeTooSmallException if {@code perPage} is
     *     below one, or with {@link DiwanCollectionsNullCallbackResultException} if
     *     {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> forPage(List<T> source, int page, int perPage) {
        if (perPage < 1) {
            throw new DiwanCollectionsSizeTooSmallException("forPage", "perPage", perPage);
        }
        // The long cast widens before the product, so a large page and page size do not overflow.
        long offset = Math.max(0L, ((long) page - 1) * perPage);
        return window(source, offset, perPage, 1, "forPage");
    }

    /**
     * Keeps the elements before the first one the test accepts.
     *
     * @param source the list to read
     * @param test the test that ends the run, called once per element until it accepts one
     * @param <T> the element type
     * @return the elements before the first accepted one, in source order
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> takeUntil(List<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return leading(source, test, "takeUntil");
    }

    /**
     * Keeps the leading run of elements the test accepts.
     *
     * @param source the list to read
     * @param test the test each leading element must pass to stay
     * @param <T> the element type
     * @return the leading elements that pass, in source order
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> takeWhile(List<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return leading(source, element -> !test.test(element), "takeWhile");
    }

    /**
     * Drops the elements before the first one the test accepts.
     *
     * @param source the list to read
     * @param test the test that finds the first element to keep
     * @param <T> the element type
     * @return the first accepted element and the rest, in source order
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> skipUntil(List<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return trailing(source, test, "skipUntil");
    }

    /**
     * Drops the leading run of elements the test accepts.
     *
     * @param source the list to read
     * @param test the test each leading element must pass to be dropped
     * @param <T> the element type
     * @return the first rejected element and the rest, in source order
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> skipWhile(List<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return trailing(source, element -> !test.test(element), "skipWhile");
    }

    /**
     * Collects the elements before the first one the stop test accepts.
     *
     * @param source the list to read
     * @param stop the test that ends the run, called once per element until it accepts one
     * @param member the name of the running operation, used in the error
     * @param <T> the element type
     * @return the elements before the stopping one, in source order
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    private static <T> EnumerableList<T> leading(
            List<T> source, Predicate<? super T> stop, String member) {
        List<T> working = new ArrayList<>();
        for (T element : source) {
            if (stop.test(element)) {
                break;
            }
            working.add(element);
        }
        return ListResults.keep(source, working, member);
    }

    /**
     * Collects the elements from the first one the begin test accepts to the end.
     *
     * @param source the list to read
     * @param begin the test that starts the run; it is not called again once it accepts one
     * @param member the name of the running operation, used in the error
     * @param <T> the element type
     * @return the elements from the first accepted one on, in source order
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    private static <T> EnumerableList<T> trailing(
            List<T> source, Predicate<? super T> begin, String member) {
        List<T> working = new ArrayList<>();
        boolean started = false;
        for (T element : source) {
            if (!started && begin.test(element)) {
                started = true;
            }
            if (started) {
                working.add(element);
            }
        }
        return ListResults.keep(source, working, member);
    }
}
