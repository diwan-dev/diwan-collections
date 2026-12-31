// --- about start ---
// desc: Tests that every member rejects a null argument with a named NullPointerException.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;
import java.util.function.UnaryOperator;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.aristonis.diwan.collection.list.Partition;
import org.junit.jupiter.api.Test;

class EnumerableListNullArgumentTest {

    private record NullCase(String member, String parameter, Consumer<EnumerableList<String>> call) {}

    private static final Function<String, String> NULL_KEY = null;
    private static final Collection<String> NULL_VALUES = null;
    private static final Function<String, Integer> NULL_NUMBER_KEY = null;
    private static final Integer NULL_BOUND = null;
    private static final Class<String> NULL_TYPE = null;
    private static final Class<?>[] NULL_TYPES = null;
    private static final Function<String, CharSequence> NULL_TEXT = null;
    private static final Comparator<String> NULL_ORDER = null;
    private static final Predicate<String> NULL_TEST = null;
    private static final Iterable<String> NULL_OTHERS = null;
    private static final CharSequence NULL_GLUE = null;
    private static final SortDirection NULL_DIRECTION = null;

    private static final List<NullCase> CASES = asList(
            new NullCase("sortedBy(key)", "key", list -> list.sortedBy(NULL_KEY)),
            new NullCase("sortedBy(key, direction)", "direction",
                    list -> list.sortedBy(s -> s, NULL_DIRECTION)),
            new NullCase("sortedBy(null, direction)", "key",
                    list -> list.sortedBy(NULL_KEY, SortDirection.ASC)),
            new NullCase("sortUsing(order)", "order", list -> list.sortUsing(NULL_ORDER)),
            new NullCase("unique(key)", "key", list -> list.unique(NULL_KEY)),
            new NullCase("duplicates(value)", "value", list -> list.duplicates(NULL_KEY)),
            new NullCase("diff(others)", "others", list -> list.diff(NULL_OTHERS)),
            new NullCase("intersection(others)", "others", list -> list.intersection(NULL_OTHERS)),
            new NullCase("partition(test)", "test", list -> list.partition(NULL_TEST)),
            new NullCase("pluck(property)", "property", list -> list.pluck(NULL_KEY)),
            new NullCase("implode(glue)", "glue", list -> list.implode(NULL_GLUE)),
            new NullCase("implode(text, glue)", "text", list -> list.implode(NULL_TEXT, ",")),
            new NullCase("implode(text, null)", "glue", list -> list.implode(s -> s, NULL_GLUE)),
            new NullCase("join(glue, finalGlue)", "glue", list -> list.join(NULL_GLUE, "x")),
            new NullCase("join(glue, null)", "finalGlue", list -> list.join(",", NULL_GLUE)));

    private static final Function<String, String> NULL_MAPPER = null;
    private static final Function<String, Iterable<String>> NULL_EXPANDER = null;
    private static final Consumer<String> NULL_ACTION = null;
    private static final Consumer<EnumerableList<String>> NULL_TAP = null;
    private static final Function<EnumerableList<String>, String> NULL_CALLBACK = null;
    private static final UnaryOperator<EnumerableList<String>> NULL_OPERATOR = null;
    private static final BiFunction<String, String, String> NULL_COMBINER = null;
    private static final BiPredicate<String, List<String>> NULL_CHUNK_TEST = null;
    private static final UnaryOperator<EnumerableList<String>> SAME = list -> list;
    private static final Function<String, Object> NULL_CHUNK_KEY = null;
    private static final Random NULL_RANDOM = null;

