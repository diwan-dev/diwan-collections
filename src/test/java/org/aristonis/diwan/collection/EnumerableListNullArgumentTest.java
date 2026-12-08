package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class EnumerableListNullArgumentTest {

    private record NullCase(String member, String parameter, Consumer<EnumerableList<String>> call) {}

    private static final Function<String, String> NULL_KEY = null;
    private static final Function<String, CharSequence> NULL_TEXT = null;
    private static final Comparator<String> NULL_ORDER = null;
    private static final Predicate<String> NULL_TEST = null;
    private static final Iterable<String> NULL_OTHERS = null;
    private static final CharSequence NULL_GLUE = null;
    private static final SortDirection NULL_DIRECTION = null;

    private static final List<NullCase> CASES = asList(
            new NullCase("sortBy(key)", "key", list -> list.sortBy(NULL_KEY)),
            new NullCase("sortBy(key, direction)", "direction", list -> list.sortBy(s -> s, NULL_DIRECTION)),
            new NullCase("sortBy(null, direction)", "key", list -> list.sortBy(NULL_KEY, SortDirection.ASC)),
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

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static void assertEveryCaseThrowsNamedParameter(EnumerableList<String> receiver) {
        for (NullCase c : CASES) {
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
    void sortByWithNullKeyAndNullDirectionThrowsNamingKeyFirst() {
        EnumerableList<String> list = strings("b", "a");

        NullPointerException e = assertThrows(
                NullPointerException.class, () -> list.sortBy(NULL_KEY, NULL_DIRECTION));

        assertEquals("key", e.getMessage());
    }

    @Test
    void sortByWithNullDirectionNeverCallsTheKeyFunction() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<String> list = strings("b", "a");

        assertThrows(NullPointerException.class, () -> list.sortBy(s -> {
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
}
