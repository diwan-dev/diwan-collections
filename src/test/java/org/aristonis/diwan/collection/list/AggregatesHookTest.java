// --- about start ---
// desc: Tests that only mode() uses the newList and sameness hooks, and a hand-written list.
// --- about end ---
package org.aristonis.diwan.collection.list;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.counting;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.aristonis.diwan.collection.list.HookedListFixtures.HandWritten;
import org.aristonis.diwan.collection.list.HookedListFixtures.NullNewList;
import org.junit.jupiter.api.Test;

class AggregatesHookTest {

    private static final List<Integer> SOURCE = asList(1, 2, 2, 3);

    private static final class Plain<T> extends AbstractEnumerableList<T> {
        private final List<T> items;

        Plain(List<T> elements) {
            this.items = new ArrayList<>(elements);
        }

        @Override
        public T get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    /** Calls the fourteen declarations other than mode(), each with valid arguments. */
    private static void callEveryOtherDeclaration(EnumerableList<Integer> list) {
        list.sum(Integer::longValue);
        list.sumDouble(Integer::doubleValue);
        list.sumDecimal(v -> new BigDecimal(v), 2);
        list.sumDecimal(v -> new BigDecimal(v), 2, RoundingMode.HALF_UP);
        list.avg(Integer::doubleValue);
        list.median(Integer::doubleValue);
        list.min(v -> v);
        list.max(v -> v);
        list.mode(v -> v);
        list.percentage(v -> v > 1, 2);
        list.percentageDecimal(v -> v > 1, 2);
        list.percentageDecimal(v -> v > 1, 2, RoundingMode.HALF_UP);
        list.reduce(0, (carry, v) -> carry + v);
        list.every(v -> v > 0);
    }

    @Test
    void theFourteenOtherDeclarationsNeverCallTheHooks() {
        Counting<Integer> list = counting(1, 2, 2, 3);

        callEveryOtherDeclaration(list);

        assertEquals(0, list.newListCalls());
        assertEquals(0, list.samenessCalls());
    }

    @Test
    void theFourteenOtherDeclarationsNeverCallTheHooksOnAnEmptyList() {
        Counting<Integer> list = counting();

        callEveryOtherDeclaration(list);

        assertEquals(0, list.newListCalls());
        assertEquals(0, list.samenessCalls());
    }

    @Test
    void bothPercentageDecimalFormsCallNoHook() {
        Counting<Integer> list = counting(1, 2, 2, 3);

        list.percentageDecimal(v -> v > 1, 2);
        list.percentageDecimal(v -> v > 1, 2, RoundingMode.HALF_UP);

        assertEquals(0, list.newListCalls());
        assertEquals(0, list.samenessCalls());
    }

    @Test
    void modeWithAFunctionCallsNoHookAndReturnsAPlainList() {
        Counting<Integer> list = counting(1, 2, 2, 3);

        EnumerableList<Integer> result = list.mode(v -> v);

        assertEquals(asList(2), result);
        assertFalse(result instanceof Counting);
        assertEquals(0, list.newListCalls());
        assertEquals(0, list.samenessCalls());
    }

    @Test
    void modeCallsNewListOnceAndSamenessOncePerNonNullElement() {
        Counting<Integer> list = new Counting<>(asList(1, null, 2, 2, null, 3));

        list.mode();

        assertEquals(1, list.newListCalls());
        assertEquals(4, list.samenessCalls());
    }

    @Test
    void modeReturnsTheSubclassTypeAndNotTheReceiver() {
        Counting<Integer> list = counting(1, 2, 2, 3);

        EnumerableList<Integer> result = list.mode();

        assertInstanceOf(Counting.class, result);
        assertNotSame(list, result);
        assertEquals(asList(2), result);
        assertEquals(1, list.newListCalls());
        assertEquals(List.of(asList(2)), list.received());
    }

    @Test
    void modeCallsNewListOnceForAnEmptySource() {
        Counting<Integer> list = counting();

        EnumerableList<Integer> result = list.mode();

        assertInstanceOf(Counting.class, result);
        assertTrue(result.isEmpty());
        assertEquals(1, list.newListCalls());
        assertEquals(List.of(Collections.<Integer>emptyList()), list.received());
        assertEquals(0, list.samenessCalls());
    }