    private static final List<NullCase> TRANSFORM_CASES = asList(
            new NullCase("filter(test)", "test", list -> list.filter(NULL_TEST)),
            new NullCase("reject(test)", "test", list -> list.reject(NULL_TEST)),
            new NullCase("where(key, value)", "key", list -> list.where(NULL_KEY, "a")),
            new NullCase("where(key, null)", "key", list -> list.where(NULL_KEY, null)),
            new NullCase("whereNull(key)", "key", list -> list.whereNull(NULL_KEY)),
            new NullCase("whereNotNull(key)", "key", list -> list.whereNotNull(NULL_KEY)),
            new NullCase("whereIn(key, values)", "key",
                    list -> list.whereIn(NULL_KEY, asList("a"))),
            new NullCase("whereIn(key, null)", "values",
                    list -> list.whereIn(s -> s, NULL_VALUES)),
            new NullCase("whereNotIn(key, values)", "key",
                    list -> list.whereNotIn(NULL_KEY, asList("a"))),
            new NullCase("whereNotIn(key, null)", "values",
                    list -> list.whereNotIn(s -> s, NULL_VALUES)),
            new NullCase("whereBetween(null, from, to)", "key",
                    list -> list.whereBetween(NULL_NUMBER_KEY, 1, 2)),
            new NullCase("whereBetween(null, null, to)", "key",
                    list -> list.whereBetween(NULL_NUMBER_KEY, NULL_BOUND, 2)),
            new NullCase("whereBetween(key, null, to)", "from",
                    list -> list.whereBetween(String::length, NULL_BOUND, 2)),
            new NullCase("whereBetween(key, null, null)", "from",
                    list -> list.whereBetween(String::length, NULL_BOUND, NULL_BOUND)),
            new NullCase("whereBetween(key, from, null)", "to",
                    list -> list.whereBetween(String::length, 1, NULL_BOUND)),
            new NullCase("whereNotBetween(null, from, to)", "key",
                    list -> list.whereNotBetween(NULL_NUMBER_KEY, 1, 2)),
            new NullCase("whereNotBetween(null, null, to)", "key",
                    list -> list.whereNotBetween(NULL_NUMBER_KEY, NULL_BOUND, 2)),
            new NullCase("whereNotBetween(key, null, to)", "from",
                    list -> list.whereNotBetween(String::length, NULL_BOUND, 2)),
            new NullCase("whereNotBetween(key, null, null)", "from",
                    list -> list.whereNotBetween(String::length, NULL_BOUND, NULL_BOUND)),
            new NullCase("whereNotBetween(key, from, null)", "to",
                    list -> list.whereNotBetween(String::length, 1, NULL_BOUND)),
            new NullCase("whereInstanceOf(null type)", "type",
                    list -> list.whereInstanceOf(NULL_TYPE)),
            new NullCase("whereInstanceOf(null types)", "types",
                    list -> list.whereInstanceOf(NULL_TYPES)),
            new NullCase("whereInstanceOf(types with a null)", "types",
                    list -> list.whereInstanceOf(String.class, null)),
            new NullCase("map(mapper)", "mapper", list -> list.map(NULL_MAPPER)),
            new NullCase("flatMap(mapper)", "mapper", list -> list.flatMap(NULL_EXPANDER)),
            new NullCase("each(action)", "action", list -> list.each(NULL_ACTION)),
            new NullCase("eachWhile(test)", "test", list -> list.eachWhile(NULL_TEST)),
            new NullCase("tap(action)", "action", list -> list.tap(NULL_TAP)),
            new NullCase("pipe(callback)", "callback", list -> list.pipe(NULL_CALLBACK)),
            new NullCase("applyWhen(true, null)", "callback",
                    list -> list.applyWhen(true, NULL_OPERATOR)),
            new NullCase("applyWhen(false, null)", "callback",
                    list -> list.applyWhen(false, NULL_OPERATOR)),
            new NullCase("applyWhen(true, callback, null)", "otherwise",
                    list -> list.applyWhen(true, SAME, NULL_OPERATOR)),
            new NullCase("applyWhen(false, callback, null)", "otherwise",
                    list -> list.applyWhen(false, SAME, NULL_OPERATOR)),
            new NullCase("applyWhen(true, null, otherwise)", "callback",
                    list -> list.applyWhen(true, NULL_OPERATOR, SAME)),
            new NullCase("applyWhen(false, null, otherwise)", "callback",
                    list -> list.applyWhen(false, NULL_OPERATOR, SAME)),
            new NullCase("applyUnless(true, null)", "callback",
                    list -> list.applyUnless(true, NULL_OPERATOR)),
            new NullCase("applyUnless(false, null)", "callback",
                    list -> list.applyUnless(false, NULL_OPERATOR)),
            new NullCase("applyUnless(true, callback, null)", "otherwise",
                    list -> list.applyUnless(true, SAME, NULL_OPERATOR)),
            new NullCase("applyUnless(false, callback, null)", "otherwise",
                    list -> list.applyUnless(false, SAME, NULL_OPERATOR)),
            new NullCase("applyUnless(true, null, otherwise)", "callback",
                    list -> list.applyUnless(true, NULL_OPERATOR, SAME)),
            new NullCase("applyUnless(false, null, otherwise)", "callback",
                    list -> list.applyUnless(false, NULL_OPERATOR, SAME)),
            new NullCase("concat(items)", "items", list -> list.concat(NULL_OTHERS)),
            new NullCase("zip(other, combiner)", "other",
                    list -> list.zip(NULL_OTHERS, (a, b) -> a)),
            new NullCase("zip(items, null)", "combiner",
                    list -> list.zip(asList("x"), NULL_COMBINER)),
            new NullCase("zipAll(other, combiner)", "other",
                    list -> list.zipAll(NULL_OTHERS, (a, b) -> a)),
            new NullCase("zipAll(items, null)", "combiner",
                    list -> list.zipAll(asList("x"), NULL_COMBINER)),
            new NullCase("takeUntil(test)", "test", list -> list.takeUntil(NULL_TEST)),
            new NullCase("takeWhile(test)", "test", list -> list.takeWhile(NULL_TEST)),
            new NullCase("skipUntil(test)", "test", list -> list.skipUntil(NULL_TEST)),
            new NullCase("skipWhile(test)", "test", list -> list.skipWhile(NULL_TEST)),
            new NullCase("chunkWhile(test)", "test", list -> list.chunkWhile(NULL_CHUNK_TEST)),
            new NullCase("chunkBy(key)", "key", list -> list.chunkBy(NULL_CHUNK_KEY)),
            new NullCase("shuffled(random)", "random", list -> list.shuffled(NULL_RANDOM)),
            new NullCase("applyWhenEmpty(null)", "callback",
                    list -> list.applyWhenEmpty(NULL_OPERATOR)),
            new NullCase("applyWhenEmpty(null, otherwise)", "callback",
                    list -> list.applyWhenEmpty(NULL_OPERATOR, SAME)),
            new NullCase("applyWhenEmpty(callback, null)", "otherwise",
                    list -> list.applyWhenEmpty(SAME, NULL_OPERATOR)));

