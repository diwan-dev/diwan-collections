// --- about start ---
// desc: Groups a list into lists of lists; the loops behind the nested members of EnumerableList.
// outline: requireSize, requireStep, chunk, chunkWhile, chunkBy, split, splitIn, sliding
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsGroupCountTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSizeTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsStepTooSmallException;

/** Holds the loops that group a list into lists of lists. */
public final class ListChunking {

    private ListChunking() {
    }

    /**
     * Checks that a window or chunk size is at least 1.
     *
     * @param member the name of the operation that takes the size, used in the error
     * @param size the requested size
     * @throws DiwanCollectionsSizeTooSmallException if {@code size} is below 1
     */
    public static void requireSize(String member, int size) {
        if (size < 1) {
            throw new DiwanCollectionsSizeTooSmallException(member, "size", size);
        }
    }

    /**
     * Checks that a step is at least 1.
     *
     * @param member the name of the operation that takes the step, used in the error
     * @param step the requested step
     * @throws DiwanCollectionsStepTooSmallException if {@code step} is below 1
     */
    public static void requireStep(String member, int step) {
        if (step < 1) {
            throw new DiwanCollectionsStepTooSmallException(member, step);
        }
    }

    /**
     * Splits a list into lists of a given size, the last one smaller when needed.
     *
     * @param source the list to read
     * @param size the elements in each inner list; at least 1
     * @param <T> the element type
     * @return the inner lists in source order, in a plain outer list
     * @throws DiwanCollectionsSizeTooSmallException if {@code size} is
     *     below 1, or with {@link DiwanCollectionsNullCallbackResultException} if {@code newList}
     *     returns
     *     {@code null}
     */
    public static <T> EnumerableList<EnumerableList<T>> chunk(List<T> source, int size) {
        requireSize("chunk", size);
        return chunked(source, ListReshaping.copyOf(source), size, "chunk");
    }