    @Test
    void modeCallsNewListOnceForAnAllNullSource() {
        Counting<Integer> list = new Counting<>(asList(null, null));

        EnumerableList<Integer> result = list.mode();

        assertTrue(result.isEmpty());
        assertEquals(1, list.newListCalls());
        assertEquals(0, list.samenessCalls());
    }

    @Test
    void modeOnAPlainSubclassReturnsAReadOnlyPlainList() {
        Plain<Integer> list = new Plain<>(SOURCE);

        EnumerableList<Integer> result = list.mode();

        assertEquals(asList(2), result);
        assertFalse(result instanceof Plain);
        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void modeOnAPlainSubclassUsesEqualsForGrouping() {
        Plain<Integer> list = new Plain<>(asList(1, 1, 2));

        assertEquals(asList(1), list.mode());
    }

    @Test
    void modeThrowsWhenNewListReturnsNull() {
        NullNewList<Integer> list = new NullNewList<>(SOURCE);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, list::mode);

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "mode", "argument", "newList"), error.context());
        assertEquals("diwan.collections.NULL_CALLBACK_RESULT: mode newList returned null",
                error.getMessage());
        assertEquals(1, list.newListCalls());
    }

    @Test
    void modeKeepsAnIntegerAndALongWithTheSameNumberApart() {
        EnumerableList<Object> list = EnumerableList.of(asList((Object) 1, 1L));

        assertEquals(asList((Object) 1, 1L), list.mode());
    }

    @Test
    void modeKeepsTheTextTenAndTheNumberTenApart() {
        EnumerableList<Object> list = EnumerableList.of(asList((Object) "10", 10));

        assertEquals(asList((Object) "10", 10), list.mode());
    }

    @Test
    void modeGroupsBySamenessAndReturnsTheFirstSeenElement() {
        Counting<String> list = new Counting<>(asList("A", "a", "b"),
                k -> ((String) k).toLowerCase());

        EnumerableList<String> result = list.mode();

        assertEquals(asList("A"), result);
        assertEquals(3, list.samenessCalls());
    }

    @Test
    void modeGroupsAnElementWithANullSamenessByEquals() {
        Counting<String> list = new Counting<>(asList("a", "A", "A"),
                k -> "A".equals(k) ? null : ((String) k).toLowerCase());

        EnumerableList<String> result = list.mode();

        assertEquals(asList("A"), result);
        assertEquals(3, list.samenessCalls());
    }

    @Test
    void modeGroupsEveryElementByEqualsWhenSamenessIsAlwaysNull() {
        Counting<String> list = new Counting<>(asList("x", "y", "y"), k -> null);

        assertEquals(asList("y"), list.mode());
    }

    @Test
    void everyDeclarationRunsOnAHandWrittenList() {
        HandWritten<Integer> list = new HandWritten<>(SOURCE);

        assertEquals(8L, list.sum(Integer::longValue));
        assertEquals(8.0, list.sumDouble(Integer::doubleValue));
        assertEquals(new BigDecimal("8.00"), list.sumDecimal(v -> new BigDecimal(v), 2));
        assertEquals(new BigDecimal("8.00"),
                list.sumDecimal(v -> new BigDecimal(v), 2, RoundingMode.DOWN));
        assertEquals(OptionalDouble.of(2.0), list.avg(Integer::doubleValue));
        assertEquals(OptionalDouble.of(2.0), list.median(Integer::doubleValue));
        assertEquals(Optional.of(1), list.min(v -> v));
        assertEquals(Optional.of(3), list.max(v -> v));
        assertEquals(asList(2), list.mode());
        assertEquals(asList(2), list.mode(v -> v));
        assertEquals(OptionalDouble.of(75.0), list.percentage(v -> v > 1, 2));
        assertEquals(0, new BigDecimal("75").compareTo(
                list.percentageDecimal(v -> v > 1, 2).get()));
        assertEquals(0, new BigDecimal("75").compareTo(
                list.percentageDecimal(v -> v > 1, 2, RoundingMode.DOWN).get()));
        assertEquals(8, list.reduce(0, (carry, v) -> carry + v));
        assertTrue(list.every(v -> v > 0));
    }

    @Test
    void modeOnAHandWrittenListReturnsAPlainReadOnlyList() {
        HandWritten<Integer> list = new HandWritten<>(SOURCE);

        EnumerableList<Integer> result = list.mode();

        assertEquals(asList(2), result);
        assertFalse(result instanceof HandWritten);
        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }
}
