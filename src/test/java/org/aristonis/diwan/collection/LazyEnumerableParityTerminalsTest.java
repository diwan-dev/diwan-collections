// --- about start ---
// desc: Tests that every lazy terminal and one-pass member gives the value, error class, code
//   and context of the same call on an EnumerableList, with sole and search as the two named
//   differences.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsScaleTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSizeTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsStepTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSumOverflowException;
import org.aristonis.diwan.contracts.error.ErrorCode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class LazyEnumerableParityTerminalsTest {

    private static final List<Object> EMPTY = list();
    private static final List<Object> ONE = list(5);
    private static final List<Object> THREE = list(1, 2, 3);
    private static final List<Object> FOUR = list(1, 2, 3, 4);
    private static final List<Object> NULLS = list(1, null, 3);
    private static final List<Object> NULL_ONLY = list((Object) null);
    private static final List<Object> NULL_FIRST = list(null, 2, 3);
    private static final List<Object> TWO_NULLS = list(null, null);

    private static final Predicate<Object> IS_NULL = Objects::isNull;
    private static final Predicate<Object> NOT_NULL = Objects::nonNull;
    private static final Predicate<Object> ALWAYS = x -> true;
    private static final Predicate<Object> NEVER = x -> false;

    private static final ToLongFunction<Object> LONG_OR_TEN =
            x -> x == null ? 10L : ((Number) x).longValue();
    private static final ToDoubleFunction<Object> DOUBLE_OR_QUARTER =
            x -> x == null ? 0.25 : ((Number) x).doubleValue();
    private static final Function<Object, BigDecimal> DECIMAL_OR_ONE =
            x -> x == null ? BigDecimal.ONE : (BigDecimal) x;
    private static final Function<Object, Integer> INT_KEY = x -> (Integer) x;

    private static List<Object> list(Object... values) {
        return Arrays.asList(values);
    }

    private static Predicate<Object> greaterThan(int bound) {
        return x -> (Integer) x > bound;
    }

    private static Predicate<Object> equalTo(Object value) {
        return x -> Objects.equals(x, value);
    }

    private static BigDecimal dec(String text) {
        return new BigDecimal(text);
    }

    /** What a call gave: a value, or the class, code and context of what it threw. */
    private record Result(
            Object value, Class<? extends Throwable> error, ErrorCode code,
            Map<String, Object> context) {

        static Result gives(Object value) {
            return new Result(value, null, null, null);
        }

        static Result coded(
                Class<? extends Throwable> error, ErrorCode code, Map<String, Object> context) {
            return new Result(null, error, code, context);
        }

        static Result plain(Class<? extends Throwable> error) {
            return new Result(null, error, null, null);
        }
    }

    /** One member call, applied the eager way on a list and the lazy way on a view. */
    private record Call(
            String name,
            Function<EnumerableList<Object>, Object> eager,
            Function<LazyEnumerable<Object>, Object> lazy) {}

    /** One table row: a call over a source with the hard-written result of each side. */
    private record Row(
            String name, Call call, List<Object> source, Result eager, Result lazy,
            boolean nothing) {

        static Row ok(Call call, String label, List<Object> source, Object value) {
            return new Row(call.name() + " over " + label, call, source,
                    Result.gives(value), Result.gives(value), false);
        }

        static Row none(Call call, String label, List<Object> source, Object value) {
            return new Row(call.name() + " over " + label, call, source,
                    Result.gives(value), Result.gives(value), true);
        }

        static Row fails(Call call, String label, List<Object> source,
                Class<? extends Throwable> error, ErrorCode code,
                Map<String, Object> context) {
            Result result = Result.coded(error, code, context);
            return new Row(call.name() + " over " + label, call, source, result, result, false);
        }

        static Row failsPlain(Call call, String label, List<Object> source,
                Class<? extends Throwable> error) {
            Result result = Result.plain(error);
            return new Row(call.name() + " over " + label, call, source, result, result, false);
        }

        static Row differs(Call call, String label, List<Object> source, Result eager,
                Result lazy) {
            return new Row(call.name() + " over " + label, call, source, eager, lazy, false);
        }

        Row withCall(Call replacement) {
            return new Row(name, replacement, source, eager, lazy, nothing);
        }

        boolean givesValue() {
            return eager.error() == null && lazy.error() == null;
        }
    }

    private static Call identity() {
        return new Call("identity", l -> l, v -> v.toList());
    }

    private static Call zip(String what, List<Object> other) {
        return new Call("zip " + what,
                l -> l.zip(other, (a, b) -> a + "/" + b),
                v -> v.zip(other, (a, b) -> a + "/" + b).toList());
    }

    private static Call zipNullOther() {
        return new Call("zip null other",
                l -> l.zip(null, (a, b) -> a + "/" + b),
                v -> v.zip(null, (a, b) -> a + "/" + b).toList());
    }

    private static Call zipNullCombiner() {
        return new Call("zip null combiner",
                l -> l.zip(THREE, null),
                v -> v.zip(THREE, null).toList());
    }

    private static Call zipAll(String what, List<Object> other) {
        return new Call("zipAll " + what,
                l -> l.zipAll(other, (a, b) -> a + "/" + b),
                v -> v.zipAll(other, (a, b) -> a + "/" + b).toList());
    }

    private static Call zipAllNullOther() {
        return new Call("zipAll null other",
                l -> l.zipAll(null, (a, b) -> a + "/" + b),
                v -> v.zipAll(null, (a, b) -> a + "/" + b).toList());
    }

    private static Call zipAllNullCombiner() {
        return new Call("zipAll null combiner",
                l -> l.zipAll(THREE, null),
                v -> v.zipAll(THREE, null).toList());
    }

    private static Call chunk(int size) {
        return new Call("chunk(" + size + ")", l -> l.chunk(size), v -> v.chunk(size).toList());
    }

    private static Call sliding(int size) {
        return new Call("sliding(" + size + ")",
                l -> l.sliding(size), v -> v.sliding(size).toList());
    }

    private static Call sliding(int size, int step) {
        return new Call("sliding(" + size + ", " + step + ")",
                l -> l.sliding(size, step), v -> v.sliding(size, step).toList());
    }

    private static Call chunkWhile(String what, BiPredicate<Object, List<Object>> test) {
        return new Call("chunkWhile " + what,
                l -> l.chunkWhile(test), v -> v.chunkWhile(test).toList());
    }

    private static Call chunkBy(String what, Function<Object, ?> key) {
        return new Call("chunkBy " + what,
                l -> l.chunkBy(key), v -> v.chunkBy(key).toList());
    }

    private static Call findFirst(String what, Predicate<Object> test) {
        return new Call("findFirst " + what, l -> l.findFirst(test), v -> v.findFirst(test));
    }

    private static Call firstOrFail() {
        return new Call("firstOrFail()", l -> l.firstOrFail(), v -> v.firstOrFail());
    }

    private static Call firstOrFail(String what, Predicate<Object> test) {
        return new Call("firstOrFail " + what, l -> l.firstOrFail(test), v -> v.firstOrFail(test));
    }

    private static Call sole() {
        return new Call("sole()", l -> l.sole(), v -> v.sole());
    }

    private static Call sole(String what, Predicate<Object> test) {
        return new Call("sole " + what, l -> l.sole(test), v -> v.sole(test));
    }

    private static Call containsWhere(String what, Predicate<Object> test) {
        return new Call("containsWhere " + what,
                l -> l.containsWhere(test), v -> v.containsWhere(test));
    }

    private static Call every(String what, Predicate<Object> test) {
        return new Call("every " + what, l -> l.every(test), v -> v.every(test));
    }

    private static Call sum(ToLongFunction<Object> value) {
        return new Call("sum", l -> l.sum(value), v -> v.sum(value));
    }

    private static Call sumDouble() {
        return new Call("sumDouble",
                l -> l.sumDouble(DOUBLE_OR_QUARTER), v -> v.sumDouble(DOUBLE_OR_QUARTER));
    }

    private static Call sumDecimal(Function<Object, BigDecimal> value, int scale) {
        return new Call("sumDecimal(" + scale + ")",
                l -> l.sumDecimal(value, scale), v -> v.sumDecimal(value, scale));
    }

    private static Call sumDecimal(int scale, RoundingMode mode) {
        return new Call("sumDecimal(" + scale + ", " + mode + ")",
                l -> l.sumDecimal(DECIMAL_OR_ONE, scale, mode),
                v -> v.sumDecimal(DECIMAL_OR_ONE, scale, mode));
    }

    private static Call avg() {
        return new Call("avg", l -> l.avg(DOUBLE_OR_FIVE), v -> v.avg(DOUBLE_OR_FIVE));
    }

    private static final ToDoubleFunction<Object> DOUBLE_OR_FIVE =
            x -> x == null ? 5.0 : ((Number) x).doubleValue();

    private static <K extends Comparable<? super K>> Call min(Function<Object, K> key) {
        return new Call("min", l -> l.min(key), v -> v.min(key));
    }

    private static <K extends Comparable<? super K>> Call max(Function<Object, K> key) {
        return new Call("max", l -> l.max(key), v -> v.max(key));
    }

    private static <R> Call reduce(String what, R initial, BiFunction<R, Object, R> step) {
        return new Call("reduce " + what,
                l -> l.reduce(initial, step), v -> v.reduce(initial, step));
    }

    private static Call implode(String glue) {
        return new Call("implode(" + glue + ")", l -> l.implode(glue), v -> v.implode(glue));
    }

    private static Call implodeWith(String glue) {
        Function<Object, CharSequence> angle = x -> "<" + x + ">";
        return new Call("implode(angle, " + glue + ")",
                l -> l.implode(angle, glue), v -> v.implode(angle, glue));
    }

    private static Call join(String glue, String finalGlue) {
        return new Call("join(" + glue + ", " + finalGlue + ")",
                l -> l.join(glue, finalGlue), v -> v.join(glue, finalGlue));
    }

    private static Call joinNullGlue() {
        return new Call("join null glue", l -> l.join(null, "x"), v -> v.join(null, "x"));
    }

    private static Call search(String what, Predicate<Object> test) {
        return new Call("search " + what,
                l -> l.search(test),
                v -> {
                    OptionalLong position = v.search(test);
                    return position.isPresent() ? (int) position.getAsLong() : -1;
                });
    }

    private static Result notFound() {
        return Result.coded(DiwanCollectionsItemNotFoundException.class,
                DiwanCollectionsErrorCode.ITEM_NOT_FOUND, Map.of());
    }

    private static Result multiple(int count) {
        return Result.coded(DiwanCollectionsMultipleItemsFoundException.class,
                DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, Map.of("count", count));
    }

    private static Row notFound(Call call, String label, List<Object> source) {
        return Row.differs(call, label, source, notFound(), notFound());
    }

    private static Row sizeTooSmall(Call call, String label, int size) {
        return Row.fails(call, label, THREE, DiwanCollectionsSizeTooSmallException.class,
                DiwanCollectionsErrorCode.SIZE_TOO_SMALL, Map.of("size", size));
    }

    private static List<Row> zipRows() {
        return List.of(
                Row.ok(zip("same length", list(10, 20, 30)), "three", THREE,
                        list("1/10", "2/20", "3/30")),
                Row.ok(zip("shorter other", list(10)), "three", THREE, list("1/10")),
                Row.ok(zip("longer other", list(10, 20, 30, 40)), "three", THREE,
                        list("1/10", "2/20", "3/30")),
                Row.ok(zip("null items", list(10, 20, 30, 40)), "null items", NULLS,
                        list("1/10", "null/20", "3/30")),
                Row.ok(zip("null other items", list(null, 20)), "three", THREE,
                        list("1/null", "2/20")),
                Row.none(zip("one item", list(7)), "an empty source", EMPTY, List.of()),
                Row.none(zip("empty other", list()), "three", THREE, List.of()),
                Row.none(zip("empty other", list()), "an empty source", EMPTY, List.of()),
                Row.failsPlain(zipNullOther(), "three", THREE, NullPointerException.class),
                Row.failsPlain(zipNullCombiner(), "three", THREE, NullPointerException.class));
    }

    private static List<Row> zipAllRows() {
        return List.of(
                Row.ok(zipAll("same length", list(10, 20, 30)), "three", THREE,
                        list("1/10", "2/20", "3/30")),
                Row.ok(zipAll("shorter other", list(10)), "three", THREE,
                        list("1/10", "2/null", "3/null")),
                Row.ok(zipAll("longer other", list(10, 20, 30, 40)), "three", THREE,
                        list("1/10", "2/20", "3/30", "null/40")),
                Row.ok(zipAll("null items", list(10, 20, 30, 40)), "null items", NULLS,
                        list("1/10", "null/20", "3/30", "null/40")),
                Row.ok(zipAll("null other items", list(null, 20)), "three", THREE,
                        list("1/null", "2/20", "3/null")),
                Row.ok(zipAll("one item", list(7)), "an empty source", EMPTY, list("null/7")),
                Row.ok(zipAll("empty other", list()), "three", THREE,
                        list("1/null", "2/null", "3/null")),
                Row.none(zipAll("empty other", list()), "an empty source", EMPTY, List.of()),
                Row.failsPlain(zipAllNullOther(), "three", THREE, NullPointerException.class),
                Row.failsPlain(zipAllNullCombiner(), "three", THREE, NullPointerException.class));
    }

    private static List<Row> chunkRows() {
        return List.of(
                Row.ok(chunk(1), "three", THREE, list(list(1), list(2), list(3))),
                Row.ok(chunk(2), "three", THREE, list(list(1, 2), list(3))),
                Row.ok(chunk(3), "three, size equal to the source", THREE,
                        list(list(1, 2, 3))),
                Row.ok(chunk(4), "three, size plus one", THREE, list(list(1, 2, 3))),
                Row.ok(chunk(2), "null items", NULLS, list(list(1, null), list(3))),
                Row.ok(chunk(1), "a null only", NULL_ONLY, list(list((Object) null))),
                Row.none(chunk(1), "an empty source", EMPTY, List.of()),
                Row.none(chunk(3), "an empty source", EMPTY, List.of()),
                sizeTooSmall(chunk(0), "three, size zero", 0),
                sizeTooSmall(chunk(-1), "three, size minus one", -1),
                Row.fails(chunk(0), "an empty source, size zero", EMPTY,
                        DiwanCollectionsSizeTooSmallException.class,
                        DiwanCollectionsErrorCode.SIZE_TOO_SMALL, Map.of("size", 0)));
    }

    private static List<Row> slidingRows() {
        return List.of(
                Row.ok(sliding(1), "three", THREE, list(list(1), list(2), list(3))),
                Row.ok(sliding(2), "three", THREE, list(list(1, 2), list(2, 3))),
                Row.ok(sliding(3), "three, size equal to the source", THREE,
                        list(list(1, 2, 3))),
                Row.none(sliding(4), "three, size plus one", THREE, List.of()),
                Row.ok(sliding(1, 1), "three, size and step 1", THREE,
                        list(list(1), list(2), list(3))),
                Row.ok(sliding(3, 1), "three, size equal to the source", THREE,
                        list(list(1, 2, 3))),
                Row.none(sliding(4, 1), "three, size plus one", THREE, List.of()),
                Row.ok(sliding(2, 2), "four", FOUR, list(list(1, 2), list(3, 4))),
                Row.ok(sliding(2, 3), "four", FOUR, list(list(1, 2))),
                Row.ok(sliding(1, 3), "four", FOUR, list(list(1), list(4))),
                Row.ok(sliding(1, 4), "four, step plus one over size", FOUR, list(list(1))),
                Row.ok(sliding(2), "null items", NULLS, list(list(1, null), list(null, 3))),
                Row.none(sliding(1), "an empty source", EMPTY, List.of()),
                Row.none(sliding(1, 1), "an empty source", EMPTY, List.of()),
                sizeTooSmall(sliding(0), "three, size zero", 0),
                sizeTooSmall(sliding(-1), "three, size minus one", -1),
                sizeTooSmall(sliding(0, 0), "three, size and step zero", 0),
                Row.fails(sliding(1, 0), "three, step zero", THREE,
                        DiwanCollectionsStepTooSmallException.class,
                        DiwanCollectionsErrorCode.STEP_TOO_SMALL, Map.of("step", 0)),
                Row.fails(sliding(2, -1), "three, step minus one", THREE,
                        DiwanCollectionsStepTooSmallException.class,
                        DiwanCollectionsErrorCode.STEP_TOO_SMALL, Map.of("step", -1)));
    }

    private static List<Row> chunkWhileRows() {
        BiPredicate<Object, List<Object>> consecutive =
                (x, run) -> (Integer) x == (Integer) run.get(run.size() - 1) + 1;
        BiPredicate<Object, List<Object>> notNull = (x, run) -> x != null;
        return List.of(
                Row.ok(chunkWhile("always", (x, run) -> true), "three", THREE,
                        list(list(1, 2, 3))),
                Row.ok(chunkWhile("never", (x, run) -> false), "three", THREE,
                        list(list(1), list(2), list(3))),
                Row.ok(chunkWhile("consecutive", consecutive), "gaps", list(1, 2, 4, 5, 9),
                        list(list(1, 2), list(4, 5), list(9))),
                Row.ok(chunkWhile("not null", notNull), "null items", NULLS,
                        list(list(1), list(null, 3))),
                Row.ok(chunkWhile("always", (x, run) -> true), "null items", NULLS,
                        list(list(1, null, 3))),
                Row.ok(chunkWhile("never", (x, run) -> false), "a null only", NULL_ONLY,
                        list(list((Object) null))),
                Row.none(chunkWhile("always", (x, run) -> true), "an empty source", EMPTY,
                        List.of()),
                Row.failsPlain(chunkWhile("null test", null), "three", THREE,
                        NullPointerException.class));
    }

    private static List<Row> chunkByRows() {
        Function<Object, Object> self = x -> x;
        return List.of(
                Row.ok(chunkBy("itself", self), "pairs and a triple",
                        list(1, 1, 2, 2, 3, 3, 3), list(list(1, 1), list(2, 2), list(3, 3, 3))),
                Row.ok(chunkBy("itself", self), "three", THREE,
                        list(list(1), list(2), list(3))),
                Row.ok(chunkBy("always null", x -> null), "null items", NULLS,
                        list(list(1, null, 3))),
                Row.ok(chunkBy("is null", x -> x == null), "null items", NULLS,
                        list(list(1), list((Object) null), list(3))),
                Row.ok(chunkBy("itself", self), "two nulls", TWO_NULLS,
                        list(list(null, null))),
                Row.ok(chunkBy("itself", self), "NaN and signed zeros",
                        list(Double.NaN, Double.NaN, 0.0, -0.0),
                        list(list(Double.NaN, Double.NaN), list(0.0), list(-0.0))),
                Row.none(chunkBy("itself", self), "an empty source", EMPTY, List.of()),
                Row.failsPlain(chunkBy("null key", null), "three", THREE,
                        NullPointerException.class));
    }

    private static List<Row> findRows() {
        return List.of(
                Row.ok(findFirst("above 1", greaterThan(1)), "three", THREE, Optional.of(2)),
                Row.none(findFirst("above 5", greaterThan(5)), "three", THREE, Optional.empty()),
                Row.none(findFirst("always", ALWAYS), "an empty source", EMPTY,
                        Optional.empty()),
                Row.none(findFirst("null", IS_NULL), "null items", NULLS, Optional.empty()),
                Row.ok(findFirst("not null", NOT_NULL), "null first", NULL_FIRST,
                        Optional.of(2)),
                Row.failsPlain(findFirst("null test", null), "three", THREE,
                        NullPointerException.class),
                Row.ok(firstOrFail(), "three", THREE, 1),
                Row.ok(firstOrFail(), "null first", NULL_FIRST, null),
                notFound(firstOrFail(), "an empty source", EMPTY),
                Row.ok(firstOrFail("above 1", greaterThan(1)), "three", THREE, 2),
                Row.ok(firstOrFail("null", IS_NULL), "null items", NULLS, null),
                notFound(firstOrFail("above 5", greaterThan(5)), "three", THREE),
                notFound(firstOrFail("always", ALWAYS), "an empty source", EMPTY),
                Row.failsPlain(firstOrFail("null test", null), "three", THREE,
                        NullPointerException.class));
    }

    private static List<Row> soleRows() {
        return List.of(
                Row.ok(sole(), "one item", ONE, 5),
                Row.ok(sole(), "a null only", NULL_ONLY, null),
                notFound(sole(), "an empty source", EMPTY),
                Row.differs(sole(), "two nulls", TWO_NULLS, multiple(2), multiple(2)),
                Row.differs(sole(), "three", THREE, multiple(3), multiple(2)),
                Row.differs(sole(), "four", FOUR, multiple(4), multiple(2)),
                Row.ok(sole("equal 2", equalTo(2)), "three", THREE, 2),
                Row.ok(sole("null", IS_NULL), "null items", NULLS, null),
                notFound(sole("above 5", greaterThan(5)), "three", THREE),
                notFound(sole("always", ALWAYS), "an empty source", EMPTY),
                Row.differs(sole("above 2", greaterThan(2)), "four, two matches", FOUR,
                        multiple(2), multiple(2)),
                Row.differs(sole("above 1", greaterThan(1)), "four, three matches", FOUR,
                        multiple(3), multiple(2)),
                Row.differs(sole("always", ALWAYS), "four, four matches", FOUR,
                        multiple(4), multiple(2)),
                Row.failsPlain(sole("null test", null), "three", THREE,
                        NullPointerException.class));
    }

    private static List<Row> testRows() {
        return List.of(
                Row.ok(containsWhere("equal 3", equalTo(3)), "three", THREE, true),
                Row.ok(containsWhere("equal 9", equalTo(9)), "three", THREE, false),
                Row.ok(containsWhere("always", ALWAYS), "an empty source", EMPTY, false),
                Row.ok(containsWhere("null", IS_NULL), "null items", NULLS, true),
                Row.ok(containsWhere("null", IS_NULL), "three", THREE, false),
                Row.failsPlain(containsWhere("null test", null), "three", THREE,
                        NullPointerException.class),
                Row.ok(every("above 0", greaterThan(0)), "three", THREE, true),
                Row.ok(every("above 1", greaterThan(1)), "three", THREE, false),
                Row.ok(every("never", NEVER), "an empty source", EMPTY, true),
                Row.ok(every("not null", NOT_NULL), "null items", NULLS, false),
                Row.ok(every("null", IS_NULL), "two nulls", TWO_NULLS, true),
                Row.failsPlain(every("null test", null), "three", THREE,
                        NullPointerException.class));
    }

    private static List<Row> sumRows() {
        List<Object> overflow = list(Long.MAX_VALUE, 1L);
        return List.of(
                Row.ok(sum(LONG_OR_TEN), "three", THREE, 6L),
                Row.ok(sum(LONG_OR_TEN), "null items", NULLS, 14L),
                Row.ok(sum(LONG_OR_TEN), "one item", ONE, 5L),
                Row.none(sum(LONG_OR_TEN), "an empty source", EMPTY, 0L),
                Row.ok(sum(LONG_OR_TEN), "a total that passes the range and comes back",
                        list(Long.MAX_VALUE, 1L, -1L), Long.MAX_VALUE),
                Row.fails(sum(LONG_OR_TEN), "a total above the range", overflow,
                        DiwanCollectionsSumOverflowException.class,
                        DiwanCollectionsErrorCode.SUM_OVERFLOW, Map.of()),
                Row.ok(sumDouble(), "simple doubles", list(0.5, 1.5, 2.0), 4.0),
                Row.ok(sumDouble(), "null items", list(0.5, null, 2.0), 2.75),
                Row.none(sumDouble(), "an empty source", EMPTY, 0.0),
                Row.ok(sumDecimal(DECIMAL_OR_ONE, 2), "eighths",
                        list(dec("0.125"), dec("0.125")), dec("0.25")),
                Row.ok(sumDecimal(DECIMAL_OR_ONE, 1), "null items", list(dec("1.5"), null),
                        dec("2.5")),
                Row.ok(sumDecimal(DECIMAL_OR_ONE, 0), "halves", list(dec("0.5"), dec("1.0")),
                        dec("2")),
                Row.none(sumDecimal(DECIMAL_OR_ONE, 2), "an empty source", EMPTY, dec("0.00")),
                Row.ok(sumDecimal(2, RoundingMode.HALF_UP), "rounding",
                        list(dec("0.129"), dec("0.129")), dec("0.26")),
                Row.ok(sumDecimal(2, RoundingMode.DOWN), "rounding",
                        list(dec("0.129"), dec("0.129")), dec("0.25")),
                Row.failsPlain(sumDecimal(2, RoundingMode.UNNECESSARY), "a total to round",
                        list(dec("0.129")), ArithmeticException.class),
                Row.fails(sumDecimal(DECIMAL_OR_ONE, -1), "three, scale minus one", THREE,
                        DiwanCollectionsScaleTooSmallException.class,
                        DiwanCollectionsErrorCode.SCALE_TOO_SMALL, Map.of("scale", -1)),
                Row.fails(sumDecimal(x -> null, 2), "three, a null result", THREE,
                        DiwanCollectionsNullCallbackResultException.class,
                        DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT,
                        Map.of("member", "sumDecimal", "argument", "value")));
    }

    private static List<Row> avgMinMaxRows() {
        Function<Object, String> text = x -> (String) x;
        return List.of(
                Row.ok(avg(), "three", THREE, OptionalDouble.of(2.0)),
                Row.ok(avg(), "two", list(4, 2), OptionalDouble.of(3.0)),
                Row.ok(avg(), "null items", NULLS, OptionalDouble.of(3.0)),
                Row.none(avg(), "an empty source", EMPTY, OptionalDouble.empty()),
                Row.ok(min(INT_KEY), "three", list(3, 1, 2), Optional.of(1)),
                Row.ok(min(INT_KEY), "null items", NULLS, Optional.of(1)),
                Row.ok(min(text), "text", list("b", "a", "c"), Optional.of("a")),
                Row.none(min(INT_KEY), "only null keys", TWO_NULLS, Optional.empty()),
                Row.none(min(INT_KEY), "an empty source", EMPTY, Optional.empty()),
                Row.ok(max(INT_KEY), "three", list(3, 1, 2), Optional.of(3)),
                Row.ok(max(INT_KEY), "null items", NULLS, Optional.of(3)),
                Row.ok(max(text), "text", list("b", "a", "c"), Optional.of("c")),
                Row.none(max(INT_KEY), "only null keys", TWO_NULLS, Optional.empty()),
                Row.none(max(INT_KEY), "an empty source", EMPTY, Optional.empty()));
    }

    private static List<Row> reduceRows() {
        BiFunction<Integer, Object, Integer> add =
                (acc, x) -> acc + (x == null ? 10 : (Integer) x);
        BiFunction<String, Object, String> comma =
                (acc, x) -> acc == null ? String.valueOf(x) : acc + "," + x;
        return List.of(
                Row.ok(reduce("add", 0, add), "three", THREE, 6),
                Row.ok(reduce("add", 100, add), "null items", NULLS, 114),
                Row.ok(reduce("comma", null, comma), "null items", NULLS, "1,null,3"),
                Row.none(reduce("add", 0, add), "an empty source", EMPTY, 0),
                Row.ok(reduce("comma", "start", comma), "an empty source", EMPTY, "start"),
                Row.failsPlain(reduce("null step", 0, null), "three", THREE,
                        NullPointerException.class));
    }

    private static List<Row> textRows() {
        String third = Double.toString(1.0 / 3.0);
        return List.of(
                Row.ok(implode(", "), "three", THREE, "1, 2, 3"),
                Row.ok(implode(", "), "null items", NULLS, "1, null, 3"),
                Row.ok(implode(", "), "one item", ONE, "5"),
                Row.none(implode(", "), "an empty source", EMPTY, ""),
                Row.ok(implode(""), "three, empty glue", THREE, "123"),
                Row.ok(implode("|"), "simple doubles", list(0.5, 2.0), "0.5|2.0"),
                Row.ok(implode("|"), "a third", list(1.0 / 3.0), third),
                Row.ok(implodeWith(","), "three", THREE, "<1>,<2>,<3>"),
                Row.ok(implodeWith(","), "null items", NULLS, "<1>,<null>,<3>"),
                Row.none(implodeWith(","), "an empty source", EMPTY, ""),
                Row.ok(join(", ", " and "), "three", THREE, "1, 2 and 3"),
                Row.ok(join(", ", " and "), "two", list(1, 2), "1 and 2"),
                Row.ok(join(", ", " and "), "one item", ONE, "5"),
                Row.none(join(", ", " and "), "an empty source", EMPTY, ""),
                Row.ok(join(",", ""), "three, empty final glue", THREE, "1,23"),
                Row.ok(join(", ", " and "), "null items", NULLS, "1, null and 3"),
                Row.ok(join(", ", " and "), "simple doubles", list(0.5, 2.0, 0.25),
                        "0.5, 2.0 and 0.25"),
                Row.failsPlain(joinNullGlue(), "three", THREE, NullPointerException.class));
    }

    private static List<Row> allRows() {
        List<Row> rows = new ArrayList<>();
        rows.addAll(zipRows());
        rows.addAll(zipAllRows());
        rows.addAll(chunkRows());
        rows.addAll(slidingRows());
        rows.addAll(chunkWhileRows());
        rows.addAll(chunkByRows());
        rows.addAll(findRows());
        rows.addAll(soleRows());
        rows.addAll(testRows());
        rows.addAll(sumRows());
        rows.addAll(avgMinMaxRows());
        rows.addAll(reduceRows());
        rows.addAll(textRows());
        return rows;
    }

    private static boolean isNothing(Object value) {
        if (value instanceof Collection<?> collection) {
            return collection.isEmpty();
        }
        if (value instanceof CharSequence text) {
            return text.length() == 0;
        }
        if (value instanceof Optional<?> optional) {
            return optional.isEmpty();
        }
        if (value instanceof OptionalDouble optional) {
            return optional.isEmpty();
        }
        if (value instanceof Number number) {
            return number.doubleValue() == 0.0;
        }
        return false;
    }

    private static Object copyOf(Object value) {
        if (value instanceof List<?> items) {
            List<Object> copy = new ArrayList<>();
            for (Object item : items) {
                copy.add(copyOf(item));
            }
            return copy;
        }
        return value;
    }

    private static Result run(Supplier<Object> call) {
        try {
            return Result.gives(call.get());
        } catch (DiwanCollectionsException e) {
            return Result.coded(e.getClass(), e.errorCode(), e.context());
        } catch (RuntimeException e) {
            return Result.plain(e.getClass());
        }
    }

    private static void assertExpectationListed(Row row) {
        for (Result result : List.of(row.eager(), row.lazy())) {
            if (result.error() != null) {
                continue;
            }
            assertEquals(row.nothing(), isNothing(result.value()),
                    () -> "expected value has the wrong emptiness: " + row.name());
        }
    }

    private static void assertResult(String side, Row row, Result expected, Result actual) {
        String where = side + " result of " + row.name();
        assertEquals(expected.error(), actual.error(), () -> "error class, " + where);
        assertEquals(expected.code(), actual.code(), () -> "error code, " + where);
        assertEquals(expected.context(), actual.context(), () -> "error context, " + where);
        assertEquals(expected.value(), actual.value(), () -> "value, " + where);
    }

    private static void assertParity(Row row) {
        assertExpectationListed(row);
        Result eager = run(() -> row.call().eager().apply(EnumerableList.of(row.source())));
        Result lazy = run(() -> row.call().lazy().apply(LazyEnumerable.from(row.source())));
        assertResult("eager", row, row.eager(), eager);
        assertResult("lazy", row, row.lazy(), lazy);
    }

    @TestFactory
    Stream<DynamicTest> lazyMemberGivesTheResultOfTheListCall() {
        return allRows().stream()
                .map(row -> dynamicTest(row.name(), () -> assertParity(row)));
    }

    @TestFactory
    Stream<DynamicTest> lazyAndEagerAgreeWhereTheRowNamesNoDifference() {
        return allRows().stream()
                .filter(row -> !row.eager().equals(row.lazy()))
                .map(row -> dynamicTest(row.name(), () -> {
                    assertTrue(row.call().name().startsWith("sole"),
                            () -> "only sole may differ: " + row.name());
                    assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND,
                            row.eager().code(), () -> row.name());
                    assertEquals(Map.of("count", 2), row.lazy().context(), () -> row.name());
                    assertFalse(Map.of("count", 2).equals(row.eager().context()),
                            () -> "eager counts every match: " + row.name());
                }));
    }

    @TestFactory
    Stream<DynamicTest> sourceChangedAfterTheCallDoesNotChangeTheResult() {
        return allRows().stream().filter(Row::givesValue)
                .map(row -> dynamicTest(row.name(), () -> {
                    List<Object> source = new ArrayList<>(row.source());
                    Object eagerBefore = copyOf(row.eager().value());
                    Object lazyBefore = copyOf(row.lazy().value());

                    Object eager = row.call().eager().apply(EnumerableList.of(source));
                    Object lazy = row.call().lazy().apply(LazyEnumerable.from(source));
                    source.clear();
                    source.add("changed");

                    assertEquals(eagerBefore, eager, () -> "eager value kept, " + row.name());
                    assertEquals(lazyBefore, lazy, () -> "lazy value kept, " + row.name());
                }));
    }

    @TestFactory
    Stream<DynamicTest> searchGivesTheSamePositionLazyAsOptionalLongAndEagerAsInt() {
        record SearchRow(
                String label, List<Object> source, Predicate<Object> test, int expected) {}
        List<SearchRow> rows = List.of(
                new SearchRow("three, equal 2", THREE, equalTo(2), 1),
                new SearchRow("three, above 0", THREE, greaterThan(0), 0),
                new SearchRow("four, above 2", FOUR, greaterThan(2), 2),
                new SearchRow("three, last", THREE, equalTo(3), 2),
                new SearchRow("three, no match", THREE, equalTo(9), -1),
                new SearchRow("null items, null", NULLS, IS_NULL, 1),
                new SearchRow("null first, null", NULL_FIRST, IS_NULL, 0),
                new SearchRow("an empty source", EMPTY, ALWAYS, -1));
        return rows.stream().map(row -> dynamicTest(row.label(), () -> {
            int eager = EnumerableList.of(row.source()).search(row.test());
            OptionalLong lazy = LazyEnumerable.from(row.source()).search(row.test());

            assertEquals(row.expected(), eager, () -> "eager search of " + row.label());
            assertEquals(row.expected() >= 0, lazy.isPresent(),
                    () -> "lazy search present, " + row.label());
            assertEquals(row.expected(), lazy.isPresent() ? (int) lazy.getAsLong() : -1,
                    () -> "lazy search of " + row.label());
        }));
    }

    @Test
    void searchRowsGoThroughTheSharedTableWithTheIntSpelling() {
        Row hit = Row.ok(search("equal 2", equalTo(2)), "three", THREE, 1);
        Row miss = Row.ok(search("equal 9", equalTo(9)), "three", THREE, -1);
        Row nullTest = Row.failsPlain(search("null test", null), "three", THREE,
                NullPointerException.class);

        assertParity(hit);
        assertParity(miss);
        assertParity(nullTest);
    }

    @Test
    void identityStepFailsAMemberSpecificAssertion() {
        Row wrong = Row.ok(identity(), "three", THREE, list(list(1), list(2), list(3)));

        assertThrows(AssertionError.class, () -> assertParity(wrong));
    }

    @TestFactory
    Stream<DynamicTest> identityStandsInForNoMemberOnAnyNonEmptyRow() {
        return allRows().stream()
                .filter(row -> !row.source().isEmpty())
                .filter(row -> !row.source().equals(row.eager().value()))
                .map(row -> dynamicTest(row.name(), () -> {
                    Row identityRow = row.withCall(identity());

                    assertThrows(AssertionError.class, () -> assertParity(identityRow),
                            () -> "identity passed for " + row.name());
                }));
    }

    @Test
    void identityStepPassesWhenTheExpectedItemsAreTheSource() {
        Row same = Row.ok(identity(), "three", THREE, list(1, 2, 3));

        assertParity(same);
    }

    @Test
    void emptyExpectationFailsForAMemberThatGivesItems() {
        Row wrong = Row.none(chunk(1), "three", THREE, List.of());

        assertThrows(AssertionError.class, () -> assertParity(wrong));
    }

    @Test
    void rowWithAnEmptyExpectedValueIsRefusedUnlessItIsMarkedEmpty() {
        Row wrong = Row.ok(chunk(1), "an empty source", EMPTY, List.of());

        assertThrows(AssertionError.class, () -> assertParity(wrong));
    }

    @Test
    void everyMemberNamedInTheBriefHasAtLeastOneRow() {
        List<String> names = allRows().stream().map(row -> row.call().name()).toList();
        List<String> members = List.of("zip ", "zipAll ", "chunk(", "sliding(",
                "chunkWhile", "chunkBy",
                "findFirst", "firstOrFail", "sole", "containsWhere", "every", "sum", "sumDouble",
                "sumDecimal", "avg", "min", "max", "reduce", "implode", "join");

        for (String member : members) {
            assertTrue(names.stream().anyMatch(name -> name.startsWith(member)),
                    () -> "no row for " + member);
        }
    }
}
