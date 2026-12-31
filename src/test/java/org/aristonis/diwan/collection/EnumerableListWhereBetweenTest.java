// --- about start ---
// desc: Tests that whereBetween and whereNotBetween split a list by an inclusive range of the
//   key, compare with the key's compareTo only and skip a null key in the range.
// outline: ranges, reversed bounds, null keys, text order, number order, compareTo failures,
//   null arguments
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.aristonis.diwan.collection.CompareKeys.Counted;
import org.aristonis.diwan.collection.CompareKeys.Failing;
import org.junit.jupiter.api.Test;

class EnumerableListWhereBetweenTest {

    private record Row<K>(K v) {}

    private static <K> EnumerableList<Row<K>> rowsOf(List<K> values) {
        List<Row<K>> rows = new ArrayList<>();
        for (K value : values) {
            rows.add(new Row<>(value));
        }
        return EnumerableList.of(rows);
    }

    private static EnumerableList<Row<Integer>> ints(Integer... values) {
        return rowsOf(asList(values));
    }

    private static EnumerableList<Row<String>> strings(String... values) {
        return rowsOf(asList(values));
    }

    private static EnumerableList<Row<Double>> doubles(Double... values) {
        return rowsOf(asList(values));
    }

    private static EnumerableList<Row<Object>> mixed(Object... values) {
        return rowsOf(asList(values));
    }

    private static <K> List<K> keys(List<Row<K>> rows) {
        List<K> keys = new ArrayList<>();
        for (Row<K> row : rows) {
            keys.add(row.v());
        }
        return keys;
    }

