// --- about start ---
// desc: Tests that the lazy view's min, max and reduce give the eager results, skip null keys,
//       read the source once to the end, fail before any read on a null callback, and follow
//       the source on a second call.
// outline: minKeys, maxKeys, reduceFolds, eagerParity, readOnce, throwingFirstCallback,
//          nullCallbacks, secondCall
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.OneShotSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableMinMaxReduceTest {

    private static final int COUNTED_SIZE = 100;

    private static List<Integer> hundred() {
        List<Integer> items = new ArrayList<>();
        for (int i = 0; i < COUNTED_SIZE; i++) {
            items.add(i);
        }
        return items;
    }

    private static <T> void assertKey(T expected, Optional<T> actual) {
        assertTrue(actual.isPresent());
        assertEquals(expected, actual.get());
    }

    private static final BiFunction<Integer, Integer, Integer> SUM = (c, x) -> c + x;

    @Test
    void minOverStringsGivesTheSmallestKey() {
        Optional<String> result = LazyEnumerable.from(Arrays.asList("b", "a", "c")).min(s -> s);

        assertKey("a", result);
    }

    @Test
    void minSkipsANullKey() {
        Optional<Integer> result = LazyEnumerable.from(Arrays.asList(3, null, 1)).min(x -> x);

        assertKey(1, result);
    }

    @Test
    void minKeepsZeroAsAKey() {
        Optional<Integer> result = LazyEnumerable.from(Arrays.asList(0, 5)).min(x -> x);

        assertKey(0, result);
    }

    @Test
    void minOverNoKeysIsEmpty() {
        assertFalse(LazyEnumerable.from(Collections.<Integer>emptyList()).min(x -> x)
                .isPresent());
        assertFalse(LazyEnumerable.from(Arrays.<Integer>asList((Integer) null)).min(x -> x)
                .isPresent());
    }

    @Test
    void minKeepsTheFirstOfEqualKeys() {
        BigDecimal first = new BigDecimal("1.0");
        BigDecimal second = new BigDecimal("1.00");

        Optional<BigDecimal> result = LazyEnumerable.from(Arrays.asList("x", "y"))
                .min(s -> s.equals("x") ? first : second);

        assertSame(first, result.get());
    }

    @Test
    void maxOverStringsGivesTheLargestKey() {
        Optional<String> result = LazyEnumerable.from(Arrays.asList("b", "a", "c")).max(s -> s);

        assertKey("c", result);
    }

    @Test
    void maxSkipsANullKey() {
        Optional<Integer> result = LazyEnumerable.from(Arrays.asList(3, null, 1)).max(x -> x);

        assertKey(3, result);
    }

    @Test
    void maxKeepsZeroAsAKey() {
        Optional<Integer> result = LazyEnumerable.from(Arrays.asList(0, -5)).max(x -> x);

        assertKey(0, result);
    }

    @Test
    void maxOverNoKeysIsEmpty() {
        assertFalse(LazyEnumerable.from(Collections.<Integer>emptyList()).max(x -> x)
                .isPresent());
        assertFalse(LazyEnumerable.from(Arrays.<Integer>asList((Integer) null)).max(x -> x)
                .isPresent());
    }

    @Test
    void maxKeepsTheFirstOfEqualKeys() {
        BigDecimal first = new BigDecimal("1.0");
        BigDecimal second = new BigDecimal("1.00");

        Optional<BigDecimal> result = LazyEnumerable.from(Arrays.asList("x", "y"))
                .max(s -> s.equals("x") ? first : second);

        assertSame(first, result.get());
    }

    @Test
    void maxTreatsNaNAsTheLargest() {
        Optional<Double> result = LazyEnumerable.from(Arrays.asList(1.0, Double.NaN, 2.0))
                .max(x -> x);

        assertTrue(result.isPresent());
        assertTrue(Double.isNaN(result.get()));
    }

    @Test
    void reduceFoldsInOrderFromTheInitialValue() {
        assertEquals(16, LazyEnumerable.from(Arrays.asList(1, 2, 3)).reduce(10, SUM));
        assertEquals("abc", LazyEnumerable.from(Arrays.asList("a", "b", "c"))
                .reduce("", (c, x) -> c + x));
    }

    @Test
    void reduceOverNothingGivesTheInitialValue() {
        assertEquals(10, LazyEnumerable.from(Collections.<Integer>emptyList()).reduce(10, SUM));
    }

    @Test
    void reduceWithANullInitialCarriesNull() {
        Integer result = LazyEnumerable.from(Arrays.asList(1, 2, 3))
                .reduce((Integer) null, (c, x) -> c == null ? x : c);

        assertEquals(1, result);
    }

    @Test
    void reduceStepReturningZeroGivesZero() {
        Integer result = LazyEnumerable.from(Arrays.asList(1, 2)).reduce(0, (c, x) -> 0);

        assertEquals(0, result);
    }

    @Test
    void minAndMaxMatchTheEagerCallAndTheLiteral() {
        List<String> items = Arrays.asList("b", "a", "c");
        Function<String, String> key = s -> s;

        assertEquals(EnumerableList.adopt(new ArrayList<>(items)).min(key),
                LazyEnumerable.from(items).min(key));
        assertEquals(EnumerableList.adopt(new ArrayList<>(items)).max(key),
                LazyEnumerable.from(items).max(key));
        assertEquals("a", LazyEnumerable.from(items).min(key).get());
        assertEquals("c", LazyEnumerable.from(items).max(key).get());
    }

    @Test
    void reduceMatchesTheEagerCallAndTheLiteral() {
        List<Integer> items = Arrays.asList(1, 2, 3);

        Integer eager = EnumerableList.adopt(new ArrayList<>(items)).reduce(10, SUM);
        Integer lazy = LazyEnumerable.from(items).reduce(10, SUM);

        assertEquals(eager, lazy);
        assertEquals(16, lazy);
    }

    @Test
    void minReadsEachElementOnceThroughOneIterator() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(hundred());

        Optional<Integer> result = LazyEnumerable.from(source).min(x -> x);

        assertKey(0, result);
        assertEquals(1, source.iteratorCalls());
        assertEquals(COUNTED_SIZE, source.nextCalls());
    }

    @Test
    void maxReadsEachElementOnceThroughOneIterator() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(hundred());

        Optional<Integer> result = LazyEnumerable.from(source).max(x -> x);

        assertKey(99, result);
        assertEquals(1, source.iteratorCalls());
        assertEquals(COUNTED_SIZE, source.nextCalls());
    }

    @Test
    void reduceReadsEachElementOnceThroughOneIterator() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(hundred());

        Integer result = LazyEnumerable.from(source).reduce(0, SUM);

        assertEquals(4950, result);
        assertEquals(1, source.iteratorCalls());
        assertEquals(COUNTED_SIZE, source.nextCalls());
    }

    @Test
    void minWithAFirstKeyThatThrowsPullsOnceRethrowsAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(hundred());
        IllegalStateException failure = new IllegalStateException("key failed");
        List<Integer> keyed = new ArrayList<>();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(source).min(x -> {
                    keyed.add(x);
                    throw failure;
                }));

        assertSame(failure, thrown);
        assertEquals(1, keyed.size());
        assertEquals(1, source.closeCount());
    }

    @Test
    void maxWithAFirstKeyThatThrowsPullsOnceRethrowsAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(hundred());
        IllegalStateException failure = new IllegalStateException("key failed");
        List<Integer> keyed = new ArrayList<>();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(source).max(x -> {
                    keyed.add(x);
                    throw failure;
                }));

        assertSame(failure, thrown);
        assertEquals(1, keyed.size());
        assertEquals(1, source.closeCount());
    }

    @Test
    void reduceWithAFirstStepThatThrowsPullsOnceRethrowsAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(hundred());
        IllegalStateException failure = new IllegalStateException("step failed");
        List<Integer> stepped = new ArrayList<>();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(source).reduce(0, (c, x) -> {
                    stepped.add(x);
                    throw failure;
                }));

        assertSame(failure, thrown);
        assertEquals(1, stepped.size());
        assertEquals(1, source.closeCount());
    }

    @Test
    void aNullKeyFunctionFailsBeforeTheSourceIsRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(hundred());
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertThrows(NullPointerException.class, () -> view.min(null));
        assertThrows(NullPointerException.class, () -> view.max(null));

        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void aNullStepFailsBeforeTheSourceIsRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(hundred());
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertThrows(NullPointerException.class, () -> view.reduce(0, null));

        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void aSecondCallOverAOneShotSourceThrowsTheSourcesException() {
        OneShotSource<Integer> minSource = new OneShotSource<>(Arrays.asList(1, 2));
        OneShotSource<Integer> maxSource = new OneShotSource<>(Arrays.asList(1, 2));
        OneShotSource<Integer> reduceSource = new OneShotSource<>(Arrays.asList(1, 2));
        LazyEnumerable<Integer> minView = LazyEnumerable.from(minSource);
        LazyEnumerable<Integer> maxView = LazyEnumerable.from(maxSource);
        LazyEnumerable<Integer> reduceView = LazyEnumerable.from(reduceSource);

        assertKey(1, minView.min(x -> x));
        assertKey(2, maxView.max(x -> x));
        assertEquals(3, reduceView.reduce(0, SUM));

        assertThrows(IllegalStateException.class, () -> minView.min(x -> x));
        assertThrows(IllegalStateException.class, () -> maxView.max(x -> x));
        assertThrows(IllegalStateException.class, () -> reduceView.reduce(0, SUM));
    }

    @Test
    void twoCallsOverAReIterableCloseableSourceCloseTwiceInTotal() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(Arrays.asList(1, 2));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertKey(1, view.min(x -> x));
        assertEquals(1, source.closeCount());
        assertKey(2, view.max(x -> x));
        assertEquals(2, source.closeCount());
        assertEquals(3, view.reduce(0, SUM));

        assertEquals(3, source.closeCount());
        assertEquals(3, source.iteratorCalls());
    }
}