    private static final ToLongFunction<String> NULL_TO_LONG = null;
    private static final ToDoubleFunction<String> NULL_TO_DOUBLE = null;
    private static final Function<String, BigDecimal> NULL_DECIMAL = null;
    private static final RoundingMode NULL_ROUNDING = null;
    private static final Function<String, BigDecimal> ONE_DECIMAL = text -> BigDecimal.ONE;
    private static final Predicate<String> ANY_TEXT = text -> true;

    private static final List<NullCase> AGGREGATE_CASES = asList(
            new NullCase("sum(value)", "value", list -> list.sum(NULL_TO_LONG)),
            new NullCase("sumDouble(value)", "value", list -> list.sumDouble(NULL_TO_DOUBLE)),
            new NullCase("sumDecimal(value, scale)", "value",
                    list -> list.sumDecimal(NULL_DECIMAL, 2)),
            new NullCase("sumDecimal(value, scale, mode)", "value",
                    list -> list.sumDecimal(NULL_DECIMAL, 2, RoundingMode.HALF_UP)),
            new NullCase("sumDecimal(value, scale, null mode)", "mode",
                    list -> list.sumDecimal(ONE_DECIMAL, 2, NULL_ROUNDING)),
            new NullCase("avg(value)", "value", list -> list.avg(NULL_TO_DOUBLE)),
            new NullCase("median(value)", "value", list -> list.median(NULL_TO_DOUBLE)),
            new NullCase("min(key)", "key", list -> list.min(NULL_KEY)),
            new NullCase("max(key)", "key", list -> list.max(NULL_KEY)),
            new NullCase("mode(value)", "value",
                    list -> list.mode((Function<String, String>) null)),
            new NullCase("percentage(test, scale)", "test",
                    list -> list.percentage(NULL_TEST, 2)),
            new NullCase("percentageDecimal(test, scale)", "test",
                    list -> list.percentageDecimal(NULL_TEST, 2)),
            new NullCase("percentageDecimal(test, scale, null mode)", "mode",
                    list -> list.percentageDecimal(ANY_TEXT, 2, NULL_ROUNDING)),
            new NullCase("percentageDecimal(test, scale, mode)", "test",
                    list -> list.percentageDecimal(NULL_TEST, 2, RoundingMode.HALF_UP)),
            new NullCase("reduce(initial, null step)", "step",
                    list -> list.reduce(0, (BiFunction<Integer, String, Integer>) null)),
            new NullCase("every(test)", "test", list -> list.every(NULL_TEST)));

    /** A receiver that fails the test the moment any element or its size is read. */
    private static final class UnreadableList extends AbstractEnumerableList<String> {

        @Override
        public String get(int index) {
            throw new AssertionError("an element was read");
        }

