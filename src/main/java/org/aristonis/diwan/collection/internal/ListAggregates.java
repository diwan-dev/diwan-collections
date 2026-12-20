// --- about start ---
// desc: Totals, averages, middles, extremes, most-common values and shares of a list.
// outline: sum, sumDouble, sumDecimal, avg, median, min, max, mode, percentage,
//   percentageDecimal, percentOf
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsScaleTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSumOverflowException;

/**
 * Holds the loops that sum a list into a number, pick its middle or extreme value, or count its
 * most common values.
 */
public final class ListAggregates {

    private static final int INITIAL_CAPACITY = 16;
    private static final int MAX_ARRAY_LENGTH = Integer.MAX_VALUE - 8;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    // For 100 * m / n with n below 2^31, the exact quotient is never closer to a midpoint between
    // two doubles than the rounding error of 34 digits (0.5e-34), so more digits cannot change
    // the double and the work does not grow with the caller's scale.
    static final int MAX_PERCENTAGE_SCALE = 34;

    private ListAggregates() {
    }

    /**
     * Adds the long value of every element in list order.
     *
     * @param <T> the element type
     * @param source the elements to read
     * @param value the function that gives the long value of one element
     * @return the exact total, or 0 for an empty list
     * @throws NullPointerException if {@code value} is null
     * @throws DiwanCollectionsSumOverflowException if the exact total is
     *     outside the long range
     */
    public static <T> long sum(
            Iterable<? extends T> source, ToLongFunction<? super T> value) {
        Objects.requireNonNull(value, "value");
        long total = 0;
        long passes = 0;
        // A running total may leave the long range and come back, so only the exact total is
        // checked: the wrapped total plus passes times 2^64 is the exact sum.
        for (T element : source) {
            long v = value.applyAsLong(element);
            long next = total + v;
            if (((total ^ next) & (v ^ next)) < 0) {
                passes += v > 0 ? 1 : -1;
            }
            total = next;
        }
        if (passes != 0) {
            throw new DiwanCollectionsSumOverflowException();
        }
        return total;
    }

    /**
     * Adds the double value of every element in list order, starting from 0.0.
     *
     * @param <T> the element type
     * @param source the elements to read
     * @param value the function that gives the double value of one element
     * @return the IEEE total, or 0.0 for an empty list
     * @throws NullPointerException if {@code value} is null
     */
    public static <T> double sumDouble(
            Iterable<? extends T> source, ToDoubleFunction<? super T> value) {
        Objects.requireNonNull(value, "value");
        double total = 0.0;
        for (T element : source) {
            total += value.applyAsDouble(element);
        }
        return total;
    }

    /**
     * Adds the exact decimal value of every element, then rounds once to the scale.
     *
     * @param <T> the element type
     * @param source the elements to read
     * @param value the function that gives the decimal value of one element
     * @param scale the number of fraction digits of the result
     * @param mode the rounding mode of the final step
     * @return the total at the scale, or zero at the scale for an empty list
     * @throws NullPointerException if {@code value} or {@code mode} is null
     * @throws DiwanCollectionsScaleTooSmallException if {@code scale} is
     *     below
     *     0, or with {@link DiwanCollectionsNullCallbackResultException} if {@code value} returns
     *     null
     * @throws ArithmeticException if {@code mode} is {@code UNNECESSARY} and rounding is needed
     */
    public static <T> BigDecimal sumDecimal(
            Iterable<? extends T> source,
            Function<? super T, ? extends BigDecimal> value,
            int scale,
            RoundingMode mode) {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(mode, "mode");
        if (scale < 0) {
            throw new DiwanCollectionsScaleTooSmallException("sumDecimal", scale);
        }
        BigDecimal total = BigDecimal.ZERO;
        for (T element : source) {
            BigDecimal part = value.apply(element);
            if (part == null) {
                throw new DiwanCollectionsNullCallbackResultException("sumDecimal", "value");
            }
            total = total.add(part);
        }
        return total.setScale(scale, mode);
    }

    /**
     * Averages the double value of every element in list order.
     *
     * @param <T> the element type
     * @param source the elements to read
     * @param value the function that gives the double value of one element
     * @return the double sum divided by the element count, or an empty optional for an empty list
     * @throws NullPointerException if {@code value} is null
     */
    public static <T> OptionalDouble avg(
            Iterable<? extends T> source, ToDoubleFunction<? super T> value) {
        Objects.requireNonNull(value, "value");
        double total = 0.0;
        long count = 0;
        for (T element : source) {
            total += value.applyAsDouble(element);
            count++;
        }
        return count == 0 ? OptionalDouble.empty() : OptionalDouble.of(total / count);
    }

