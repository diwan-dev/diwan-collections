// --- about start ---
// desc: Tests applyWhenEmpty(callback) and applyWhenEmpty(callback, otherwise).
// outline: one callback, two callbacks, null checks, null results, parity, hooks
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.UnaryOperator;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.junit.jupiter.api.Test;

class EnumerableListApplyWhenEmptyTest {

    private static final UnaryOperator<EnumerableList<String>> NULL_OPERATOR = null;

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(new ArrayList<>(asList(items)));
    }

    private static UnaryOperator<EnumerableList<String>> counting(
            AtomicInteger calls, UnaryOperator<EnumerableList<String>> body) {
        return list -> {
            calls.incrementAndGet();
            return body.apply(list);
        };
    }

    private static <T> void assertReadOnly(EnumerableList<T> list, T element) {
        assertThrows(UnsupportedOperationException.class, () -> list.add(element));
        assertThrows(UnsupportedOperationException.class, () -> list.remove(0));
        assertThrows(UnsupportedOperationException.class, list::clear);
    }

    // One callback

    @Test
    void applyWhenEmptyOnANonEmptyListSkipsTheCallbackAndReturnsTheReceiver() {
        EnumerableList<String> list = strings("michael", "tom");
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<String> result =
                list.applyWhenEmpty(counting(calls, l -> l.concat(asList("adam"))));

        assertEquals(0, calls.get());
        assertSame(list, result);
        assertEquals(asList("michael", "tom"), result);
    }

    @Test
    void applyWhenEmptyOnAnEmptyListRunsTheCallbackOnceWithTheReceiver() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();
        List<EnumerableList<String>> received = new ArrayList<>();

        EnumerableList<String> result = list.applyWhenEmpty(counting(calls, l -> {
            received.add(l);
            return l.concat(asList("adam"));
        }));

        assertEquals(1, calls.get());
        assertSame(list, received.get(0));
        assertEquals(asList("adam"), result);
        assertReadOnly(result, "x");
    }

    @Test
    void applyWhenEmptyReturnsTheCallbackObjectAsReturned() {
        EnumerableList<String> list = strings();
        EnumerableList<String> sentinel = strings("x", "y");

        EnumerableList<String> result = list.applyWhenEmpty(l -> sentinel);

        assertSame(sentinel, result);
    }

    @Test
    void applyWhenEmptyLeavesTheReceiverUnchangedWhenTheCallbackBuildsANewList() {
        EnumerableList<String> list = strings();

        list.applyWhenEmpty(l -> l.concat(asList("a", "b")));

        assertEquals(new ArrayList<String>(), new ArrayList<>(list));
    }

    // Two callbacks

    @Test
    void applyWhenEmptyWithOtherwiseRunsOtherwiseForANonEmptyList() {
        EnumerableList<String> list = strings("michael", "tom");
        AtomicInteger callbackCalls = new AtomicInteger();
        AtomicInteger otherwiseCalls = new AtomicInteger();

        EnumerableList<String> result = list.applyWhenEmpty(
                counting(callbackCalls, l -> l.concat(asList("adam"))),
                counting(otherwiseCalls, l -> l.concat(asList("taylor"))));

        assertEquals(0, callbackCalls.get());
        assertEquals(1, otherwiseCalls.get());
        assertEquals(asList("michael", "tom", "taylor"), result);
    }

    @Test
    void applyWhenEmptyWithOtherwiseRunsTheCallbackForAnEmptyList() {
        EnumerableList<String> list = strings();
        AtomicInteger callbackCalls = new AtomicInteger();
        AtomicInteger otherwiseCalls = new AtomicInteger();

        EnumerableList<String> result = list.applyWhenEmpty(
                counting(callbackCalls, l -> l.concat(asList("adam"))),
                counting(otherwiseCalls, l -> l.concat(asList("taylor"))));

        assertEquals(1, callbackCalls.get());
        assertEquals(0, otherwiseCalls.get());
        assertEquals(asList("adam"), result);
    }

    @Test
    void applyWhenEmptyWithIdentityAndConcatActsOnANonEmptyListOnly() {
        EnumerableList<String> full = strings("michael", "tom");
        EnumerableList<String> empty = strings();

        EnumerableList<String> fullResult =
                full.applyWhenEmpty(l -> l, l -> l.concat(asList("adam")));
        EnumerableList<String> emptyResult =
                empty.applyWhenEmpty(l -> l, l -> l.concat(asList("adam")));

        assertEquals(asList("michael", "tom", "adam"), fullResult);
        assertEquals(new ArrayList<String>(), new ArrayList<>(emptyResult));
    }

    // Null arguments are checked before the condition

    @Test
    void applyWhenEmptyWithANullCallbackThrowsOnEmptyAndNonEmptyLists() {
        for (EnumerableList<String> list : asList(strings(), strings("a"))) {
            NullPointerException one = assertThrows(NullPointerException.class,
                    () -> list.applyWhenEmpty(NULL_OPERATOR));
            NullPointerException two = assertThrows(NullPointerException.class,
                    () -> list.applyWhenEmpty(NULL_OPERATOR, l -> l));

            assertEquals("callback", one.getMessage());
            assertEquals("callback", two.getMessage());
        }
    }

    @Test
    void applyWhenEmptyWithANullOtherwiseThrowsAndRunsNoCallback() {
        for (EnumerableList<String> list : asList(strings(), strings("a"))) {
            AtomicInteger calls = new AtomicInteger();

            NullPointerException error = assertThrows(NullPointerException.class,
                    () -> list.applyWhenEmpty(counting(calls, l -> l), NULL_OPERATOR));

            assertEquals("otherwise", error.getMessage());
            assertEquals(0, calls.get());
        }
    }

    // Null results

    @Test
    void applyWhenEmptyCallbackReturningNullNamesTheMemberAndTheCallback() {
        EnumerableList<String> list = strings();

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.applyWhenEmpty(l -> null));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "applyWhenEmpty", "argument", "callback"),
                error.context());
    }

    @Test
    void applyWhenEmptyWithOtherwiseNullResultOnAnEmptyListNamesTheCallback() {
        EnumerableList<String> list = strings();

        DiwanCollectionsNullCallbackResultException error =
                assertThrows(DiwanCollectionsNullCallbackResultException.class,
                        () -> list.applyWhenEmpty(l -> null, l -> l));

        assertEquals(Map.of("member", "applyWhenEmpty", "argument", "callback"),
                error.context());
    }

    @Test
    void applyWhenEmptyOtherwiseReturningNullNamesTheOtherwiseArgument() {
        EnumerableList<String> list = strings("a");

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.applyWhenEmpty(l -> l, l -> null));

        assertEquals(Map.of("member", "applyWhenEmpty", "argument", "otherwise"),
                error.context());
    }

    @Test
    void applyWhenEmptyNullReturningOtherwiseNeverRunsForAnEmptyList() {
        EnumerableList<String> list = strings();

        EnumerableList<String> result = list.applyWhenEmpty(l -> l.concat(asList("a")), l -> null);

        assertEquals(asList("a"), result);
    }

    @Test
    void applyWhenEmptyNullReturningCallbackNeverRunsForANonEmptyList() {
        EnumerableList<String> list = strings("a");

        EnumerableList<String> one = list.applyWhenEmpty(l -> null);
        EnumerableList<String> two = list.applyWhenEmpty(l -> null, l -> l);

        assertSame(list, one);
        assertSame(list, two);
    }

    @Test
    void applyWhenNullResultStillNamesApplyWhen() {
        EnumerableList<String> list = strings("a");

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.applyWhen(true, l -> null));

        assertEquals("applyWhen", error.context().get("member"));
    }

    // A throwing callback

    @Test
    void applyWhenEmptyRethrowsTheSameInstanceAndLeavesTheReceiverUnchanged() {
        EnumerableList<String> list = strings();
        IllegalStateException failure = new IllegalStateException("boom");

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> list.applyWhenEmpty(l -> {
                    throw failure;
                }));

        assertSame(failure, thrown);
        assertEquals(new ArrayList<String>(), new ArrayList<>(list));
    }

    // Parity with applyWhen(isEmpty())

    @Test
    void applyWhenEmptyAgreesWithApplyWhenOnIsEmpty() {
        List<EnumerableList<String>> receivers = asList(
                strings(), strings("a", "b"), strings((String) null));

        for (EnumerableList<String> list : receivers) {
            UnaryOperator<EnumerableList<String>> add = l -> l.concat(asList("z"));
            UnaryOperator<EnumerableList<String>> drop = l -> l.take(0);

            assertEquals(new ArrayList<>(list.applyWhen(list.isEmpty(), add)),
                    new ArrayList<>(list.applyWhenEmpty(add)));
            assertEquals(new ArrayList<>(list.applyWhen(list.isEmpty(), add, drop)),
                    new ArrayList<>(list.applyWhenEmpty(add, drop)));
        }
    }

    @Test
    void applyWhenEmptyTreatsFalsyElementsAsNonEmptyList() {
        List<EnumerableList<Object>> receivers = asList(
                EnumerableList.of(asList((Object) 0)),
                EnumerableList.of(asList((Object) "")),
                EnumerableList.of(asList((Object) false)),
                EnumerableList.of(asList((Object) new ArrayList<String>())),
                EnumerableList.of(asList((Object) null)));

        for (EnumerableList<Object> list : receivers) {
            AtomicInteger calls = new AtomicInteger();

            EnumerableList<Object> result = list.applyWhenEmpty(l -> {
                calls.incrementAndGet();
                return l;
            });

            assertEquals(0, calls.get());
            assertSame(list, result);
        }
    }

    // Hooks

    @Test
    void applyWhenEmptyNeverCallsNewListAndReturnsTheCallbackResultAsReturned() {
        Counting<String> receiver = new Counting<>(new ArrayList<String>());
        EnumerableList<String> sentinel = strings("x");

        EnumerableList<String> result = receiver.applyWhenEmpty(l -> sentinel);

        assertSame(sentinel, result);
        assertEquals(0, receiver.newListCalls());
        assertNotSame(receiver, result);
        assertTrue(receiver.isEmpty());
    }
}