    private static <K> void assertSameItems(List<Row<K>> expected, List<Row<K>> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertSame(expected.get(i), actual.get(i));
        }
    }

    /** Views an object column as integers without checking, so compareTo meets the wrong type. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Function<Row<Object>, Integer> uncheckedIntegerKey() {
        Function<Row<Object>, Object> plain = Row::v;
        return (Function) plain;
    }

    private static void assertExactComplements(EnumerableList<Row<Integer>> source, int from,
            int to) {
        EnumerableList<Row<Integer>> between = source.whereBetween(Row::v, from, to);
        EnumerableList<Row<Integer>> notBetween = source.whereNotBetween(Row::v, from, to);

        assertEquals(source.size(), between.size() + notBetween.size());
        for (Row<Integer> row : source) {
            boolean inBetween = between.stream().anyMatch(item -> item == row);
            boolean inNotBetween = notBetween.stream().anyMatch(item -> item == row);
            assertTrue(inBetween != inNotBetween);
        }
    }

    @Test
    void theRangeIncludesBothBounds() {
        EnumerableList<Row<Integer>> source = ints(1, 2, 3, 4, 5);

        assertEquals(asList(2, 3, 4), keys(source.whereBetween(Row::v, 2, 4)));
        assertEquals(asList(1, 5), keys(source.whereNotBetween(Row::v, 2, 4)));
        assertEquals(asList(2), keys(source.whereBetween(Row::v, 2, 2)));
        assertEquals(asList(1, 3, 4, 5), keys(source.whereNotBetween(Row::v, 2, 2)));
    }

    @Test
    void repeatedKeysAreKeptOnEveryRow() {
        EnumerableList<Row<Integer>> source = ints(1, 2, 3, 3, 4);

        assertEquals(asList(2, 3, 3, 4), keys(source.whereBetween(Row::v, 2, 4)));
        assertEquals(asList(1), keys(source.whereBetween(Row::v, -1, 1)));
        assertEquals(asList(3, 3), keys(source.whereBetween(Row::v, 3, 3)));
        assertEquals(asList(1), keys(source.whereNotBetween(Row::v, 2, 4)));
        assertEquals(asList(2, 3, 3, 4), keys(source.whereNotBetween(Row::v, -1, 1)));
        assertEquals(asList(1, 2, 4), keys(source.whereNotBetween(Row::v, 3, 3)));
        assertEquals(asList(1, 4), keys(source.whereNotBetween(Row::v, 2, 3)));
    }

    @Test
    void resultsKeepTheSameInstancesInOrderAndAreReadOnly() {
        Row<Integer> first = new Row<>(3);
        Row<Integer> second = new Row<>(9);
        Row<Integer> third = new Row<>(3);
        Row<Integer> fourth = new Row<>(1);
        EnumerableList<Row<Integer>> source =
                EnumerableList.of(asList(first, second, third, fourth));

        EnumerableList<Row<Integer>> between = source.whereBetween(Row::v, 3, 3);
        EnumerableList<Row<Integer>> notBetween = source.whereNotBetween(Row::v, 3, 3);

        assertSameItems(asList(first, third), between);
        assertSameItems(asList(second, fourth), notBetween);
        LazyFixtures.assertReadOnly(between);
        LazyFixtures.assertReadOnly(notBetween);
        assertEquals(4, source.size());
    }

    @Test
    void reversedBoundsMatchNothingAndWhereNotBetweenKeepsEverything() {
        Row<Integer> one = new Row<>(1);
        Row<Integer> three = new Row<>(3);
        Row<Integer> nullRow = new Row<>(null);
        EnumerableList<Row<Integer>> source = EnumerableList.of(asList(one, three, nullRow));

        assertTrue(source.whereBetween(Row::v, 4, 2).isEmpty());
        assertSameItems(asList(one, three, nullRow), source.whereNotBetween(Row::v, 4, 2));
    }

    @Test
    void aNullKeyIsSkippedByWhereBetweenAndKeptByWhereNotBetweenInPlace() {
        assertEquals(asList(2, 3), keys(ints(null, 2, 3).whereBetween(Row::v, 2, 3)));
        assertEquals(asList((Integer) null),
                keys(ints(null, 2, 3).whereNotBetween(Row::v, 2, 3)));
        assertEquals(asList(2, 3), keys(ints(2, null, 3).whereBetween(Row::v, 2, 3)));
        assertEquals(asList((Integer) null),
                keys(ints(2, null, 3).whereNotBetween(Row::v, 2, 3)));
        assertEquals(asList(2, 3), keys(ints(2, 3, null).whereBetween(Row::v, 2, 3)));
        assertEquals(asList((Integer) null),
                keys(ints(2, 3, null).whereNotBetween(Row::v, 2, 3)));
        assertEquals(asList(null, 1, null, 9, null),
                keys(ints(null, 1, 5, null, 9, null).whereNotBetween(Row::v, 2, 6)));
    }

    @Test
    void anAllNullColumnGivesNothingForWhereBetweenAndEverythingForWhereNotBetween() {
        EnumerableList<Row<Integer>> nulls = ints(null, null);

        assertTrue(nulls.whereBetween(Row::v, 1, 2).isEmpty());
        assertEquals(asList(null, null), keys(nulls.whereNotBetween(Row::v, 1, 2)));
    }

    @Test
    void whereBetweenAndWhereNotBetweenAreExactComplements() {
        assertExactComplements(ints(1, 2, 3, 3, 4), 2, 3);
        assertExactComplements(ints(null, 1, null, 5, null), 1, 5);
        assertExactComplements(ints(null, null), 0, 1);
        assertExactComplements(ints(1, 2, 3), 3, 1);
        assertExactComplements(ints(), 1, 2);
    }

    @Test
    void everyMethodHasANonMatchingRowAndANullKeyRow() {
        EnumerableList<Row<Integer>> source = ints(1, 2);
        EnumerableList<Row<Integer>> nulls = ints(null, null);

        assertTrue(source.whereBetween(Row::v, 8, 9).isEmpty());
        assertEquals(asList(1, 2), keys(source.whereNotBetween(Row::v, 8, 9)));
        assertTrue(nulls.whereBetween(Row::v, 1, 9).isEmpty());
        assertEquals(asList(null, null), keys(nulls.whereNotBetween(Row::v, 1, 9)));
        assertTrue(ints().whereBetween(Row::v, 1, 9).isEmpty());
        assertTrue(ints().whereNotBetween(Row::v, 1, 9).isEmpty());
    }

    @Test
    void aNullItemReachesTheKeyFunction() {
        EnumerableList<Row<Integer>> source = EnumerableList.of(asList(new Row<Integer>(5), null));
        Function<Row<Integer>, Integer> nullSafe = row -> row == null ? 7 : row.v();

        assertSame(source.get(1), source.whereBetween(nullSafe, 6, 8).get(0));
        assertSame(source.get(0), source.whereNotBetween(nullSafe, 6, 8).get(0));
    }

    @Test
    void theKeyFunctionRunsOncePerItem() {
        int[] calls = {0};
        EnumerableList<Row<Integer>> source = ints(1, 2, 3);

        source.whereBetween(row -> {
            calls[0]++;
            return row.v();
        }, 1, 2);

        assertEquals(3, calls[0]);
    }

    @Test
    void textKeysCompareByStringCompareTo() {
        EnumerableList<Row<String>> digits = strings("10", "9", "2", "5", "05");
        EnumerableList<Row<String>> letters = strings("B", "a", "b", "A");

        assertEquals(asList("10", "2", "5"), keys(digits.whereBetween(Row::v, "1", "5")));
        assertEquals(asList("9", "05"), keys(digits.whereNotBetween(Row::v, "1", "5")));
        assertEquals(asList("B", "a", "A"), keys(letters.whereBetween(Row::v, "A", "a")));
        assertEquals(asList("b"), keys(letters.whereNotBetween(Row::v, "A", "a")));
    }

    @Test
    void doubleKeysFollowDoubleCompareTo() {
        EnumerableList<Row<Double>> column = doubles(-0.0, 0.0, 0.5, 1.0, Double.NaN,
                Double.POSITIVE_INFINITY);

        assertEquals(asList(0.0, 0.5, 1.0), keys(column.whereBetween(Row::v, 0.0, 1.0)));
        assertEquals(asList(-0.0, Double.NaN, Double.POSITIVE_INFINITY),
                keys(column.whereNotBetween(Row::v, 0.0, 1.0)));
        assertEquals(asList(-0.0, 0.0), keys(column.whereBetween(Row::v, -0.0, 0.0)));
        assertEquals(asList(0.5, 1.0, Double.NaN, Double.POSITIVE_INFINITY),
                keys(column.whereNotBetween(Row::v, -0.0, 0.0)));
        assertEquals(asList(0.0, 0.5, 1.0, Double.NaN, Double.POSITIVE_INFINITY),
                keys(column.whereBetween(Row::v, 0.0, Double.NaN)));
        assertEquals(asList(-0.0), keys(column.whereNotBetween(Row::v, 0.0, Double.NaN)));
        assertEquals(asList(0.0, 0.5, 1.0, Double.POSITIVE_INFINITY),
                keys(column.whereBetween(Row::v, 0.0, Double.POSITIVE_INFINITY)));
        assertEquals(asList(-0.0, Double.NaN),
                keys(column.whereNotBetween(Row::v, 0.0, Double.POSITIVE_INFINITY)));
    }

    @Test
    void decimalKeysCompareByValueNotByScale() {
        BigDecimal oneDot0 = new BigDecimal("1.0");
        BigDecimal oneDot00 = new BigDecimal("1.00");
        BigDecimal two = new BigDecimal("2");
        EnumerableList<Row<BigDecimal>> column = rowsOf(asList(oneDot0, oneDot00, two));

        assertEquals(asList(oneDot0, oneDot00),
                keys(column.whereBetween(Row::v, new BigDecimal("1.00"), new BigDecimal("1.00"))));
        assertEquals(asList(two),
                keys(column.whereNotBetween(Row::v, new BigDecimal("1.00"),
                        new BigDecimal("1.00"))));
        assertEquals(asList(oneDot0, oneDot00),
                keys(column.whereBetween(Row::v, new BigDecimal("1"), new BigDecimal("1.5"))));
    }

    @Test
    void aKeyTypeComparableWithASupertypeCompiles() {
        EnumerableList<Row<LocalDate>> dates = rowsOf(asList(LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 1)));

        assertEquals(asList(LocalDate.of(2026, 6, 1)), keys(dates.whereBetween(Row::v,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 9, 1))));
        assertEquals(asList(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 1)),
                keys(dates.whereNotBetween(Row::v, LocalDate.of(2026, 3, 1),
                        LocalDate.of(2026, 9, 1))));
    }

    @Test
    void aKeyCompareToThatThrowsIsRethrownAsTheSameInstance() {
        IllegalStateException failure = new IllegalStateException("boom");
        EnumerableList<Row<Failing>> source = rowsOf(asList(new Failing(failure)));
        Failing from = new Failing(new IllegalStateException("bound"));
        Failing to = new Failing(new IllegalStateException("bound"));

        IllegalStateException between = assertThrows(IllegalStateException.class,
                () -> source.whereBetween(Row::v, from, to));
        IllegalStateException notBetween = assertThrows(IllegalStateException.class,
                () -> source.whereNotBetween(Row::v, from, to));

        assertSame(failure, between);
        assertSame(failure, notBetween);
        assertEquals(1, source.size());
    }

    @Test
    void aMixedLongAndIntegerColumnThrowsClassCastException() {
        EnumerableList<Row<Object>> source = mixed(1, 2L);

        assertThrows(ClassCastException.class,
                () -> source.whereBetween(uncheckedIntegerKey(), 1, 3));
    }

    @Test
    void aMixedIntegerAndStringColumnThrowsClassCastExceptionForBothMethods() {
        EnumerableList<Row<Object>> source = mixed(1, "x", 3);

        assertThrows(ClassCastException.class,
                () -> source.whereBetween(uncheckedIntegerKey(), 1, 3));
        assertThrows(ClassCastException.class,
                () -> source.whereNotBetween(uncheckedIntegerKey(), 1, 3));
    }

    @Test
    void onlyTheKeyIsComparedAndTheUpperBoundIsSkippedBelowTheLowerBound() {
        Counted from = new Counted(5);
        Counted to = new Counted(8);
        Counted below = new Counted(3);
        Counted atFrom = new Counted(5);
        Counted inside = new Counted(6);
        Counted above = new Counted(9);
        EnumerableList<Row<Counted>> source = rowsOf(asList(below, atFrom, inside, above));

        EnumerableList<Row<Counted>> result = source.whereBetween(Row::v, from, to);

        assertEquals(asList(atFrom, inside), keys(result));
        assertEquals(1, below.compareCalls());
        assertEquals(2, atFrom.compareCalls());
        assertEquals(2, inside.compareCalls());
        assertEquals(2, above.compareCalls());
        assertEquals(0, from.compareCalls());
        assertEquals(0, to.compareCalls());
    }

    @Test
    void whereNotBetweenComparesTheSameWay() {
        Counted from = new Counted(5);
        Counted to = new Counted(8);
        Counted below = new Counted(3);
        Counted inside = new Counted(6);
        EnumerableList<Row<Counted>> source = rowsOf(asList(below, inside));

        EnumerableList<Row<Counted>> result = source.whereNotBetween(Row::v, from, to);

        assertEquals(asList(below), keys(result));
        assertEquals(1, below.compareCalls());
        assertEquals(2, inside.compareCalls());
        assertEquals(0, from.compareCalls());
        assertEquals(0, to.compareCalls());
    }

    @Test
    void aNullKeyBoundsOrOneBoundThrowNamedNullPointerExceptionBeforeAnyElementIsRead() {
        Function<Row<Integer>, Integer> nullKey = null;
        Integer nullBound = null;
        for (EnumerableList<Row<Integer>> source : asList(ints(1, 2), ints())) {
            assertEquals("key", assertThrows(NullPointerException.class,
                    () -> source.whereBetween(nullKey, nullBound, 2)).getMessage());
            assertEquals("key", assertThrows(NullPointerException.class,
                    () -> source.whereNotBetween(nullKey, nullBound, 2)).getMessage());
            assertEquals("key", assertThrows(NullPointerException.class,
                    () -> source.whereBetween(nullKey, 1, 2)).getMessage());
            assertEquals("key", assertThrows(NullPointerException.class,
                    () -> source.whereNotBetween(nullKey, 1, 2)).getMessage());
            assertEquals("from", assertThrows(NullPointerException.class,
                    () -> source.whereBetween(Row::v, nullBound, nullBound)).getMessage());
            assertEquals("from", assertThrows(NullPointerException.class,
                    () -> source.whereNotBetween(Row::v, nullBound, nullBound)).getMessage());
            assertEquals("from", assertThrows(NullPointerException.class,
                    () -> source.whereBetween(Row::v, nullBound, 2)).getMessage());
            assertEquals("to", assertThrows(NullPointerException.class,
                    () -> source.whereBetween(Row::v, 1, nullBound)).getMessage());
            assertEquals("to", assertThrows(NullPointerException.class,
                    () -> source.whereNotBetween(Row::v, 1, nullBound)).getMessage());
        }
    }

    @Test
    void aKeyFunctionThatThrowsIsRethrownAsTheSameInstance() {
        IllegalStateException failure = new IllegalStateException("boom");
        EnumerableList<Row<Integer>> source = ints(1, 2);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> source.whereBetween(row -> {
                    throw failure;
                }, 1, 2));

        assertSame(failure, thrown);
        assertEquals(asList(1, 2), keys(source));
    }
}
