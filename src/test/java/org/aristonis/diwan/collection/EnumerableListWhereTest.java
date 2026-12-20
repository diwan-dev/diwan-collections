// --- about start ---
// desc: Tests that where keeps the elements whose key equals a value and nothing else.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class EnumerableListWhereTest {

    private enum Color { RED, GREEN }

    private record Row(Object v) {}

    private static EnumerableList<Row> rows(Object... values) {
        List<Row> rows = new ArrayList<>();
        for (Object value : values) {
            rows.add(new Row(value));
        }
        return EnumerableList.of(rows);
    }

    private static void assertSameItems(List<Row> expected, EnumerableList<Row> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertSame(expected.get(i), actual.get(i));
        }
    }

    // same type only

    @Test
    void whereKeepsOnlyTheRowsOfTheSameTypeAndValue() {
        EnumerableList<Row> source = rows(1, 2, 3, "3", 4);

        EnumerableList<Row> integer = source.where(Row::v, 3);
        EnumerableList<Row> text = source.where(Row::v, "3");
        EnumerableList<Row> none = source.where(Row::v, 5);

        assertEquals(1, integer.size());
        assertSame(source.get(2), integer.get(0));
        assertEquals(1, text.size());
        assertSame(source.get(3), text.get(0));
        assertTrue(none.isEmpty());
    }

    @Test
    void whereNeverMatchesAcrossNumberTypesEnumsOrText() {
        EnumerableList<Row> source = rows(5, 5L, 1, 1.0, Color.RED, "RED", "3");

        assertEquals(1, source.where(Row::v, 5).size());
        assertSame(source.get(0), source.where(Row::v, 5).get(0));
        assertEquals(1, source.where(Row::v, 5L).size());
        assertSame(source.get(1), source.where(Row::v, 5L).get(0));
        assertEquals(1, source.where(Row::v, 1).size());
        assertSame(source.get(2), source.where(Row::v, 1).get(0));
        assertEquals(1, source.where(Row::v, 1.0).size());
        assertSame(source.get(3), source.where(Row::v, 1.0).get(0));
        assertEquals(1, source.where(Row::v, Color.RED).size());
        assertSame(source.get(4), source.where(Row::v, Color.RED).get(0));
        assertEquals(1, source.where(Row::v, "RED").size());
        assertSame(source.get(5), source.where(Row::v, "RED").get(0));
        assertTrue(source.where(Row::v, Color.GREEN).isEmpty());
        assertTrue(source.where(Row::v, 3).isEmpty());
        assertTrue(source.where(Row::v, Color.RED.ordinal()).isEmpty());
        assertTrue(source.where(Row::v, Color.RED.name().toLowerCase()).isEmpty());
    }

    // null

    @Test
    void whereWithNullValueKeepsOnlyTheNullKeyRows() {
        EnumerableList<Row> source = rows(0, "", false, asList(), "null", null, 1);

        EnumerableList<Row> result = source.where(Row::v, null);

        assertEquals(1, result.size());
        assertSame(source.get(5), result.get(0));
    }

    @Test
    void whereWithNullValueOnNonNullKeysIsEmpty() {
        assertTrue(rows(1, 2, "a").where(Row::v, null).isEmpty());
    }

    @Test
    void whereWithZeroNeverMatchesFalseEmptyTextNullOrLong() {
        EnumerableList<Row> source = rows(false, "", null, 0L, 0);

        EnumerableList<Row> result = source.where(Row::v, 0);

        assertEquals(1, result.size());
        assertSame(source.get(4), result.get(0));
    }

    // equals rules

    @Test
    void whereFollowsEqualsForZeroNaNAndDecimalScale() {
        EnumerableList<Row> source = rows(0.0, -0.0, Double.NaN, new BigDecimal("1.0"),
                new BigDecimal("1.00"));

        assertSame(source.get(0), source.where(Row::v, 0.0).get(0));
        assertEquals(1, source.where(Row::v, 0.0).size());
        assertSame(source.get(1), source.where(Row::v, -0.0).get(0));
        assertEquals(1, source.where(Row::v, -0.0).size());
        assertSame(source.get(2), source.where(Row::v, Double.NaN).get(0));
        assertSame(source.get(3), source.where(Row::v, new BigDecimal("1.0")).get(0));
        assertEquals(1, source.where(Row::v, new BigDecimal("1.0")).size());
        assertSame(source.get(4), source.where(Row::v, new BigDecimal("1.00")).get(0));
    }

    // result shape

    @Test
    void whereKeepsTheSameInstancesInSourceOrderAndLeavesTheSourceUnchanged() {
        Row first = new Row(new String("a"));
        Row second = new Row("b");
        Row third = new Row(new String("a"));
        EnumerableList<Row> source = EnumerableList.of(asList(first, second, third));

        EnumerableList<Row> result = source.where(Row::v, "a");

        assertSameItems(asList(first, third), result);
        assertEquals(asList(first, second, third), source);
        LazyFixtures.assertReadOnly(result);
    }

    @Test
    void whereOnAnEmptyListIsEmpty() {
        EnumerableList<Row> source = EnumerableList.of(asList());

        assertTrue(source.where(Row::v, 1).isEmpty());
        assertTrue(source.where(Row::v, null).isEmpty());
    }

    @Test
    void whereRethrowsTheSameKeyFailureAndLeavesTheSourceUnchanged() {
        EnumerableList<Row> source = rows(1, 2);
        IllegalStateException failure = new IllegalStateException("key");

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> source.where(row -> {
                    throw failure;
                }, 1));

        assertSame(failure, thrown);
        assertEquals(2, source.size());
    }

    // null items and null keys

    @Test
    void whereHandsANullItemToTheKeyFunction() {
        EnumerableList<Row> source = EnumerableList.of(asList(new Row(1), null, new Row(2)));

        EnumerableList<Row> keptNull = source.where(row -> row == null ? "none" : row.v(), "none");
        EnumerableList<Row> droppedNull = source.where(row -> row == null ? "none" : row.v(), 1);

        assertEquals(asList((Row) null), keptNull);
        assertEquals(1, droppedNull.size());
        assertSame(source.get(0), droppedNull.get(0));
    }

    @Test
    void whereWithAKeyThatIsAlwaysNullMatchesOnlyANullValue() {
        EnumerableList<Row> source = rows(1, 2);

        assertEquals(source, source.where(row -> null, null));
        assertTrue(source.where(row -> null, 1).isEmpty());
    }

    // null key function

    @Test
    void whereWithNullKeyThrowsNamedNullPointerExceptionOnFullAndEmptyLists() {
        for (EnumerableList<Row> source : asList(rows(1, 2), rows())) {
            NullPointerException e = assertThrows(NullPointerException.class,
                    () -> source.where(null, 1));

            assertEquals("key", e.getMessage());
        }
    }

    @Test
    void whereWithNullValueDoesNotThrow() {
        assertDoesNotThrow(() -> rows(1).where(Row::v, null));
    }

    @Test
    void whereCallsTheKeyFunctionOncePerElement() {
        AtomicInteger calls = new AtomicInteger();

        rows(1, 2, 3).where(row -> {
            calls.incrementAndGet();
            return row.v();
        }, 2);

        assertEquals(3, calls.get());
    }
}
