// --- about start ---
// desc: Builds the tests that the where family of list and lazy members hands to filter, so
//   both receivers share one rule for each test.
// outline: equalTo, isNull, in, between, instanceOfAny
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Builds the tests behind the {@code where} members of {@code EnumerableList} and
 * {@code LazyEnumerable}, so a list and a lazy view cannot drift apart on what a test accepts.
 */
public final class KeyPredicates {

    private KeyPredicates() {
    }

    /**
     * Builds a test that accepts an element whose key equals a value.
     *
     * <p>The key result and the value are compared with {@link Objects#equals(Object, Object)},
     * so values of different types never match. A {@code null} value matches an element whose
     * key result is {@code null}. The key function runs once per tested element.
     *
     * @param key the function that gives the key of an element
     * @param value the value the key must equal, or {@code null} to match a {@code null} key
     * @param <T> the element type
     * @return a test that is true when the key of the element equals the value
     * @throws NullPointerException if {@code key} is {@code null}
     */
    public static <T> Predicate<T> equalTo(Function<? super T, ?> key, Object value) {
        Objects.requireNonNull(key, "key");
        return element -> Objects.equals(key.apply(element), value);
    }

    /**
     * Builds a test that accepts an element whose key is {@code null}.
     *
     * <p>Only {@code null} counts: {@code 0}, an empty text, {@code false} and an empty list are
     * not {@code null}. The key function runs once per tested element.
     *
     * @param key the function that gives the key of an element
     * @param <T> the element type
     * @return a test that is true when the key of the element is {@code null}
     * @throws NullPointerException if {@code key} is {@code null}
     */
    public static <T> Predicate<T> isNull(Function<? super T, ?> key) {
        Objects.requireNonNull(key, "key");
        return element -> key.apply(element) == null;
    }

    /**
     * Builds a test that accepts an element whose key is one of the given values.
     *
     * <p>The values are copied into a new hash set when this is called, not when the test first
     * runs, so a later change to the caller's collection does not change the result. The copy is
     * a {@link HashSet}, so a {@code null} value matches an element whose key result is
     * {@code null}. A key result is matched by {@code equals} and {@code hashCode}, so values of
     * different types never match. Matching uses only {@code equals} and {@code hashCode}; the
     * rule of the given collection, such as a sorted set's comparator or an identity set, is not
     * used. A value whose {@code hashCode} changes after this call gives an unspecified result.
     * The key function runs once per tested element.
     *
     * @param key the function that gives the key of an element
     * @param values the values the key may equal; may hold {@code null}
     * @param <T> the element type
     * @return a test that is true when the key of the element is in the copied values
     * @throws NullPointerException if {@code key} or {@code values} is {@code null}
     */
    public static <T> Predicate<T> in(Function<? super T, ?> key, Collection<?> values) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(values, "values");
        Set<Object> copy = new HashSet<>(values);
        return element -> copy.contains(key.apply(element));
    }

    /**
     * Builds a test that accepts an element whose key lies between two bounds, both included.
     *
     * <p>The key result {@code r} is accepted when {@code r.compareTo(from) >= 0} and
     * {@code r.compareTo(to) <= 0}, checked in that order, so {@code to} is not compared when
     * {@code r} is below {@code from}. Only the key result is asked to compare; the bounds are
     * never asked. A key result that is {@code null} is never between, so it is not accepted. If
     * {@code from} is greater than {@code to} no key result is between. A {@link String} key
     * compares by {@link String#compareTo(String)}. The key function runs once per tested
     * element. The {@code compareTo} of the key must be a consistent order, or the result is
     * unspecified. An exception from {@code compareTo}, such as a {@link ClassCastException} from
     * a key result of another type than the bounds, reaches the caller unchanged.
     *
     * @param key the function that gives the key of an element
     * @param from the lowest key that is between, included
     * @param to the highest key that is between, included
     * @param <T> the element type
     * @param <C> the key type, comparable with itself or a supertype
     * @return a test that is true when the key of the element is not {@code null} and lies from
     *     {@code from} to {@code to}
     * @throws NullPointerException if {@code key}, {@code from} or {@code to} is {@code null};
     *     the message names the first of them in that order
     */
    public static <T, C extends Comparable<? super C>> Predicate<T> between(
            Function<? super T, ? extends C> key, C from, C to) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        return element -> {
            C result = key.apply(element);
            return result != null && result.compareTo(from) >= 0 && result.compareTo(to) <= 0;
        };
    }

    /**
     * Builds a test that accepts an element that is an instance of any of the given classes.
     *
     * <p>The classes are copied when this is called, not when the test first runs, so a later
     * change to the caller's array does not change the result. With no class nothing is
     * accepted. A {@code null} element is never an instance, so it is not accepted, and a
     * primitive class matches nothing.
     *
     * @param types the classes an element may be an instance of
     * @param <T> the element type
     * @return a test that is true when the element is an instance of at least one class
     * @throws NullPointerException if {@code types} or one of its elements is {@code null}; the
     *     message is {@code types}
     */
    public static <T> Predicate<T> instanceOfAny(Class<?>[] types) {
        Objects.requireNonNull(types, "types");
        Class<?>[] copy = types.clone();
        for (Class<?> type : copy) {
            Objects.requireNonNull(type, "types");
        }
        return element -> {
            for (Class<?> type : copy) {
                if (type.isInstance(element)) {
                    return true;
                }
            }
            return false;
        };
    }
}