        @Override
        public int size() {
            throw new AssertionError("the size was read");
        }
    }

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static void assertEveryCaseThrowsNamedParameter(EnumerableList<String> receiver) {
        assertEveryCaseThrowsNamedParameter(CASES, receiver);
    }

    private static void assertEveryCaseThrowsNamedParameter(
            List<NullCase> cases, EnumerableList<String> receiver) {
        for (NullCase c : cases) {
            NullPointerException e = assertThrows(
                    NullPointerException.class, () -> c.call().accept(receiver), c.member());
            assertEquals(c.parameter(), e.getMessage(), c.member());
        }
    }

    // null arguments on a non-empty receiver

    @Test
    void nullArgumentThrowsNamedNullPointerExceptionOnNonEmptyReceiver() {
        EnumerableList<String> list = strings("b", "a", "b");

        assertEveryCaseThrowsNamedParameter(list);
    }

    // null arguments on an empty receiver

    @Test
    void nullArgumentThrowsNamedNullPointerExceptionOnEmptyReceiver() {
        EnumerableList<String> list = strings();

        assertEveryCaseThrowsNamedParameter(list);
    }

    // null arguments to the aggregate members

    @Test
    void nullAggregateArgumentThrowsNamedNullPointerExceptionOnNonEmptyReceiver() {
        EnumerableList<String> list = strings("b", "a", "b");

        assertEveryCaseThrowsNamedParameter(AGGREGATE_CASES, list);
    }

    @Test
    void nullAggregateArgumentThrowsNamedNullPointerExceptionOnEmptyReceiver() {
        EnumerableList<String> list = strings();

        assertEveryCaseThrowsNamedParameter(AGGREGATE_CASES, list);
    }

    // a null initial value is a value, not an argument error

    @Test
    void nullInitialValueReachesTheFirstReduceStep() {
        EnumerableList<String> list = strings("b", "a");
        List<String> carries = new ArrayList<>();

        assertDoesNotThrow(() -> list.<String>reduce(null, (carry, item) -> {
            carries.add(carry);
            return item;
        }));

        assertEquals(asList(null, "b"), carries);
    }

    // receiver after a rejected call

    @Test
    void nullArgumentLeavesTheReceiverUnchanged() {
        EnumerableList<String> list = strings("b", "a", "b");

        for (NullCase c : CASES) {
            assertThrows(NullPointerException.class, () -> c.call().accept(list), c.member());
        }

        assertEquals(asList("b", "a", "b"), list);
    }

    // no work before the check

    @Test
    void implodeWithNullGlueNeverCallsTheMapper() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<String> list = strings("a", "b");

        assertThrows(NullPointerException.class, () -> list.implode(s -> {
            calls.incrementAndGet();
            return s;
        }, NULL_GLUE));

