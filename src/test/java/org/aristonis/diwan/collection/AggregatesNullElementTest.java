// --- about start ---
// desc: Tests null elements and callback exceptions in the aggregate members: null
//       elements reach the callbacks, a null key is skipped, mode() skips null
//       elements, and a callback exception reaches the caller unchanged.
// outline: null element through sum, every and reduce, avg unboxing, callback call
//          counts, min and max null keys, mode null elements, sumDouble unboxing,
//          callback exception pass-through for each callback member
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class AggregatesNullElementTest {

    private static final int FAILING_ELEMENT = 2;
    private static final int SCALE = 2;

    private static EnumerableList<Integer> withNullElement() {
        return EnumerableList.of(asList(1, null, 3));
    }

    private static void throwIfFailing(Integer value, RuntimeException marker) {
        if (value == FAILING_ELEMENT) {
            throw marker;
        }
    }

    @Test
    void avgThrowsNullPointerExceptionWhenNullElementIsUnboxed() {
        EnumerableList<Integer> list = withNullElement();

        assertThrows(NullPointerException.class, () -> list.avg(x -> x));
    }

    @Test
    void sumPassesNullElementToCallbackAsZero() {
        EnumerableList<Integer> list = withNullElement();

        long total = list.sum(x -> x == null ? 0 : x);

        assertEquals(4L, total);
    }

    @Test
    void everyPassesNullElementToCallback() {
        EnumerableList<Integer> list = withNullElement();

        boolean allPass = list.every(x -> x == null || x > 0);

        assertTrue(allPass);
    }

    @Test
    void reduceKeepsCarryWhenCallbackSeesNullElement() {
        EnumerableList<Integer> list = withNullElement();

        Integer total = list.reduce(0, (c, x) -> x == null ? c : c + x);

        assertEquals(Integer.valueOf(4), total);
    }

    @Test
    void sumCallsCallbackOncePerElementIncludingNullElement() {
        EnumerableList<Integer> list = withNullElement();
        AtomicInteger calls = new AtomicInteger();

        list.sum(x -> {
            calls.incrementAndGet();
            return x == null ? 0 : x;
        });

        assertEquals(3, calls.get());
    }

    @Test
    void sumDoubleThrowsNullPointerExceptionWhenNullElementIsUnboxed() {
        EnumerableList<Integer> list = withNullElement();

        assertThrows(NullPointerException.class, () -> list.sumDouble(x -> x));
    }

    @Test
    void minSkipsNullKeyWhenChoosingResult() {
        EnumerableList<String> list = strings("b", null, "a");

        Optional<String> least = list.min(s -> s);

        assertEquals(Optional.of("a"), least);
    }

    @Test
    void minCallsKeyOncePerElementIncludingNullKey() {
        EnumerableList<String> list = strings("b", null, "a");
        AtomicInteger calls = new AtomicInteger();

        list.min(s -> {
            calls.incrementAndGet();
            return s;
        });

        assertEquals(3, calls.get());
    }

    @Test
    void maxSkipsNullKeyWhenChoosingResult() {
        EnumerableList<String> list = strings("b", null, "a");

        Optional<String> greatest = list.max(s -> s);

        assertEquals(Optional.of("b"), greatest);
    }

    @Test
    void maxCallsKeyOncePerElementIncludingNullKey() {
        EnumerableList<String> list = strings("b", null, "a");
        AtomicInteger calls = new AtomicInteger();

        list.max(s -> {
            calls.incrementAndGet();
            return s;
        });

        assertEquals(3, calls.get());
    }

    @Test
    void modeSkipsNullElements() {
        EnumerableList<String> list = strings("a", null, "a", null);

        EnumerableList<String> modes = list.mode();

        assertEquals(asList("a"), modes);
    }

    @Test
    void sumPassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.sum(x -> {
                throwIfFailing(x, marker);
                return x;
            }));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void sumDoublePassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.sumDouble(x -> {
                throwIfFailing(x, marker);
                return x;
            }));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void sumDecimalPassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.sumDecimal(x -> {
                throwIfFailing(x, marker);
                return BigDecimal.valueOf(x.intValue());
            }, SCALE));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void avgPassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.avg(x -> {
                throwIfFailing(x, marker);
                return x;
            }));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void medianPassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.median(x -> {
                throwIfFailing(x, marker);
                return x;
            }));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void minPassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.min(x -> {
                throwIfFailing(x, marker);
                return x;
            }));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void maxPassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.max(x -> {
                throwIfFailing(x, marker);
                return x;
            }));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void modePassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.mode(x -> {
                throwIfFailing(x, marker);
                return x;
            }));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void percentagePassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.percentage(x -> {
                throwIfFailing(x, marker);
                return true;
            }, SCALE));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void percentageDecimalPassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.percentageDecimal(x -> {
                throwIfFailing(x, marker);
                return true;
            }, SCALE));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void reducePassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.reduce(0, (c, x) -> {
                throwIfFailing(x, marker);
                return c + x;
            }));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void everyPassesCallbackExceptionUnchanged() {
        RuntimeException marker = new RuntimeException("marker");
        EnumerableList<Integer> list = ints(1, 2, 3);

        RuntimeException thrown = assertThrows(RuntimeException.class,
            () -> list.every(x -> {
                throwIfFailing(x, marker);
                return true;
            }));

        assertSame(marker, thrown);
        assertEquals(asList(1, 2, 3), list);
    }
}
