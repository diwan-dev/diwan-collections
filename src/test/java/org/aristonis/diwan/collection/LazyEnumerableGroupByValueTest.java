// --- about start ---
// desc: Tests the lazy groupBy(key) and groupBy(key, value): one read of the source, a close before the callbacks, one close also when a callback throws, null functions refused before the source opens, and the same result as the eager form.
// outline: oneRead, emptySource, nullFunctions, nullKeyFunction, callbackFailures, closeOnce, sameAsEager
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableGroupByValueTest {

    private static List<Integer> oneToFive() {
        return asList(1, 2, 3, 4, 5);
    }

    @Test
    void lazyGroupByKeyValueReadsTheSourceOnce() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(oneToFive());

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                LazyEnumerable.from(source).groupBy(i -> i % 2, i -> i * 10);

        assertEquals(2, result.size());
        assertEquals(asList(10, 30, 50), result.get(1));
        assertEquals(1, source.iteratorCalls());
        assertEquals(5, source.nextCalls());
        assertEquals(asList(5), source.pullsPerPass());
    }

    @Test
    void anEmptySourcePullsNothingPastTheFirstHasNext() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(new ArrayList<>());

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                LazyEnumerable.from(source).groupBy(i -> i, i -> i);

        assertEquals(0, result.size());
        assertEquals(1, source.hasNextCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void aNullFunctionThrowsNamingItBeforeTheSourceOpens() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(oneToFive());
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        NullPointerException noKey =
                assertThrows(NullPointerException.class, () -> view.groupBy(null, i -> i));
        NullPointerException noValue =
                assertThrows(NullPointerException.class, () -> view.groupBy(i -> i, null));

        assertEquals("key", noKey.getMessage());
        assertEquals("value", noValue.getMessage());
        assertEquals(0, source.closeCount());

        CloseCountingSource<Integer> empty = new CloseCountingSource<>(new ArrayList<>());
        LazyEnumerable<Integer> emptyView = LazyEnumerable.from(empty);
        assertThrows(NullPointerException.class, () -> emptyView.groupBy(null, i -> i));
        assertThrows(NullPointerException.class, () -> emptyView.groupBy(i -> i, null));
        assertEquals(0, empty.iteratorCalls());
        assertEquals(0, empty.closeCount());
    }

    @Test
    void groupByKeyRefusesANullFunctionBeforeTheSourceOpens() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(oneToFive());
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        NullPointerException noKey = assertThrows(NullPointerException.class,
                () -> view.groupBy((Function<Integer, Integer>) null));

        assertEquals("key", noKey.getMessage());
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.closeCount());
    }

    @Test
    void aKeyFunctionThatThrowsOnTheThirdElementIsRethrownAndTheSourceClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(oneToFive());
        IllegalStateException failure = new IllegalStateException("key failed");
        List<Integer> keyed = new ArrayList<>();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(source).groupBy(i -> {
                    keyed.add(i);
                    if (keyed.size() == 3) {
                        throw failure;
                    }
                    return i;
                }, i -> i));

        assertSame(failure, thrown);
        assertEquals(asList(1, 2, 3), keyed);
        assertEquals(1, source.closeCount());
    }

    @Test
    void aValueFunctionThatThrowsIsRethrownAndTheSourceClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(oneToFive());
        IllegalStateException failure = new IllegalStateException("value failed");
        List<Integer> closedAtValue = new ArrayList<>();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(source).groupBy(i -> i, i -> {
                    closedAtValue.add(source.closeCount());
                    if (i == 3) {
                        throw failure;
                    }
                    return i;
                }));

        assertSame(failure, thrown);
        assertEquals(asList(1, 1, 1), closedAtValue);
        assertEquals(1, source.closeCount());
    }

    @Test
    void anErrorFromACallbackIsRethrownAsTheSameInstanceAndTheSourceClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(oneToFive());
        AssertionError failure = new AssertionError("fatal value");

        AssertionError thrown = assertThrows(AssertionError.class,
                () -> LazyEnumerable.from(source).groupBy(i -> i, i -> {
                    throw failure;
                }));

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
    }

    @Test
    void aNormalEndClosesTheSourceOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(oneToFive());

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                LazyEnumerable.from(source).groupBy(i -> i % 2, i -> i);

        assertEquals(2, result.size());
        assertEquals(1, source.closeCount());
    }

    @Test
    void theLazyResultEqualsTheEagerResult() {
        EnumerableList<Integer> eager = EnumerableList.of(oneToFive());

        EnumerableMap<Integer, EnumerableList<String>> lazyResult =
                LazyEnumerable.from(oneToFive()).groupBy(i -> i % 3, i -> "n" + i);
        EnumerableMap<Integer, EnumerableList<String>> eagerResult =
                eager.groupBy(i -> i % 3, i -> "n" + i);

        assertEquals(3, lazyResult.size());
        assertEquals(eagerResult, lazyResult);
        assertEquals(new ArrayList<>(eagerResult.keySet()), new ArrayList<>(lazyResult.keySet()));
    }
}
