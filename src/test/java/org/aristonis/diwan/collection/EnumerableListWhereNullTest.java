// --- about start ---
// desc: Tests that whereNull, whereNotNull and whereNotNull(key) split a list by null keys and
//   null items without losing or repeating an element.
// outline: whereNull, whereNotNull, complement, null key function, overload pick
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class EnumerableListWhereNullTest {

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

    private static void assertKeepsSourceOrder(List<Row> source, List<Row> part) {
        int previous = -1;
        for (Row item : part) {
            int index = -1;
            for (int i = 0; i < source.size(); i++) {
                if (source.get(i) == item) {
                    index = i;
                    break;
                }
            }
            assertTrue(index > previous, "item is out of source order");
            previous = index;
        }
    }

    private static void assertExactComplements(EnumerableList<Row> source) {
        EnumerableList<Row> nulls = source.whereNull(Row::v);
        EnumerableList<Row> others = source.whereNotNull(Row::v);

        assertEquals(source.size(), nulls.size() + others.size());
        for (Row row : source) {
            List<Row> half = row.v() == null ? nulls : others;
            assertTrue(half.stream().anyMatch(item -> item == row));
            assertTrue((row.v() == null ? others : nulls).stream().noneMatch(item -> item == row));
        }
        assertKeepsSourceOrder(source, nulls);
        assertKeepsSourceOrder(source, others);
    }

    @Test
    void whereNullKeepsOnlyTheNullKeyRowAndWhereNotNullKeepsTheOtherSeven() {
        Row nullRow = new Row(null);
        Row zero = new Row(0);
        Row empty = new Row("");
        Row no = new Row(false);
        Row emptyList = new Row(asList());
        Row text = new Row("null");
        Row zeroText = new Row("0");
        Row one = new Row(1);
        EnumerableList<Row> source = EnumerableList.of(
                asList(nullRow, zero, empty, no, emptyList, text, zeroText, one));

        EnumerableList<Row> nulls = source.whereNull(Row::v);
        EnumerableList<Row> others = source.whereNotNull(Row::v);

        assertSameItems(asList(nullRow), nulls);
        assertSameItems(asList(zero, empty, no, emptyList, text, zeroText, one), others);
        LazyFixtures.assertReadOnly(others);
        assertExactComplements(source);
    }

    @Test
    void whereNullAndWhereNotNullKeySplitAnAllNullAndANoNullColumn() {
        EnumerableList<Row> allNull = rows(null, null);
        EnumerableList<Row> noNull = rows(1, "a");

        assertSameItems(allNull, allNull.whereNull(Row::v));
        assertTrue(allNull.whereNotNull(Row::v).isEmpty());
        assertTrue(noNull.whereNull(Row::v).isEmpty());
        assertSameItems(noNull, noNull.whereNotNull(Row::v));
        assertExactComplements(allNull);
        assertExactComplements(noNull);
    }

    @Test
    void whereNullAndWhereNotNullKeyOnAnEmptyListAreEmpty() {
        EnumerableList<Row> source = rows();

        assertTrue(source.whereNull(Row::v).isEmpty());
        assertTrue(source.whereNotNull(Row::v).isEmpty());
        assertTrue(source.whereNotNull().isEmpty());
    }


    @Test
    void whereNotNullDropsOnlyNullItemsInFirstMiddleAndLastPosition() {
        Row zero = new Row(0);
        Row empty = new Row("");
        Row no = new Row(false);
        Row emptyList = new Row(asList());
        Row text = new Row("null");
        EnumerableList<Row> source = EnumerableList.of(
                asList(null, zero, empty, null, no, emptyList, text, null));

        EnumerableList<Row> result = source.whereNotNull();

        assertSameItems(asList(zero, empty, no, emptyList, text), result);
        LazyFixtures.assertReadOnly(result);
    }

    @Test
    void whereNotNullOnAllNullGivesEmptyAndOnNoNullGivesEqualContentInANewList() {
        EnumerableList<Row> noNull = rows(1, 2);

        EnumerableList<Row> result = noNull.whereNotNull();

        assertTrue(EnumerableList.of(asList((Row) null, null)).whereNotNull().isEmpty());
        assertEquals(noNull, result);
        assertTrue(result != noNull);
        LazyFixtures.assertReadOnly(result);
    }


    @Test
    void whereNotNullKeepsTheFirstFiveObjectsAsTheSameInstancesAndDropsTheNull() {
        List<Object> items = asList(0, "", false, new ArrayList<>(), "null", null);
        EnumerableList<Object> source = EnumerableList.of(items);

        EnumerableList<Object> result = source.whereNotNull();

        assertEquals(5, result.size());
        for (int i = 0; i < 5; i++) {
            assertSame(items.get(i), result.get(i));
        }
        LazyFixtures.assertReadOnly(result);
    }

    @Test
    void whereNullWithANullSafeKeyMatchesANullItem() {
        Row one = new Row(1);
        EnumerableList<Row> source = EnumerableList.of(asList(one, null, new Row(null)));

        EnumerableList<Row> result = source.whereNull(row -> row == null ? null : row.v());

        assertEquals(2, result.size());
        assertSame(source.get(1), result.get(0));
        assertSame(source.get(2), result.get(1));
        assertSame(one, source.whereNotNull(row -> row == null ? null : row.v()).get(0));
    }


    @Test
    void whereNullAndWhereNotNullWithNullKeyThrowNamedNullPointerException() {
        Function<Row, Object> nullKey = null;
        for (EnumerableList<Row> source : asList(rows(1, 2), rows())) {
            NullPointerException whereNull = assertThrows(NullPointerException.class,
                    () -> source.whereNull(nullKey));
            NullPointerException whereNotNull = assertThrows(NullPointerException.class,
                    () -> source.whereNotNull(nullKey));

            assertEquals("key", whereNull.getMessage());
            assertEquals("key", whereNotNull.getMessage());
        }
    }


    @Test
    void whereNotNullResolvesWithALambdaAMethodReferenceAndNoArgument() {
        EnumerableList<Row> source = rows(1, null);

        assertEquals(1, source.whereNotNull(row -> row.v()).size());
        assertEquals(1, source.whereNotNull(Row::v).size());
        assertEquals(2, source.whereNotNull().size());
    }
}