        assertEquals(0, calls.get());
    }

    @Test
    void sortedByWithNullKeyAndNullDirectionThrowsNamingKeyFirst() {
        EnumerableList<String> list = strings("b", "a");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.sortedBy(NULL_KEY, NULL_DIRECTION));

        assertEquals("key", e.getMessage());
    }

    @Test
    void sortedByWithNullDirectionNeverCallsTheKeyFunction() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<String> list = strings("b", "a");

        assertThrows(NullPointerException.class, () -> list.sortedBy(s -> {
            calls.incrementAndGet();
            return s;
        }, NULL_DIRECTION));

        assertEquals(0, calls.get());
    }

    // null elements are data, not arguments

    @Test
    void diffAndIntersectionAcceptNullElementsInReceiverAndArgument() {
        EnumerableList<String> list = strings("a", null, "b");
        Iterable<String> others = asList("b", null);

        assertEquals(asList("a"), list.diff(others));
        assertEquals(asList(null, "b"), list.intersection(others));
    }

    @Test
    void uniqueAndDuplicatesAcceptNullElements() {
        EnumerableList<String> list = strings("a", null, "a", null);

        assertEquals(asList("a", null), list.unique());
        assertEquals(asList("a", null), list.duplicates());
    }

    @Test
    void partitionAcceptsNullElementsWithANullSafePredicate() {
        EnumerableList<String> list = strings("a", null, "b");

        Partition<String> parts = assertDoesNotThrow(() -> list.partition(s -> s != null));

        assertEquals(asList("a", "b"), parts.passed());
        assertEquals(asList((String) null), parts.failed());
    }

    @Test
    void pluckAcceptsNullElementsWithANullSafeFunction() {
        EnumerableList<String> list = strings("a", null);

        EnumerableList<String> result = list.pluck(s -> s == null ? "none" : s);

        assertEquals(asList("a", "none"), result);
    }

    @Test
    void implodeAndJoinWriteNullElementsAsText() {
        EnumerableList<String> list = strings("a", null);

        assertEquals("a,null", list.implode(","));
        assertEquals("a-null", list.join(",", "-"));
    }

    // transform, flow and combine members: null arguments

    @Test
    void transformMembersThrowNamedNullPointerExceptionOnNonEmptyReceiver() {
        EnumerableList<String> list = strings("b", "a", "b");

        assertEveryCaseThrowsNamedParameter(TRANSFORM_CASES, list);
    }

    @Test
    void transformMembersThrowNamedNullPointerExceptionOnEmptyReceiver() {
        EnumerableList<String> list = strings();

        assertEveryCaseThrowsNamedParameter(TRANSFORM_CASES, list);
    }

    @Test
    void transformMembersCheckArgumentsBeforeReadingAnyElement() {
        EnumerableList<String> list = new UnreadableList();

        assertEveryCaseThrowsNamedParameter(TRANSFORM_CASES, list);
    }

    @Test
    void transformMembersLeaveTheReceiverUnchangedAfterEachFailingCall() {
        EnumerableList<String> list = strings("b", "a", "b");

        for (NullCase c : TRANSFORM_CASES) {
            assertThrows(NullPointerException.class, () -> c.call().accept(list), c.member());
            assertEquals(asList("b", "a", "b"), list, c.member());
        }
    }

    @Test
    void applyWhenWithNullOtherwiseNeverCallsTheCallbacks() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.applyWhen(false, l -> {
                    calls.incrementAndGet();
                    return l;
                }, NULL_OPERATOR));

        assertEquals("otherwise", e.getMessage());
        assertEquals(0, calls.get());
    }

    @Test
    void applyWhenWithNullCallbackNeverCallsOtherwise() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.applyWhen(false, NULL_OPERATOR, l -> {
                    calls.incrementAndGet();
                    return l;
                }));

        assertEquals("callback", e.getMessage());
        assertEquals(0, calls.get());
    }

    @Test
    void zipWithNullOtherNeverCallsTheCombiner() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.zip(NULL_OTHERS, (a, b) -> {
                    calls.incrementAndGet();
                    return a;
                }));

        assertEquals("other", e.getMessage());
        assertEquals(0, calls.get());
    }

    // null elements and a null pad value are data

    @Test
    void filterRejectMapAndFlatMapAcceptNullElementsWithNullSafeFunctions() {
        EnumerableList<String> list = strings("a", null, "b");

        assertEquals(asList("a", "b"), list.filter(s -> s != null));
        assertEquals(asList((String) null), list.reject(s -> s != null));
        assertEquals(asList("a", "none", "b"), list.map(s -> s == null ? "none" : s));
        assertEquals(asList("a", null, null, null, "b", null), list.flatMap(s -> asList(s, null)));
    }

    @Test
    void eachAndEachWhileVisitNullElements() {
        EnumerableList<String> list = strings("a", null, "b");
        List<String> seen = new ArrayList<>();

        assertDoesNotThrow(() -> list.each(seen::add));
        assertEquals(asList("a", null, "b"), seen);

        List<String> seenWhile = new ArrayList<>();
        assertDoesNotThrow(() -> list.eachWhile(s -> {
            seenWhile.add(s);
            return true;
        }));
        assertEquals(asList("a", null, "b"), seenWhile);
    }

    @Test
    void concatAcceptsNullElementsInReceiverAndArgument() {
        EnumerableList<String> list = strings("a", null);
        Iterable<String> items = asList(null, "c");

        assertEquals(asList("a", null, null, "c"), list.concat(items));
    }

    @Test
    void zipAcceptsNullElementsInReceiverAndArgument() {
        EnumerableList<String> list = strings("a", null, "b");
        Iterable<String> other = asList("x", null, "z");

        EnumerableList<String> result = list.zip(other, (left, right) -> left + "|" + right);

        assertEquals(asList("a|x", "null|null", "b|z"), result);
    }

    @Test
    void reverseAndPadAcceptNullElementsAndANullPadValue() {
        EnumerableList<String> list = strings("a", null, "b");

        assertEquals(asList("b", null, "a"), list.reverse());
        assertEquals(asList("a", null, "b", null, null), list.pad(5, null));
    }
}