    /**
     * Picks the middle double value of the list after sorting the values in {@link Double} order.
     *
     * @param <T> the element type
     * @param source the list to read
     * @param value the function that gives the double value of one element
     * @return the middle value, the mean of the two middle values for an even count, or an empty
     *     optional for an empty list
     * @throws NullPointerException if {@code value} is null
     */
    public static <T> OptionalDouble median(List<T> source, ToDoubleFunction<? super T> value) {
        Objects.requireNonNull(value, "value");
        double[] values = new double[INITIAL_CAPACITY];
        int count = 0;
        for (T element : source) {
            if (count == values.length) {
                // A JVM array cannot exceed MAX_ARRAY_LENGTH, so growth stops there; a list that
                // long cannot be sorted in memory anyway.
                int next = values.length > MAX_ARRAY_LENGTH / 2
                        ? MAX_ARRAY_LENGTH : values.length * 2;
                values = Arrays.copyOf(values, next);
            }
            values[count++] = value.applyAsDouble(element);
        }
        if (count == 0) {
            return OptionalDouble.empty();
        }
        Arrays.sort(values, 0, count);
        if (count % 2 == 1) {
            return OptionalDouble.of(values[count / 2]);
        }
        return OptionalDouble.of(middleOf(values[count / 2 - 1], values[count / 2]));
    }

    // Equal values (also two infinities) return themselves. Opposite signs cannot overflow in a
    // sum. An infinite value makes the difference formula give NaN ([-Infinity, -5] must be
    // -Infinity). Same-sign finite values cannot overflow in the difference.
    private static double middleOf(double lower, double upper) {
        if (Double.compare(lower, upper) == 0) {
            return lower;
        }
        if ((lower < 0) != (upper < 0) || Double.isInfinite(lower) || Double.isInfinite(upper)) {
            return (lower + upper) / 2;
        }
        return lower + (upper - lower) / 2;
    }

    /**
     * Finds the smallest key value of the list in {@link Comparable} order.
     *
     * @param <T> the element type
     * @param <K> the key type
     * @param source the elements to read
     * @param key the function that gives the key of one element
     * @return the smallest key, or an empty optional for an empty list or when every key is null
     * @throws NullPointerException if {@code key} is null
     */
    public static <T, K extends Comparable<? super K>> Optional<K> min(
            Iterable<? extends T> source, Function<? super T, ? extends K> key) {
        return extreme(source, key, order -> order < 0);
    }

    /**
     * Finds the largest key value of the list in {@link Comparable} order.
     *
     * @param <T> the element type
     * @param <K> the key type
     * @param source the elements to read
     * @param key the function that gives the key of one element
     * @return the largest key, or an empty optional for an empty list or when every key is null
     * @throws NullPointerException if {@code key} is null
     */
    public static <T, K extends Comparable<? super K>> Optional<K> max(
            Iterable<? extends T> source, Function<? super T, ? extends K> key) {
        return extreme(source, key, order -> order > 0);
    }

