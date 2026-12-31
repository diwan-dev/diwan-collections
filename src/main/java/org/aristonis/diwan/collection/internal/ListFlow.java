// --- about start ---
// desc: Runs caller code over a list and its branches.
// outline: each, eachWhile, tap, pipe, reduce, every, applyWhen, applyUnless, applyWhenEmpty
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;

/** Holds the loops and branches that run caller code over a list. */
public final class ListFlow {

    private ListFlow() {
    }

    /**
     * Runs an action on every element, in order.
     *
     * @param source the list to walk
     * @param action the action run on each element
     * @param <T> element type
     * @return {@code source} itself
     * @throws NullPointerException if {@code action} is {@code null}
     */
    public static <T> EnumerableList<T> each(
            EnumerableList<T> source, Consumer<? super T> action) {
        Objects.requireNonNull(action, "action");
        for (T element : source) {
            action.accept(element);
        }
        return source;
    }

    /**
     * Runs a test on the elements in order and stops at the first one it rejects.
     *
     * @param source the list to walk
     * @param test the test run on each element; {@code false} ends the walk
     * @param <T> element type
     * @return {@code source} itself
     * @throws NullPointerException if {@code test} is {@code null}
     */
    public static <T> EnumerableList<T> eachWhile(
            EnumerableList<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        for (T element : source) {
            if (!test.test(element)) {
                break;
            }
        }
        return source;
    }

    /**
     * Hands the list to an action and returns the list.
     *
     * @param source the list handed to the action
     * @param action the action run on the list
     * @param <T> element type
     * @return {@code source} itself
     * @throws NullPointerException if {@code action} is {@code null}
     */
    public static <T> EnumerableList<T> tap(
            EnumerableList<T> source, Consumer<? super EnumerableList<T>> action) {
        Objects.requireNonNull(action, "action");
        action.accept(source);
        return source;
    }

    /**
     * Hands the list to a callback and returns what the callback returns.
     *
     * @param source the list handed to the callback
     * @param callback the function applied to the list
     * @param <T> element type
     * @param <R> result type
     * @return the callback result, unchanged
     * @throws NullPointerException if {@code callback} is {@code null}
     */
    public static <T, R> R pipe(
            EnumerableList<T> source,
            Function<? super EnumerableList<T>, ? extends R> callback) {
        Objects.requireNonNull(callback, "callback");
        return callback.apply(source);
    }

    /**
     * Applies a callback to the list when the condition holds.
     *
     * @param source the list to transform
     * @param condition the condition to test
     * @param callback the transformation run when the condition is {@code true}
     * @param <T> element type
     * @return the callback result when the condition holds, otherwise {@code source}
     * @throws NullPointerException if {@code callback} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the callback
     *     returns {@code null}
     */
    public static <T> EnumerableList<T> applyWhen(
            EnumerableList<T> source, boolean condition,
            UnaryOperator<EnumerableList<T>> callback) {
        return branch(source, condition, callback, UnaryOperator.identity(), "applyWhen");
    }

    /**
     * Applies one callback when the condition holds and another when it does not.
     *
     * @param source the list to transform
     * @param condition the condition to test
     * @param callback the transformation run when the condition is {@code true}
     * @param otherwise the transformation run when the condition is {@code false}
     * @param <T> element type
     * @return the result of the chosen transformation
     * @throws NullPointerException if a callback is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the chosen
     *     callback returns {@code null}
     */
    public static <T> EnumerableList<T> applyWhen(
            EnumerableList<T> source,
            boolean condition,
            UnaryOperator<EnumerableList<T>> callback,
            UnaryOperator<EnumerableList<T>> otherwise) {
        return branch(source, condition, callback, otherwise, "applyWhen");
    }

    /**
     * Applies a callback to the list when the condition does not hold.
     *
     * @param source the list to transform
     * @param condition the condition to test
     * @param callback the transformation run when the condition is {@code false}
     * @param <T> element type
     * @return the callback result when the condition does not hold, otherwise {@code source}
     * @throws NullPointerException if {@code callback} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the callback
     *     returns {@code null}
     */
    public static <T> EnumerableList<T> applyUnless(
            EnumerableList<T> source, boolean condition,
            UnaryOperator<EnumerableList<T>> callback) {
        return branch(source, !condition, callback, UnaryOperator.identity(), "applyUnless");
    }