    /**
     * Cuts a snapshot into consecutive inner lists of at most a given size.
     *
     * @param source the list the operation ran on, which picks the inner list builder
     * @param snapshot the elements to cut, already read once
     * @param size the elements in each inner list; at least 1
     * @param member the name of the running operation, used in the error
     * @param <T> the element type
     * @return the inner lists in order, in a plain outer list
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    private static <T> EnumerableList<EnumerableList<T>> chunked(
            List<T> source, List<T> snapshot, int size, String member) {
        int count = snapshot.size();
        List<EnumerableList<T>> parts = new ArrayList<>();
        for (long from = 0; from < count; from += size) {
            parts.add(piece(source, snapshot, (int) from, (int) Math.min(from + size, count),
                    member));
        }
        return EnumerableList.of(parts);
    }

    /**
     * Builds one inner list from a range of the snapshot.
     *
     * @param source the list the operation ran on, which picks the inner list builder
     * @param snapshot the elements being cut
     * @param from the first index, inclusive
     * @param to the last index, exclusive
     * @param member the name of the running operation, used in the error
     * @param <T> the element type
     * @return the inner list holding a copy of the range
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    private static <T> EnumerableList<T> piece(
            List<T> source, List<T> snapshot, int from, int to, String member) {
        // Windows may overlap and share the snapshot, so each inner list gets its own copy.
        return ListResults.keep(source, new ArrayList<>(snapshot.subList(from, to)), member);
    }

    /**
     * Groups a list into runs, closing a run when the test rejects the next element.
     *
     * @param source the list to read
     * @param test the test given the next element and a read-only view of the run so far
     * @param <T> the element type
     * @return the runs in source order, in a plain outer list
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<EnumerableList<T>> chunkWhile(
            List<T> source, BiPredicate<? super T, ? super List<T>> test) {
        Objects.requireNonNull(test, "test");
        Iterator<T> it = source.iterator();
        List<EnumerableList<T>> parts = new ArrayList<>();
        if (!it.hasNext()) {
            return EnumerableList.of(parts);
        }
        List<T> working = new ArrayList<>();
        List<T> view = Collections.unmodifiableList(working);
        working.add(it.next());
        while (it.hasNext()) {
            T element = it.next();
            if (test.test(element, view)) {
                working.add(element);
            } else {
                parts.add(ListResults.keep(source, working, "chunkWhile"));
                // A closed run is never reused, so a view kept by the test shows the finished run.
                working = new ArrayList<>();
                view = Collections.unmodifiableList(working);
                working.add(element);
            }
        }
        parts.add(ListResults.keep(source, working, "chunkWhile"));
        return EnumerableList.of(parts);
    }

    /**
     * Groups a list into runs of adjacent elements whose keys are equal.
     *
     * <p>Keys are compared with {@link Objects#equals(Object, Object)}, each against the key
     * of the element before it.
     *
     * @param source the list to read
     * @param key the function that gives the key of an element, called once per element
     * @param <T> the element type
     * @return the runs in source order, in a plain outer list
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<EnumerableList<T>> chunkBy(
            List<T> source, Function<? super T, ?> key) {
        Objects.requireNonNull(key, "key");
        List<EnumerableList<T>> parts = new ArrayList<>();
        List<T> run = null;
        // A null key is a valid key, so "no previous key" is the run being null.
        Object lastKey = null;
        for (T element : source) {
            Object newKey = key.apply(element);
            if (run != null && Objects.equals(newKey, lastKey)) {
                run.add(element);
            } else {
                if (run != null) {
                    parts.add(ListResults.keep(source, run, "chunkBy"));
                }
                run = new ArrayList<>();
                run.add(element);
            }
            lastKey = newKey;
        }
        if (run != null) {
            parts.add(ListResults.keep(source, run, "chunkBy"));
        }
        return EnumerableList.of(parts);
    }

    /**
     * Splits a list into at most a given number of groups, the larger ones first.
     *
     * @param source the list to read
     * @param groups the most inner lists to build; at least 1
     * @param <T> the element type
     * @return the inner lists in source order, none empty, in a plain outer list
     * @throws DiwanCollectionsGroupCountTooSmallException if
     *     {@code groups} is below 1, or with {@link DiwanCollectionsNullCallbackResultException}
     *     if
     *     {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<EnumerableList<T>> split(List<T> source, int groups) {
        if (groups < 1) {
            throw new DiwanCollectionsGroupCountTooSmallException("split", groups);
        }
        List<T> snapshot = ListReshaping.copyOf(source);
        int count = snapshot.size();
        int groupSize = count / groups;
        int remain = count % groups;
        List<EnumerableList<T>> parts = new ArrayList<>();
        int from = 0;
        for (int i = 0; i < groups; i++) {
            int length = groupSize + (i < remain ? 1 : 0);
            if (length == 0) {
                break;
            }
            parts.add(piece(source, snapshot, from, from + length, "split"));
            from += length;
        }
        return EnumerableList.of(parts);
    }

    /**
     * Splits a list into equal chunks filled from the front, giving at most a given number
     * of lists.
     *
     * @param source the list to read
     * @param groups the most inner lists to build; at least 1
     * @param <T> the element type
     * @return the inner lists in source order, none empty, in a plain outer list
     * @throws DiwanCollectionsGroupCountTooSmallException if
     *     {@code groups} is below 1, or with {@link DiwanCollectionsNullCallbackResultException}
     *     if
     *     {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<EnumerableList<T>> splitIn(List<T> source, int groups) {
        if (groups < 1) {
            throw new DiwanCollectionsGroupCountTooSmallException("splitIn", groups);
        }
        List<T> snapshot = ListReshaping.copyOf(source);
        int count = snapshot.size();
        if (count == 0) {
            return EnumerableList.of(new ArrayList<EnumerableList<T>>());
        }
        int size = (int) (((long) count + groups - 1) / groups);
        return chunked(source, snapshot, size, "splitIn");
    }

    /**
     * Cuts a list into overlapping windows of a given size, moving a given step each time.
     *
     * @param source the list to read
     * @param size the elements in each window; at least 1
     * @param step the distance between the starts of two windows; at least 1
     * @param <T> the element type
     * @return the full windows in source order, in a plain outer list; empty when the list
     *     is shorter than {@code size}
     * @throws DiwanCollectionsSizeTooSmallException if {@code size} is
     *     below 1, or with {@link DiwanCollectionsStepTooSmallException} if {@code step} is below
     *     1, or with
     *     {@link DiwanCollectionsNullCallbackResultException} if {@code newList} returns {@code
     *     null}
     */
    public static <T> EnumerableList<EnumerableList<T>> sliding(
            List<T> source, int size, int step) {
        requireSize("sliding", size);
        requireStep("sliding", step);
        List<T> snapshot = ListReshaping.copyOf(source);
        int count = snapshot.size();
        List<EnumerableList<T>> parts = new ArrayList<>();
        for (long start = 0; start + size <= count; start += step) {
            parts.add(piece(source, snapshot, (int) start, (int) (start + size), "sliding"));
        }
        return EnumerableList.of(parts);
    }

    /**
     * Cuts a list into overlapping windows of a given size, moving one element each time.
     *
     * @param source the list to read
     * @param size the elements in each window; at least 1
     * @param <T> the element type
     * @return the full windows in source order, in a plain outer list; empty when the list
     *     is shorter than {@code size}
     * @throws DiwanCollectionsSizeTooSmallException if {@code size} is
     *     below 1, or with {@link DiwanCollectionsNullCallbackResultException} if {@code newList}
     *     returns
     *     {@code null}
     */
    public static <T> EnumerableList<EnumerableList<T>> sliding(List<T> source, int size) {
        return sliding(source, size, 1);
    }
}