    // The first of equal keys stays, because a candidate replaces the best only on a strict win.
    private static <T, K extends Comparable<? super K>> Optional<K> extreme(
            Iterable<? extends T> source,
            Function<? super T, ? extends K> key, IntPredicate replaces) {
        Objects.requireNonNull(key, "key");
        K best = null;
        for (T element : source) {
            K candidate = key.apply(element);
            if (candidate == null) {
                continue;
            }
            if (best == null || replaces.test(candidate.compareTo(best))) {
                best = candidate;
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * Finds the most common elements of the list, counted by sameness.
     *
     * @param <T> the element type
     * @param source the list to read
     * @return the first-seen element of every group that ties for the highest count
     * @throws DiwanCollectionsNullCallbackResultException if
     *     {@code newList} of a subclass returns {@code null}
     */
    public static <T> EnumerableList<T> mode(List<T> source) {
        return ListResults.keep(
                source, leaders(source, Function.identity(), ListResults.samenessOf(source)),
                "mode");
    }

    /**
     * Finds the most common mapped values of the list, compared by {@code equals}.
     *
     * @param <T> the element type
     * @param <K> the value type
     * @param source the list to read
     * @param value the function that gives the value of one element
     * @return a plain read-only list of the first-seen value of every group that ties for the
     *     highest count
     * @throws NullPointerException if {@code value} is null
     */
    public static <T, K> EnumerableList<K> mode(
            List<T> source, Function<? super T, ? extends K> value) {
        Objects.requireNonNull(value, "value");
        return EnumerableList.of(leaders(source, value, Function.<Object>identity()));
    }

    // A null value is skipped. Groups keep insertion order, so ties come out in first-seen order.
    private static <T, V> List<V> leaders(
            List<T> source, Function<? super T, ? extends V> value,
            Function<Object, Object> groupKey) {
        Map<Object, Tally<V>> groups = new LinkedHashMap<>();
        long highest = 0;
        for (T element : source) {
            V mapped = value.apply(element);
            if (mapped == null) {
                continue;
            }
            Tally<V> tally = groups.computeIfAbsent(
                    groupKey.apply(mapped), k -> new Tally<>(mapped));
            tally.count++;
            highest = Math.max(highest, tally.count);
        }
        List<V> leaders = new ArrayList<>();
        for (Tally<V> tally : groups.values()) {
            if (tally.count == highest) {
                leaders.add(tally.first);
            }
        }
        return leaders;
    }

    private static final class Tally<V> {
        final V first;
        long count;

        Tally(V first) {
            this.first = first;
        }
    }

    /**
     * Gives the share of the elements that pass the test, as a percentage double.
     *
     * @param <T> the element type
     * @param source the list to read
     * @param test the test that picks the counted elements
     * @param scale the number of decimal digits to round to
     * @return the share, or an empty optional for an empty list
     * @throws NullPointerException if {@code test} is null
     * @throws DiwanCollectionsScaleTooSmallException if {@code scale} is
     *     below zero
     */
    public static <T> OptionalDouble percentage(
            List<T> source, Predicate<? super T> test, int scale) {
        Objects.requireNonNull(test, "test");
        if (scale < 0) {
            throw new DiwanCollectionsScaleTooSmallException("percentage", scale);
        }
        long[] counts = countMatches(source, test);
        if (counts[1] == 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(percentOf(counts[0], counts[1], scale));
    }

    /**
     * Gives the share of the elements that pass the test, as an exact percentage.
     *
     * @param <T> the element type
     * @param source the list to read
     * @param test the test that picks the counted elements
     * @param scale the number of decimal digits to keep, not capped
     * @param mode the rounding mode
     * @return the share at exactly the given scale, or an empty optional for an empty list
     * @throws NullPointerException if {@code test} or {@code mode} is null
     * @throws DiwanCollectionsScaleTooSmallException if {@code scale} is
     *     below zero
     * @throws ArithmeticException if {@code mode} is {@code UNNECESSARY} and rounding is needed,
     *     or the scale is one the JDK cannot build
     */
    public static <T> Optional<BigDecimal> percentageDecimal(
            List<T> source, Predicate<? super T> test, int scale, RoundingMode mode) {
        Objects.requireNonNull(test, "test");
        Objects.requireNonNull(mode, "mode");
        if (scale < 0) {
            throw new DiwanCollectionsScaleTooSmallException("percentageDecimal", scale);
        }
        long[] counts = countMatches(source, test);
        if (counts[1] == 0) {
            return Optional.empty();
        }
        return Optional.of(shareOf(counts[0], counts[1], scale, mode));
    }

    /**
     * Counts the elements that pass the test and all elements, in one pass.
     *
     * @param <T> the element type
     * @param source the list to read
     * @param test the test that picks the counted elements
     * @return a two-element array: the number of matches, then the number of elements
     */
    private static <T> long[] countMatches(List<T> source, Predicate<? super T> test) {
        long size = 0;
        long matches = 0;
        for (T element : source) {
            size++;
            if (test.test(element)) {
                matches++;
            }
        }
        return new long[] {matches, size};
    }

    /**
     * Gives {@code matches} out of {@code size} as a percentage double, rounded half-up.
     *
     * @param matches the number of counted elements
     * @param size the number of elements, above zero
     * @param scale the number of decimal digits to round to, capped at
     *     {@link #MAX_PERCENTAGE_SCALE}
     * @return the percentage as a double
     */
    static double percentOf(long matches, long size, int scale) {
        return shareOf(matches, size, Math.min(scale, MAX_PERCENTAGE_SCALE),
                RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Gives {@code matches} out of {@code size} as an exact percentage.
     *
     * @param matches the number of counted elements
     * @param size the number of elements, above zero
     * @param scale the number of decimal digits to keep
     * @param mode the rounding mode
     * @return {@code matches * 100 / size} at the given scale
     */
    static BigDecimal shareOf(long matches, long size, int scale, RoundingMode mode) {
        return BigDecimal.valueOf(matches).multiply(HUNDRED)
                .divide(BigDecimal.valueOf(size), scale, mode);
    }
}
