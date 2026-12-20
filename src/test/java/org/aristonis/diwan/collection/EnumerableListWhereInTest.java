// --- about start ---
// desc: Tests that whereIn and whereNotIn split a list by membership of the key in the values,
//   copy the values at the call and match by equals and hashCode.
// outline: chained rows, types, nulls, complement, copy at the call, numeric pins, null arguments
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.AbstractCollection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class EnumerableListWhereInTest {

    private record Row(Object v) {}

    private enum Color { RED, GREEN }

    /** A values collection that counts its iterator calls. */
    private static final class CountingValues extends AbstractCollection<Object> {

        private final List<Object> items;
        private int iteratorCalls;

        CountingValues(Object... items) {
            this.items = new ArrayList<>(asList(items));
        }

        @Override
        public Iterator<Object> iterator() {
            iteratorCalls++;
            return items.iterator();
        }

        @Override
        public int size() {
            return items.size();
        }

        int iteratorCalls() {
            return iteratorCalls;
        }
    }

    private static EnumerableList<Row> rows(Object... values) {
        List<Row> rows = new ArrayList<>();
        for (Object value : values) {
            rows.add(new Row(value));
        }
        return EnumerableList.of(rows);
    }

    private static List<Object> keys(List<Row> rows) {
        List<Object> keys = new ArrayList<>();
        for (Row row : rows) {
            keys.add(row.v());
        }
        return keys;
    }

    private static void assertSameItems(List<Row> expected, List<Row> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertSame(expected.get(i), actual.get(i));
        }
    }

    private static void assertExactComplements(EnumerableList<Row> source,
            Collection<?> values) {
        EnumerableList<Row> in = source.whereIn(Row::v, values);
        EnumerableList<Row> notIn = source.whereNotIn(Row::v, values);

        assertEquals(source.size(), in.size() + notIn.size());
        for (Row row : source) {
            boolean inResult = in.stream().anyMatch(item -> item == row);
            boolean notInResult = notIn.stream().anyMatch(item -> item == row);
            assertTrue(inResult != notInResult);
        }
    }


    @Test
    void whereInAndWhereNotInGiveTheChainedSameTypeRows() {
        EnumerableList<Row> source = rows(1, 2, 3, 3, 4);

        assertEquals(asList(1, 3, 3), keys(source.whereIn(Row::v, asList(1, 3))));
        assertEquals(asList(),
                keys(source.whereIn(Row::v, asList(2)).whereIn(Row::v, asList(1, 3))));
        assertEquals(asList(1),
                keys(source.whereIn(Row::v, asList(1)).whereIn(Row::v, asList(1, 3))));
        assertEquals(asList(2, 4), keys(source.whereNotIn(Row::v, asList(1, 3))));
        assertEquals(asList(4), keys(
                source.whereNotIn(Row::v, asList(2)).whereNotIn(Row::v, asList(1, 3))));
    }

    @Test
    void whereInAndWhereNotInOnAMixedColumnMatchTheSameTypeOnly() {
        EnumerableList<Row> source = rows(1, 2, 3, "3", 4);

        assertEquals(asList(1, 3), keys(source.whereIn(Row::v, asList(1, 3))));
        assertEquals(asList("3"), keys(source.whereIn(Row::v, asList("3"))));
        assertEquals(asList(2, "3", 4), keys(source.whereNotIn(Row::v, asList(1, 3))));
    }

    @Test
    void whereInResultsKeepTheSameInstancesInOrderAndAreReadOnly() {
        Row first = new Row(new String("a"));
        Row second = new Row("b");
        Row third = new Row(new String("a"));
        EnumerableList<Row> source = EnumerableList.of(asList(first, second, third));

        EnumerableList<Row> in = source.whereIn(Row::v, asList("a"));
        EnumerableList<Row> notIn = source.whereNotIn(Row::v, asList("b"));

        assertSameItems(asList(first, third), in);
        assertSameItems(asList(first, third), notIn);
        LazyFixtures.assertReadOnly(in);
        LazyFixtures.assertReadOnly(notIn);
        assertEquals(3, source.size());
    }


    @Test
    void whereInNeverMatchesAnotherTypeWithTheSameValue() {
        EnumerableList<Row> source = rows(5, 5L, "3", 3, Color.RED);

        assertEquals(asList(5), keys(source.whereIn(Row::v, asList(5))));
        assertEquals(asList(5L), keys(source.whereIn(Row::v, asList(5L))));
        assertEquals(asList(3), keys(source.whereIn(Row::v, asList(3))));
        assertEquals(asList(), keys(source.whereIn(Row::v, asList("RED", 0))));
        assertEquals(asList(Color.RED), keys(source.whereIn(Row::v, asList(Color.RED))));
        assertEquals(asList(Color.RED), keys(rows(Color.RED, Color.GREEN)
                .whereNotIn(Row::v, asList(Color.GREEN))));
    }


    @Test
    void aNullInTheValuesMatchesANullKeyAndWhereNotInDropsIt() {
        EnumerableList<Row> source = rows(1, null, 2, 0, "");

        assertEquals(asList(1, null), keys(source.whereIn(Row::v, asList(1, null))));
        assertEquals(asList(2, 0, ""), keys(source.whereNotIn(Row::v, asList(1, null))));
    }

    @Test
    void aNullInTheValuesWithoutANullKeyChangesNothing() {
        EnumerableList<Row> source = rows(1, 2);

        assertEquals(asList(1), keys(source.whereIn(Row::v, asList(1, null))));
        assertEquals(asList(2), keys(source.whereNotIn(Row::v, asList(1, null))));
    }

    @Test
    void emptyValuesGiveNothingForWhereInAndEverythingForWhereNotIn() {
        Row nullRow = new Row(null);
        Row one = new Row(1);
        EnumerableList<Row> source = EnumerableList.of(asList(nullRow, one));

        assertTrue(source.whereIn(Row::v, asList()).isEmpty());
        assertSameItems(asList(nullRow, one), source.whereNotIn(Row::v, asList()));
    }

    @Test
    void falsyValuesMatchOnlyThemselves() {
        EnumerableList<Row> source = rows(0, "", false, null, 0L, "null", asList());

        assertEquals(asList(0, "", false, asList()),
                keys(source.whereIn(Row::v, asList(0, "", false, asList()))));
        assertEquals(asList(0), keys(source.whereIn(Row::v, asList(0))));
        assertEquals(asList(false), keys(source.whereIn(Row::v, asList(false))));
    }


    @Test
    void anImmutableCallerValuesCollectionWorksWithANullKeyRow() {
        EnumerableList<Row> source = rows(1, null, 2, 3);

        assertEquals(asList(1, 2), keys(source.whereIn(Row::v, Set.of(1, 2))));
        assertEquals(asList(null, 3), keys(source.whereNotIn(Row::v, Set.of(1, 2))));
        assertEquals(asList(1, 2), keys(source.whereIn(Row::v, List.of(1, 2))));
        assertEquals(asList(null, 3), keys(source.whereNotIn(Row::v, List.of(1, 2))));
    }


    @Test
    void whereInAndWhereNotInAreExactComplements() {
        assertExactComplements(rows(1, 2, 3, 3, 4), asList(1, 3));
        assertExactComplements(rows(1, null, "a", null), asList(null, "a"));
        assertExactComplements(rows(null, null), asList(1));
        assertExactComplements(rows(1, 2), asList());
        assertExactComplements(rows(), asList(1));
    }

    @Test
    void everyMethodHasANonMatchingRowAndANullKeyRow() {
        EnumerableList<Row> source = rows(1, 2);
        EnumerableList<Row> nulls = rows(null, null);

        assertTrue(source.whereIn(Row::v, asList(9)).isEmpty());
        assertEquals(asList(1, 2), keys(source.whereNotIn(Row::v, asList(9))));
        assertTrue(nulls.whereIn(Row::v, asList(1)).isEmpty());
        assertEquals(asList(null, null), keys(nulls.whereNotIn(Row::v, asList(1))));
        assertTrue(rows().whereIn(Row::v, asList(1)).isEmpty());
        assertTrue(rows().whereNotIn(Row::v, asList(1)).isEmpty());
    }

    @Test
    void aNullItemReachesTheKeyFunction() {
        EnumerableList<Row> source = EnumerableList.of(asList(new Row(1), null));
        Function<Row, Object> nullSafe = row -> row == null ? "none" : row.v();

        assertSame(source.get(1), source.whereIn(nullSafe, asList("none")).get(0));
        assertSame(source.get(0), source.whereNotIn(nullSafe, asList("none")).get(0));
    }


    @Test
    void changingTheValuesAfterTheCallLeavesTheResultUnchanged() {
        EnumerableList<Row> source = rows(1, 2, 3);
        List<Object> list = new ArrayList<>(asList(1, 2));
        Set<Object> set = new HashSet<>(asList(1, 2));

        EnumerableList<Row> byList = source.whereIn(Row::v, list);
        EnumerableList<Row> bySet = source.whereNotIn(Row::v, set);
        list.add(3);
        list.remove((Object) 1);
        set.clear();

        assertEquals(asList(1, 2), keys(byList));
        assertEquals(asList(3), keys(bySet));
        assertEquals(asList(2, 3), list);
        assertTrue(set.isEmpty());
    }


    @Test
    void theValuesAreIteratedExactlyOnceAtTheCall() {
        CountingValues forIn = new CountingValues(1, 3);
        CountingValues forNotIn = new CountingValues(1, 3);
        EnumerableList<Row> source = rows(1, 2, 3);

        EnumerableList<Row> in = source.whereIn(Row::v, forIn);
        EnumerableList<Row> notIn = source.whereNotIn(Row::v, forNotIn);

        assertEquals(1, forIn.iteratorCalls());
        assertEquals(1, forNotIn.iteratorCalls());
        assertEquals(asList(1, 3), keys(in));
        assertEquals(asList(2), keys(notIn));
        assertEquals(1, forIn.iteratorCalls());
        assertEquals(1, forNotIn.iteratorCalls());
    }

    @Test
    void theKeyFunctionRunsOncePerItem() {
        int[] calls = {0};
        EnumerableList<Row> source = rows(1, 2, 3);

        source.whereIn(row -> {
            calls[0]++;
            return row.v();
        }, asList(1));

        assertEquals(3, calls[0]);
    }


    @Test
    void membershipUsesTheCopyAndNotTheCallersCollection() {
        Set<String> caseInsensitive = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        caseInsensitive.add("a");
        List<Object> liar = new ArrayList<>(asList("x")) {
            @Override
            public boolean contains(Object o) {
                return true;
            }
        };
        EnumerableList<Row> source = rows("A", "a", "y");

        assertEquals(asList("a"), keys(source.whereIn(Row::v, caseInsensitive)));
        assertEquals(asList(), keys(source.whereIn(Row::v, liar)));
        assertEquals(asList("A", "a", "y"), keys(source.whereNotIn(Row::v, liar)));
    }

    @Test
    void minusZeroNanAndBigDecimalFollowEqualsForWhereInAndWhereNotIn() {
        EnumerableList<Row> doubles = rows(-0.0, 0.0, Double.NaN);
        EnumerableList<Row> decimals = rows(new BigDecimal("1.0"), new BigDecimal("1.00"));

        assertEquals(asList(0.0), keys(doubles.whereIn(Row::v, asList(0.0))));
        assertEquals(asList(-0.0, Double.NaN), keys(doubles.whereNotIn(Row::v, asList(0.0))));
        assertEquals(asList(Double.NaN), keys(doubles.whereIn(Row::v, asList(Double.NaN))));
        assertEquals(asList(-0.0, 0.0), keys(doubles.whereNotIn(Row::v, asList(Double.NaN))));
        assertEquals(asList(new BigDecimal("1.00")),
                keys(decimals.whereIn(Row::v, asList(new BigDecimal("1.00")))));
        assertEquals(asList(new BigDecimal("1.0")),
                keys(decimals.whereNotIn(Row::v, asList(new BigDecimal("1.00")))));
    }


    @Test
    void aNullKeyOrNullValuesThrowNamedNullPointerExceptionBeforeAnyElementIsRead() {
        Function<Row, Object> nullKey = null;
        Collection<Object> nullValues = null;
        for (EnumerableList<Row> source : asList(rows(1, 2), rows())) {
            assertEquals("key", assertThrows(NullPointerException.class,
                    () -> source.whereIn(nullKey, asList("secret"))).getMessage());
            assertEquals("key", assertThrows(NullPointerException.class,
                    () -> source.whereNotIn(nullKey, asList("secret"))).getMessage());
            assertEquals("values", assertThrows(NullPointerException.class,
                    () -> source.whereIn(Row::v, nullValues)).getMessage());
            assertEquals("values", assertThrows(NullPointerException.class,
                    () -> source.whereNotIn(Row::v, nullValues)).getMessage());
        }
    }

    @Test
    void aKeyFunctionThatThrowsIsRethrownAsTheSameInstance() {
        IllegalStateException failure = new IllegalStateException("boom");
        EnumerableList<Row> source = rows(1, 2);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> source.whereIn(row -> {
                    throw failure;
                }, asList(1)));

        assertSame(failure, thrown);
        assertEquals(asList(1, 2), keys(source));
    }

    @Test
    void aValuesCollectionWhoseIteratorThrowsPropagatesAtTheCall() {
        IllegalStateException failure = new IllegalStateException("values");
        Collection<Object> values = new AbstractCollection<>() {
            @Override
            public Iterator<Object> iterator() {
                throw failure;
            }

            @Override
            public int size() {
                return 1;
            }
        };

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> rows(1).whereIn(Row::v, values));

        assertSame(failure, thrown);
    }
}
