// --- about start ---
// desc: Tests applyWhen and applyUnless.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class EnumerableListConditionalTest {

    private record Person(int id, String name) {}

    private static final UnaryOperator<EnumerableList<String>> NULL_CALLBACK = null;
    private static final UnaryOperator<EnumerableList<String>> NULL_OTHERWISE = null;

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static UnaryOperator<EnumerableList<String>> countingIdentity(AtomicInteger calls) {
        return list -> {
            calls.incrementAndGet();
            return list;
        };
    }

    // applyWhen(condition, callback)

    @Test
    void applyWhenTrueReturnsTheCallbackResult() {
        EnumerableList<String> list = strings("a", "b", "a");

        EnumerableList<String> result = list.applyWhen(true, l -> l.filter(s -> !s.equals("b")));

        assertEquals(asList("a", "a"), result);
    }

    @Test
    void applyWhenFalseReturnsTheReceiverItself() {
        EnumerableList<String> list = strings("a", "b", "a");

        EnumerableList<String> result = list.applyWhen(false, l -> l.filter(s -> !s.equals("b")));

        assertSame(list, result);
    }

    @Test
    void applyWhenFalseNeverCallsTheCallback() {
        EnumerableList<String> list = strings("a", "b");
        AtomicInteger calls = new AtomicInteger();

        list.applyWhen(false, countingIdentity(calls));

        assertEquals(0, calls.get());
    }

    @Test
    void applyWhenTruePassesAnEmptyListToTheCallback() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<String> result = list.applyWhen(true, countingIdentity(calls));

        assertEquals(1, calls.get());
        assertEquals(asList(), result);
    }

    @Test
    void applyWhenReturnsTheCallbackValueNotACopy() {
        EnumerableList<String> list = strings("a");
        EnumerableList<String> sentinel = strings("x", "y");

        EnumerableList<String> result = list.applyWhen(true, l -> sentinel);

        assertSame(sentinel, result);
    }

    @Test
    void applyWhenTrueWorksOnRecordsOfData() {
        EnumerableList<Person> people =
                EnumerableList.of(asList(new Person(2, "b"), new Person(1, "a")));

        EnumerableList<Person> result = people.applyWhen(true, l -> l.filter(p -> p.id() > 1));
        assertEquals(asList(new Person(2, "b")), result);
    }

    @Test
    void applyWhenCallbackReturningNullThrowsNullCallbackResultError() {
        EnumerableList<String> list = strings("a");

        DiwanCollectionsException e = assertThrows(
                DiwanCollectionsException.class, () -> list.applyWhen(true, l -> null));

        assertEquals(
                "diwan.collections.NULL_CALLBACK_RESULT: applyWhen callback returned null",
                e.getMessage());
        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, e.errorCode());
        assertEquals(Map.of("member", "applyWhen", "argument", "callback"), e.context());
    }

    @Test
    void applyWhenNullCallbackThrowsNamedException() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.applyWhen(false, NULL_CALLBACK));

        assertEquals("callback", e.getMessage());
    }

    @Test
    void applyWhenNullCallbackThrowsEvenWhenConditionIsTrue() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.applyWhen(true, NULL_CALLBACK));

        assertEquals("callback", e.getMessage());
    }

    @Test
    void applyWhenCallbackThatThrowsPropagatesAndLeavesTheReceiverUnchanged() {
        EnumerableList<String> list = strings("a", "b");
        IllegalStateException failure = new IllegalStateException("boom");

        IllegalStateException e = assertThrows(
                IllegalStateException.class, () -> list.applyWhen(true, l -> {
                    throw failure;
                }));

        assertSame(failure, e);
        assertEquals(asList("a", "b"), list);
    }

    // applyWhen(condition, callback, otherwise)

    @Test
    void applyWhenWithOtherwiseTrueAppliesTheCallback() {
        EnumerableList<String> list = strings("a", "b", "a");

        EnumerableList<String> result =
                list.applyWhen(true, l -> l.filter(s -> !s.equals("b")), l -> l.reverse());

        assertEquals(asList("a", "a"), result);
    }

    @Test
    void applyWhenWithOtherwiseFalseAppliesOtherwiseToTheReceiver() {
        EnumerableList<String> list = strings("a", "b", "c");

        EnumerableList<String> result =
                list.applyWhen(false, l -> l.filter(s -> !s.equals("b")), l -> l.reverse());

        assertEquals(asList("c", "b", "a"), result);
    }

    @Test
    void applyWhenWithOtherwiseTrueNeverCallsOtherwise() {
        EnumerableList<String> list = strings("a", "b");
        AtomicInteger calls = new AtomicInteger();

        list.applyWhen(true, l -> l.filter(s -> !s.equals("b")), countingIdentity(calls));

        assertEquals(0, calls.get());
    }

    @Test
    void applyWhenWithOtherwiseFalseNeverCallsCallback() {
        EnumerableList<String> list = strings("a", "b");
        AtomicInteger calls = new AtomicInteger();

        list.applyWhen(false, countingIdentity(calls), l -> l.reverse());

        assertEquals(0, calls.get());
    }

    @Test
    void applyWhenOtherwiseReturningNullThrowsNullCallbackResultError() {
        EnumerableList<String> list = strings("a");

        DiwanCollectionsException e = assertThrows(
                DiwanCollectionsException.class,
                () -> list.applyWhen(false, l -> l.filter(s -> !s.equals("b")), l -> null));

        assertEquals(
                "diwan.collections.NULL_CALLBACK_RESULT: applyWhen otherwise returned null",
                e.getMessage());
        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, e.errorCode());
        assertEquals(Map.of("member", "applyWhen", "argument", "otherwise"), e.context());
    }

    @Test
    void applyWhenWithOtherwiseCallbackReturningNullThrowsNullCallbackResultError() {
        EnumerableList<String> list = strings("a");

        DiwanCollectionsException e = assertThrows(
                DiwanCollectionsException.class,
                () -> list.applyWhen(true, l -> null, l -> l.reverse()));

        assertEquals(
                "diwan.collections.NULL_CALLBACK_RESULT: applyWhen callback returned null",
                e.getMessage());
        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, e.errorCode());
        assertEquals(Map.of("member", "applyWhen", "argument", "callback"), e.context());
    }

    @Test
    void applyWhenNullOtherwiseThrowsNamedException() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class,
                () -> list.applyWhen(false, l -> l.filter(s -> !s.equals("b")), NULL_OTHERWISE));

        assertEquals("otherwise", e.getMessage());
    }

    @Test
    void applyWhenNullCallbackWithOtherwiseThrowsNamedException() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class,
                () -> list.applyWhen(true, NULL_CALLBACK, l -> l.reverse()));

        assertEquals("callback", e.getMessage());
    }

    @Test
    void applyWhenBothNullChecksCallbackFirst() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class,
                () -> list.applyWhen(true, NULL_CALLBACK, NULL_OTHERWISE));

        assertEquals("callback", e.getMessage());
    }

    // applyUnless(condition, callback)

    @Test
    void applyUnlessFalseReturnsTheCallbackResult() {
        EnumerableList<String> list = strings("a", "b", "c");

        EnumerableList<String> result = list.applyUnless(false, l -> l.reverse());

        assertEquals(asList("c", "b", "a"), result);
    }

    @Test
    void applyUnlessTrueReturnsTheReceiverItself() {
        EnumerableList<String> list = strings("a", "b", "c");

        EnumerableList<String> result = list.applyUnless(true, l -> l.reverse());

        assertSame(list, result);
    }

    @Test
    void applyUnlessTrueNeverCallsTheCallback() {
        EnumerableList<String> list = strings("a", "b");
        AtomicInteger calls = new AtomicInteger();

        list.applyUnless(true, countingIdentity(calls));

        assertEquals(0, calls.get());
    }

    @Test
    void applyUnlessFalsePassesAnEmptyListToTheCallback() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<String> result = list.applyUnless(false, countingIdentity(calls));

        assertEquals(1, calls.get());
        assertEquals(asList(), result);
    }

    @Test
    void applyUnlessCallbackReturningNullThrowsNullCallbackResultError() {
        EnumerableList<String> list = strings("a");

        DiwanCollectionsException e = assertThrows(
                DiwanCollectionsException.class, () -> list.applyUnless(false, l -> null));

        assertEquals(
                "diwan.collections.NULL_CALLBACK_RESULT: applyUnless callback returned null",
                e.getMessage());
        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, e.errorCode());
        assertEquals(Map.of("member", "applyUnless", "argument", "callback"), e.context());
    }

    @Test
    void applyUnlessNullCallbackThrowsNamedExceptionForBothConditions() {
        EnumerableList<String> list = strings("a");

        NullPointerException whenTrue = assertThrows(
                NullPointerException.class, () -> list.applyUnless(true, NULL_CALLBACK));
        NullPointerException whenFalse = assertThrows(
                NullPointerException.class, () -> list.applyUnless(false, NULL_CALLBACK));

        assertEquals("callback", whenTrue.getMessage());
        assertEquals("callback", whenFalse.getMessage());
    }

    // applyUnless(condition, callback, otherwise)

    @Test
    void applyUnlessWithOtherwiseFalseAppliesTheCallback() {
        EnumerableList<String> list = strings("a", "b", "a");

        EnumerableList<String> result =
                list.applyUnless(false, l -> l.filter(s -> !s.equals("b")), l -> l.reverse());

        assertEquals(asList("a", "a"), result);
    }

    @Test
    void applyUnlessWithOtherwiseTrueAppliesOtherwiseToTheReceiver() {
        EnumerableList<String> list = strings("a", "b", "c");

        EnumerableList<String> result =
                list.applyUnless(true, l -> l.filter(s -> !s.equals("b")), l -> l.reverse());

        assertEquals(asList("c", "b", "a"), result);
    }

    @Test
    void applyUnlessWithOtherwiseFalseNeverCallsOtherwise() {
        EnumerableList<String> list = strings("a", "b");
        AtomicInteger calls = new AtomicInteger();

        list.applyUnless(false, l -> l.filter(s -> !s.equals("b")), countingIdentity(calls));

        assertEquals(0, calls.get());
    }

    @Test
    void applyUnlessOtherwiseReturningNullThrowsNullCallbackResultError() {
        EnumerableList<String> list = strings("a");

        DiwanCollectionsException e = assertThrows(
                DiwanCollectionsException.class,
                () -> list.applyUnless(true, l -> l.filter(s -> !s.equals("b")), l -> null));

        assertEquals(
                "diwan.collections.NULL_CALLBACK_RESULT: applyUnless otherwise returned null",
                e.getMessage());
        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, e.errorCode());
        assertEquals(Map.of("member", "applyUnless", "argument", "otherwise"), e.context());
    }

    @Test
    void applyUnlessNullOtherwiseThrowsNamedException() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class,
                () -> list.applyUnless(true, l -> l.filter(s -> !s.equals("b")), NULL_OTHERWISE));

        assertEquals("otherwise", e.getMessage());
    }

    @Test
    void applyUnlessBothNullChecksCallbackFirst() {
        EnumerableList<String> list = strings("a");

        NullPointerException e = assertThrows(
                NullPointerException.class,
                () -> list.applyUnless(false, NULL_CALLBACK, NULL_OTHERWISE));

        assertEquals("callback", e.getMessage());
    }

    // truth table and overload resolution

    @Test
    void conditionAndMethodTruthTableRunsTheCallbackOnlyWhenExpected() {
        EnumerableList<String> list = strings("a", "b");
        AtomicInteger whenTrue = new AtomicInteger();
        AtomicInteger whenFalse = new AtomicInteger();
        AtomicInteger unlessTrue = new AtomicInteger();
        AtomicInteger unlessFalse = new AtomicInteger();

        list.applyWhen(true, countingIdentity(whenTrue));
        list.applyWhen(false, countingIdentity(whenFalse));
        list.applyUnless(true, countingIdentity(unlessTrue));
        list.applyUnless(false, countingIdentity(unlessFalse));

        assertEquals(1, whenTrue.get());
        assertEquals(0, whenFalse.get());
        assertEquals(0, unlessTrue.get());
        assertEquals(1, unlessFalse.get());
    }

    @Test
    void lambdaCallsOfBothOverloadsResolveWithoutAmbiguity() {
        EnumerableList<String> list = strings("b", "a");

        EnumerableList<String> oneCallback = list.applyWhen(true, l -> l.reverse());
        EnumerableList<String> withOtherwise =
                list.applyWhen(false, l -> l, l -> l.reverse());
        EnumerableList<String> unlessOne = list.applyUnless(false, l -> l.reverse());
        EnumerableList<String> unlessTwo =
                list.applyUnless(true, l -> l, l -> l.reverse());

        assertEquals(asList("a", "b"), oneCallback);
        assertEquals(asList("a", "b"), withOtherwise);
        assertEquals(asList("a", "b"), unlessOne);
        assertEquals(asList("a", "b"), unlessTwo);
    }
}
