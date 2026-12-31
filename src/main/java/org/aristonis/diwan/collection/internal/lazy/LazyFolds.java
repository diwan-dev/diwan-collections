// --- about start ---
// desc: The one-pass fold terminals of a lazy chain: sums, average, smallest and largest,
//   reduce, and the text joins. Each one hands the eager helper a pass over the view.
// outline: LazyFolds, sum, sumDouble, sumDecimal, avg, min, max, reduce, implode, join
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;
import org.aristonis.diwan.collection.LazyEnumerable;
import org.aristonis.diwan.collection.internal.ListAggregates;
import org.aristonis.diwan.collection.internal.ListFlow;
import org.aristonis.diwan.collection.internal.ListJoining;

/**
 * The fold terminals of a lazy chain that read the elements once. Each member runs the eager
 * helper of the same name over one pass of the view, so the arithmetic and the argument checks
 * live in that helper only.
 *
 * <p>The helper checks its arguments before its loop, and the pass opens on the loop's first
 * read, so a null callback or a bad scale fails before the source is opened. A failure inside
 * the loop, such as a sum overflow, ends the pass first and keeps a close failure suppressed.
 */
public final class LazyFolds {

    private LazyFolds() {
    }

    /**
     * Adds the long value of every element.
     *
     * @param <T> the element type
     * @param view the chain to read
     * @param value the function that gives the long value of one element
     * @return the exact total, or 0 for an empty chain
     * @throws NullPointerException if {@code value} is null
     * @throws org.aristonis.diwan.collection.exception.DiwanCollectionsSumOverflowException if
     *     the exact total is outside the long range
     */
    public static <T> long sum(LazyEnumerable<T> view, ToLongFunction<? super T> value) {
        return LazyPass.run(view, true, pass -> ListAggregates.sum(pass, value));
    }

    /**
     * Adds the double value of every element, starting from 0.0.
     *
     * @param <T> the element type
     * @param view the chain to read
     * @param value the function that gives the double value of one element
     * @return the total, or 0.0 for an empty chain
     * @throws NullPointerException if {@code value} is null
     */
    public static <T> double sumDouble(LazyEnumerable<T> view, ToDoubleFunction<? super T> value) {
        return LazyPass.run(view, true, pass -> ListAggregates.sumDouble(pass, value));
    }

    /**
     * Adds the decimal value of every element and rounds once with HALF_UP.
     *
     * @param <T> the element type
     * @param view the chain to read
     * @param value the function that gives the decimal value of one element
     * @param scale the number of fraction digits of the result
     * @return the total at the scale
     * @throws NullPointerException if {@code value} is null
     * @throws org.aristonis.diwan.collection.exception.DiwanCollectionsScaleTooSmallException
     *     if {@code scale} is below 0
     * @throws org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException
     *     if {@code value} returns null
     */
    public static <T> BigDecimal sumDecimal(
            LazyEnumerable<T> view, Function<? super T, ? extends BigDecimal> value, int scale) {
        return sumDecimal(view, value, scale, RoundingMode.HALF_UP);
    }

    /**
     * Adds the decimal value of every element and rounds once with the given mode.
     *
     * @param <T> the element type
     * @param view the chain to read
     * @param value the function that gives the decimal value of one element
     * @param scale the number of fraction digits of the result
     * @param mode the rounding mode of the final step
     * @return the total at the scale
     * @throws NullPointerException if {@code value} or {@code mode} is null
     * @throws org.aristonis.diwan.collection.exception.DiwanCollectionsScaleTooSmallException
     *     if {@code scale} is below 0
     * @throws org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException
     *     if {@code value} returns null
     * @throws ArithmeticException if {@code mode} is {@code UNNECESSARY} and rounding is needed
     */
    public static <T> BigDecimal sumDecimal(
            LazyEnumerable<T> view, Function<? super T, ? extends BigDecimal> value, int scale,
            RoundingMode mode) {
        return LazyPass.run(view, true,
                pass -> ListAggregates.sumDecimal(pass, value, scale, mode));
    }

    /**
     * Averages the double value of every element.
     *
     * @param <T> the element type
     * @param view the chain to read
     * @param value the function that gives the double value of one element
     * @return the average, or an empty optional for an empty chain
     * @throws NullPointerException if {@code value} is null
     */
    public static <T> OptionalDouble avg(
            LazyEnumerable<T> view, ToDoubleFunction<? super T> value) {
        return LazyPass.run(view, true, pass -> ListAggregates.avg(pass, value));
    }

    /**
     * Finds the smallest key.
     *
     * @param <T> the element type
     * @param <K> the key type
     * @param view the chain to read
     * @param key the function that gives the key of one element
     * @return the smallest key, or an empty optional for an empty chain
     * @throws NullPointerException if {@code key} is null
     */
    public static <T, K extends Comparable<? super K>> Optional<K> min(
            LazyEnumerable<T> view, Function<? super T, ? extends K> key) {
        return LazyPass.run(view, true, pass -> ListAggregates.min(pass, key));
    }

    /**
     * Finds the largest key.
     *
     * @param <T> the element type
     * @param <K> the key type
     * @param view the chain to read
     * @param key the function that gives the key of one element
     * @return the largest key, or an empty optional for an empty chain
     * @throws NullPointerException if {@code key} is null
     */
    public static <T, K extends Comparable<? super K>> Optional<K> max(
            LazyEnumerable<T> view, Function<? super T, ? extends K> key) {
        return LazyPass.run(view, true, pass -> ListAggregates.max(pass, key));
    }

    /**
     * Folds the elements into one value, in order.
     *
     * @param <T> the element type
     * @param <R> the result type
     * @param view the chain to read
     * @param initial the first carry
     * @param step the function that gives the next carry from the carry and one element
     * @return the last carry, or {@code initial} for an empty chain
     * @throws NullPointerException if {@code step} is null
     */
    public static <T, R> R reduce(
            LazyEnumerable<T> view, R initial,
            BiFunction<? super R, ? super T, ? extends R> step) {
        return LazyPass.run(view, true, pass -> ListFlow.reduce(pass, initial, step));
    }

    /**
     * Joins the string form of every element with the glue.
     *
     * @param <T> the element type
     * @param view the chain to read
     * @param glue the text between two elements
     * @return the joined text, or an empty text for an empty chain
     * @throws NullPointerException if {@code glue} is null
     */
    public static <T> String implode(LazyEnumerable<T> view, CharSequence glue) {
        return LazyPass.run(view, true, pass -> ListJoining.implode(pass, glue));
    }

    /**
     * Joins the text of every element with the glue.
     *
     * @param <T> the element type
     * @param view the chain to read
     * @param text the function that gives the text of one element
     * @param glue the text between two elements
     * @return the joined text, or an empty text for an empty chain
     * @throws NullPointerException if {@code text} or {@code glue} is null
     */
    public static <T> String implode(
            LazyEnumerable<T> view, Function<? super T, ? extends CharSequence> text,
            CharSequence glue) {
        return LazyPass.run(view, true, pass -> ListJoining.implode(pass, text, glue));
    }

    /**
     * Joins the string form of every element with the glue, and the last two with the final
     * glue.
     *
     * @param <T> the element type
     * @param view the chain to read
     * @param glue the text between two elements
     * @param finalGlue the text before the last element
     * @return the joined text, or an empty text for an empty chain
     * @throws NullPointerException if {@code glue} or {@code finalGlue} is null
     */
    public static <T> String join(
            LazyEnumerable<T> view, CharSequence glue, CharSequence finalGlue) {
        return LazyPass.run(view, true, pass -> ListJoining.join(pass, glue, finalGlue));
    }
}
