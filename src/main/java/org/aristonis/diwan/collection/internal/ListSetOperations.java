// --- about start ---
// desc: Set-style operations on a list.
// outline: unique, duplicates, diff, intersection
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;

/**
 * Holds the set-style operations of {@link EnumerableList}: unique, duplicates, diff and
 * intersection.
 */
public final class ListSetOperations {

    private ListSetOperations() {
    }

    /**
     * Keeps the first occurrence of each element.
     *
     * @param source the list to read
     * @param <T>    the element type
     * @return a new list without repeated elements
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> unique(List<T> source) {
        return uniqueBy(source, ListResults.samenessOf(source));
    }

    /**
     * Keeps the first element of each distinct key.
     *
     * @param source the list to read
     * @param key    the function that maps an element to its key
     * @param <T>    the element type
     * @return a new list with one element per key
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> unique(List<T> source, Function<? super T, ?> key) {
        Objects.requireNonNull(key, "key");
        return uniqueBy(source, key);
    }

    private static <T> EnumerableList<T> uniqueBy(List<T> source, Function<? super T, ?> key) {
        Set<Object> seen = new HashSet<>();
        List<T> result = new ArrayList<>();
        for (T item : source) {
            if (seen.add(key.apply(item))) {
                result.add(item);
            }
        }
        return ListResults.keep(source, result, "unique");
    }

    /**
     * Lists each element once for every occurrence after its first.
     *
     * @param source the list to read
     * @param <T>    the element type
     * @return a new list of the repeated elements
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> duplicates(List<T> source) {
        List<T> result = duplicatesBy(source, ListResults.samenessOf(source), Function.identity());
        return ListResults.keep(source, result, "duplicates");
    }

    /**
     * Lists each mapped value once for every occurrence after its first.
     *
     * @param source the list to read
     * @param value  the function that maps an element to the value compared
     * @param <T>    the element type
     * @param <R>    the mapped value type
     * @return a new list of the repeated mapped values
     * @throws NullPointerException if {@code value} is {@code null}
     */
    public static <T, R> EnumerableList<R> duplicates(
            List<T> source, Function<? super T, ? extends R> value) {
        Objects.requireNonNull(value, "value");
        return EnumerableList.of(duplicatesBy(source, Function.identity(), value));
    }

    private static <T, R> List<R> duplicatesBy(List<T> source, Function<Object, Object> key,
            Function<? super T, ? extends R> value) {
        Set<Object> seen = new HashSet<>();
        List<R> result = new ArrayList<>();
        for (T item : source) {
            R mapped = value.apply(item);
            if (!seen.add(key.apply(mapped))) {
                result.add(mapped);
            }
        }
        return result;
    }

    /**
     * Removes every element that equals an element of {@code others}.
     *
     * @param source the list to read
     * @param others the values to remove
     * @param <T>    the element type
     * @return a new list of the remaining elements
     * @throws NullPointerException if {@code others} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> diff(List<T> source, Iterable<?> others) {
        return filterByMembership(source, others, false, "diff");
    }

    /**
     * Keeps every element that equals an element of {@code others}.
     *
     * @param source the list to read
     * @param others the values to keep
     * @param <T>    the element type
     * @return a new list of the matching elements
     * @throws NullPointerException if {@code others} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> intersection(List<T> source, Iterable<?> others) {
        return filterByMembership(source, others, true, "intersection");
    }

    private static <T> EnumerableList<T> filterByMembership(List<T> source, Iterable<?> others,
            boolean keepMembers, String member) {
        Objects.requireNonNull(others, "others");
        // A hash set keeps this linear, and a subtype may override contains, so the receiver is
        // never asked.
        Function<Object, Object> sameness = ListResults.samenessOf(source);
        Set<Object> members = new HashSet<>();
        for (Object other : others) {
            members.add(sameness.apply(other));
        }
        List<T> result = new ArrayList<>();
        for (T item : source) {
            if (members.contains(sameness.apply(item)) == keepMembers) {
                result.add(item);
            }
        }
        return ListResults.keep(source, result, member);
    }
}