    /**
     * Applies one callback when the condition does not hold and another when it does.
     *
     * @param source the list to transform
     * @param condition the condition to test
     * @param callback the transformation run when the condition is {@code false}
     * @param otherwise the transformation run when the condition is {@code true}
     * @param <T> element type
     * @return the result of the chosen transformation
     * @throws NullPointerException if a callback is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the chosen
     *     callback returns {@code null}
     */
    public static <T> EnumerableList<T> applyUnless(
            EnumerableList<T> source,
            boolean condition,
            UnaryOperator<EnumerableList<T>> callback,
            UnaryOperator<EnumerableList<T>> otherwise) {
        return branch(source, !condition, callback, otherwise, "applyUnless");
    }

    /**
     * Applies a callback to the list when it is empty.
     *
     * @param source the list to transform
     * @param callback the transformation run when the list is empty
     * @param <T> element type
     * @return the callback result for an empty list, otherwise {@code source}
     * @throws NullPointerException if {@code callback} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the callback
     *     returns {@code null}
     */
    public static <T> EnumerableList<T> applyWhenEmpty(
            EnumerableList<T> source, UnaryOperator<EnumerableList<T>> callback) {
        Objects.requireNonNull(callback, "callback");
        return branch(source, source.isEmpty(), callback, UnaryOperator.identity(),
                "applyWhenEmpty");
    }

    /**
     * Applies one callback when the list is empty and another when it is not.
     *
     * @param source the list to transform
     * @param callback the transformation run when the list is empty
     * @param otherwise the transformation run when the list is not empty
     * @param <T> element type
     * @return the result of the chosen transformation
     * @throws NullPointerException if a callback is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the chosen
     *     callback returns {@code null}
     */
    public static <T> EnumerableList<T> applyWhenEmpty(
            EnumerableList<T> source,
            UnaryOperator<EnumerableList<T>> callback,
            UnaryOperator<EnumerableList<T>> otherwise) {
        Objects.requireNonNull(callback, "callback");
        Objects.requireNonNull(otherwise, "otherwise");
        return branch(source, source.isEmpty(), callback, otherwise, "applyWhenEmpty");
    }

    // A null result throws because a callback that only has side effects belongs in tap.
    private static <T> EnumerableList<T> branch(
            EnumerableList<T> source,
            boolean runCallback,
            UnaryOperator<EnumerableList<T>> callback,
            UnaryOperator<EnumerableList<T>> otherwise,
            String member) {
        Objects.requireNonNull(callback, "callback");
        Objects.requireNonNull(otherwise, "otherwise");
        UnaryOperator<EnumerableList<T>> chosen = runCallback ? callback : otherwise;
        EnumerableList<T> result = chosen.apply(source);
        if (result == null) {
            throw new DiwanCollectionsNullCallbackResultException(
                    member, runCallback ? "callback" : "otherwise");
        }
        return result;
    }

    /**
     * Folds the elements of a list into one value, in list order.
     *
     * @param source the elements to walk
     * @param initial the value the fold starts from, may be {@code null}
     * @param step the function that combines the carry with each element
     * @param <T> element type
     * @param <R> result type
     * @return the last carry, or {@code initial} for an empty list
     * @throws NullPointerException if {@code step} is {@code null}
     */
    public static <T, R> R reduce(
            Iterable<? extends T> source,
            R initial,
            BiFunction<? super R, ? super T, ? extends R> step) {
        Objects.requireNonNull(step, "step");
        R carry = initial;
        for (T element : source) {
            carry = step.apply(carry, element);
        }
        return carry;
    }

    /**
     * Tells whether every element passes the test.
     *
     * <p>The walk stops at the first element the test rejects, so later elements are not
     * tested. An empty list gives {@code true}, because no element fails. A caller who means
     * at least one element and all of them passing adds {@code isNotEmpty()}. A {@code null}
     * element is passed to the test like any other.
     *
     * @param source the list to walk
     * @param test the test each element must pass
     * @param <T> element type
     * @return {@code true} for an empty list or when every element passes, {@code false} at
     *     the first element that fails
     * @throws NullPointerException if {@code test} is {@code null}
     */
    public static <T> boolean every(EnumerableList<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        for (T element : source) {
            if (!test.test(element)) {
                return false;
            }
        }
        return true;
    }
}
