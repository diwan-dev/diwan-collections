// --- about start ---
// desc: Tests each, eachWhile, tap and pipe.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.junit.jupiter.api.Test;

class EnumerableListLoopTest {

    private static final class ArrayBacked extends AbstractEnumerableList<String> {
        private final String[] items;

        ArrayBacked(String... items) {
            this.items = items;
        }

        @Override
        public String get(int index) {
            return items[index];
        }

        @Override
        public int size() {
            return items.length;
        }
    }

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static EnumerableList<Integer> numbers(Integer... items) {
        return EnumerableList.of(asList(items));
    }

    // each

    @Test
    void eachVisitsElementsInOrderAndReturnsReceiver() {
        EnumerableList<Integer> list = numbers(1, 2, 3);
        List<Integer> collected = new ArrayList<>();

        EnumerableList<Integer> result = list.each(collected::add);

        assertEquals(asList(1, 2, 3), collected);
        assertSame(list, result);
    }

    @Test
    void eachPropagatesActionExceptionAndStopsVisiting() {
        EnumerableList<Integer> list = numbers(1, 2, 3);
        List<Integer> seen = new ArrayList<>();

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> list.each(x -> {
            seen.add(x);
            if (x == 2) {
                throw new IllegalStateException("boom");
            }
        }));

        assertEquals("boom", e.getMessage());
        assertEquals(asList(1, 2), seen);
    }

    @Test
    void eachOnEmptyListNeverCallsActionAndReturnsReceiver() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<String> result = list.each(s -> calls.incrementAndGet());

        assertEquals(0, calls.get());
        assertSame(list, result);
    }

    @Test
    void eachPassesNullElement() {
        EnumerableList<String> list = strings("a", (String) null);
        List<String> collected = new ArrayList<>();

        list.each(collected::add);

        assertEquals(asList("a", null), collected);
    }

    @Test
    void eachRejectsNullAction() {
        EnumerableList<String> list = strings("a");
        Consumer<String> action = null;

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.each(action));

        assertEquals("action", e.getMessage());
    }

    // eachWhile

    @Test
    void eachWhileStopsAfterFirstFalseAndReturnsReceiver() {
        EnumerableList<Integer> list = numbers(1, 2, 3, 4);
        List<Integer> seen = new ArrayList<>();

        EnumerableList<Integer> result = list.eachWhile(x -> {
            seen.add(x);
            return x < 3;
        });

        assertEquals(asList(1, 2, 3), seen);
        assertSame(list, result);
    }

    @Test
    void eachWhileVisitsAllElementsWhenPredicateAlwaysTrue() {
        EnumerableList<Integer> list = numbers(1, 2, 3);
        List<Integer> seen = new ArrayList<>();

        list.eachWhile(x -> {
            seen.add(x);
            return true;
        });

        assertEquals(asList(1, 2, 3), seen);
    }

    @Test
    void eachWhileOnEmptyListNeverCallsPredicateAndReturnsReceiver() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();

        EnumerableList<String> result = list.eachWhile(s -> {
            calls.incrementAndGet();
            return true;
        });

        assertEquals(0, calls.get());
        assertSame(list, result);
    }

    @Test
    void eachWhileVisitsExactlyOneElementWhenFirstCallReturnsFalse() {
        EnumerableList<Integer> list = numbers(1, 2, 3);
        AtomicInteger calls = new AtomicInteger();

        list.eachWhile(x -> {
            calls.incrementAndGet();
            return false;
        });

        assertEquals(1, calls.get());
    }

    @Test
    void eachWhileRejectsNullPredicate() {
        EnumerableList<String> list = strings("a");
        Predicate<String> test = null;

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.eachWhile(test));

        assertEquals("test", e.getMessage());
    }

    // tap

    @Test
    void tapHandsReceiverToActionAndReturnsIt() {
        EnumerableList<String> list = strings("a", "b");
        AtomicReference<EnumerableList<String>> captured = new AtomicReference<>();

        EnumerableList<String> result = list.tap(captured::set);

        assertSame(list, captured.get());
        assertSame(list, result);
    }

    @Test
    void tapActionDerivingAnotherListLeavesReceiverUnchanged() {
        EnumerableList<String> list = strings("a", "b", "c");

        EnumerableList<String> result = list.tap(l -> l.filter(s -> s.equals("a")));

        assertSame(list, result);
        assertEquals(strings("a", "b", "c"), list);
    }

    @Test
    void tapHandsCustomSubtypeInstanceToActionUnchanged() {
        ArrayBacked custom = new ArrayBacked("x", "y");
        AtomicReference<EnumerableList<String>> captured = new AtomicReference<>();

        EnumerableList<String> result = custom.tap(captured::set);

        assertSame(custom, captured.get());
        assertSame(custom, result);
    }

    @Test
    void tapOnEmptyListStillCallsActionOnce() {
        EnumerableList<String> list = strings();
        AtomicInteger calls = new AtomicInteger();

        list.tap(l -> calls.incrementAndGet());

        assertEquals(1, calls.get());
    }

    @Test
    void tapReturnsReceiverWhenActionDoesNothing() {
        EnumerableList<String> list = strings("a");

        EnumerableList<String> result = list.tap(l -> { });

        assertSame(list, result);
    }

    @Test
    void tapRejectsNullAction() {
        EnumerableList<String> list = strings("a");
        Consumer<EnumerableList<String>> action = null;

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.tap(action));

        assertEquals("action", e.getMessage());
    }

    // pipe

    @Test
    void pipeReturnsCallbackResultWithItsType() {
        EnumerableList<Integer> list = numbers(1, 2, 3);

        Integer sum = list.pipe(l -> {
            int total = 0;
            for (Integer x : l) {
                total += x;
            }
            return total;
        });

        assertEquals(Integer.valueOf(6), sum);
    }

    @Test
    void pipeCanReturnTheReceiverItself() {
        EnumerableList<String> list = strings("a", "b");

        EnumerableList<String> result = list.pipe(l -> l);

        assertSame(list, result);
    }

    @Test
    void pipeReturnsNullWhenCallbackReturnsNull() {
        EnumerableList<String> list = strings("a");

        Object result = list.pipe(l -> null);

        assertNull(result);
    }

    @Test
    void pipeResultIsAssignableToCallbackReturnType() {
        EnumerableList<String> list = strings("a");

        String result = list.pipe(l -> "x");

        assertEquals("x", result);
    }

    @Test
    void pipeHandsEmptyReceiverToCallback() {
        EnumerableList<String> list = strings();

        EnumerableList<String> seen = list.pipe(l -> l);

        assertSame(list, seen);
        assertEquals(0, seen.size());
    }

    @Test
    void pipeRejectsNullCallback() {
        EnumerableList<String> list = strings("a");
        Function<EnumerableList<String>, String> callback = null;

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.pipe(callback));

        assertEquals("callback", e.getMessage());
    }
}
