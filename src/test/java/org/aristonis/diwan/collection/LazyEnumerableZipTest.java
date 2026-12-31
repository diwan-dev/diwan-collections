// --- about start ---
// desc: Tests LazyEnumerable.zip: it ends with the shorter side and closes both sources, whichever
//   side ends first, and how often each side is asked.
// outline: length, nulls, endless sides, build, counts, closing, nested, failure, second pass
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableZipTest {

    private static final BiFunction<Object, Object, String> PAIR = (a, b) -> a + "," + b;

    private static List<String> zipped(List<Integer> left, List<Integer> right) {
        return LazyEnumerable.from(left).zip(right, PAIR).toList();
    }

    private static Iterable<Integer> endless() {
        return () -> Stream.iterate(0, n -> n + 1).iterator();
    }

    @Test
    void theShorterSideDecidesTheLength() {
        assertEquals(List.of("1,10", "2,20"), zipped(List.of(1, 2, 3), List.of(10, 20)));
        assertEquals(List.of("1,10"), zipped(List.of(1), List.of(10, 20, 30)));
        assertEquals(List.of(), zipped(List.of(), List.of(10)));
        assertEquals(List.of(), zipped(List.of(1), List.of()));
    }

    @Test
    void nullItemsReachTheCombinerAndDoNotEndTheView() {
        List<String> result = zipped(Arrays.asList(null, 2, 3), Arrays.asList(10, null, 30, 40));

        assertEquals(List.of("null,10", "2,null", "3,30"), result);
    }

    @Test
    void eitherSideMayBeEndless() {
        assertEquals(List.of("7,0", "8,1"),
                LazyEnumerable.from(List.of(7, 8)).zip(endless(), PAIR).toList());
        assertEquals(List.of("0,7", "1,8"),
                LazyEnumerable.from(endless()).zip(List.of(7, 8), PAIR).toList());
    }

    @Test
    void buildReadsNothing() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(1, 2));
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of(10, 20));

        LazyEnumerable.from(source).zip(other, PAIR);

        assertEquals(0, source.iteratorCalls());
        assertEquals(0, other.iteratorCalls());
    }

    @Test
    void aShorterSourceLeavesTheOtherUnaskedInTheLastRound() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(1));
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of(10, 20, 30));

        LazyEnumerable.from(source).zip(other, PAIR).toList();

        assertEquals(List.of("hasNext:true", "next", "hasNext:false"), source.callLog());
        assertEquals(List.of("hasNext:true", "next"), other.callLog());
    }

    @Test
    void aShorterOtherCostsOneExtraReadOfTheSource() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(1, 2, 3, 4));
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of(10));

        LazyEnumerable.from(source).zip(other, PAIR).toList();

        assertEquals(2, source.explicitNextCalls());
        assertEquals(List.of("hasNext:true", "next", "hasNext:false"), other.callLog());
    }

    @Test
    void bothSourcesCloseOnceWhicheverSideEndsFirst() {
        for (List<Integer> right : List.of(List.<Integer>of(), List.of(10), List.of(10, 20),
                List.of(10, 20, 30))) {
            CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2));
            CloseCountingSource<Integer> other = new CloseCountingSource<>(right);

            LazyEnumerable.from(source).zip(LazyEnumerable.from(other), PAIR).toList();

            assertEquals(1, source.closeCount(), "source, other has " + right.size());
            assertEquals(1, other.closeCount(), "other, other has " + right.size());
        }
    }

    @Test
    void aKeepOpenOtherAndARawCloseableOtherStayOpen() {
        CloseCountingSource<Integer> kept = new CloseCountingSource<>(List.of(10, 20, 30));
        CloseCountingSource<Integer> raw = new CloseCountingSource<>(List.of(10, 20, 30));

        LazyEnumerable.from(List.of(1)).zip(LazyEnumerable.from(kept).keepOpen(), PAIR).toList();
        LazyEnumerable.from(List.of(1)).zip(raw, PAIR).toList();

        assertEquals(0, kept.closeCount());
        assertEquals(0, raw.closeCount());
    }

    @Test
    void aNestedZipClosesEverySourceOnceWhenTheInnerOneEndsFirst() {
        CloseCountingSource<Integer> a = new CloseCountingSource<>(List.of(1, 2, 3));
        CloseCountingSource<Integer> b = new CloseCountingSource<>(List.of(10));
        CloseCountingSource<Integer> c = new CloseCountingSource<>(List.of(7, 8, 9));

        List<String> result = LazyEnumerable.from(a).zip(LazyEnumerable.from(b), PAIR)
                .zip(LazyEnumerable.from(c), PAIR).toList();

        assertEquals(List.of("1,10,7"), result);
        assertEquals(List.of(1, 1, 1),
                List.of(a.closeCount(), b.closeCount(), c.closeCount()));
    }

    @Test
    void aThrowingCombinerClosesBothSourcesOnceAndKeepsItsError() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2));
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20));
        IllegalStateException failure = new IllegalStateException("combiner");
        LazyEnumerable<String> view = LazyEnumerable.from(source)
                .<Integer, String>zip(LazyEnumerable.from(other), (x, y) -> {
                    throw failure;
                });

        assertSame(failure, assertThrows(IllegalStateException.class, view::toList));
        assertEquals(1, source.closeCount());
        assertEquals(1, other.closeCount());
    }

    @Test
    void aFinishedPassStaysFinishedAndASecondPassStartsOver() {
        LazyEnumerable<String> view = LazyEnumerable.from(List.of(1, 2, 3)).zip(List.of(10), PAIR);
        Iterator<String> pass = view.iterator();

        assertEquals("1,10", pass.next());
        assertFalse(pass.hasNext());
        assertFalse(pass.hasNext());
        assertThrows(NoSuchElementException.class, pass::next);
        assertEquals(List.of("1,10"), view.toList());
    }

    @Test
    void aNullOtherOrCombinerIsRefusedWhenTheStepIsBuilt() {
        LazyEnumerable<Integer> view = LazyEnumerable.from(List.of(1));

        assertEquals("other", assertThrows(NullPointerException.class,
                () -> view.zip((Iterable<Integer>) null, PAIR)).getMessage());
        assertEquals("combiner", assertThrows(NullPointerException.class,
                () -> view.zip(List.of(1), (BiFunction<Object, Object, String>) null))
                .getMessage());
    }

    @Test
    void aStopAfterTheFirstPairClosesBothSourcesOnce() {
        List<Function<LazyEnumerable<String>, Object>> stops =
                List.of(view -> view.take(1).toList(), LazyEnumerable::findFirst);

        for (Function<LazyEnumerable<String>, Object> stop : stops) {
            CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
            CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20, 30));

            stop.apply(LazyEnumerable.from(source).zip(LazyEnumerable.from(other), PAIR));

            assertEquals(1, source.closeCount());
            assertEquals(1, other.closeCount());
        }
    }

    @Test
    void aFailingCloseOfTheLongerSideIsThrownAndBothSourcesCloseOnce() {
        List<Consumer<LazyEnumerable<String>>> readers = List.of(LazyEnumerable::toList, view -> {
            for (String ignored : view) {
                assertEquals("1,10", ignored);
            }
        });

        for (Consumer<LazyEnumerable<String>> reader : readers) {
            assertCloseFailureComesOut(reader, List.of(1), List.of(10, 20), false);
            assertCloseFailureComesOut(reader, List.of(1, 2), List.of(10), true);
        }
    }

    private static void assertCloseFailureComesOut(Consumer<LazyEnumerable<String>> reader,
            List<Integer> left, List<Integer> right, boolean leftFails) {
        IllegalStateException failure = new IllegalStateException("close");
        CloseCountingSource<Integer> source =
                new CloseCountingSource<>(left, leftFails ? failure : null);
        CloseCountingSource<Integer> other =
                new CloseCountingSource<>(right, leftFails ? null : failure);
        LazyEnumerable<String> view =
                LazyEnumerable.from(source).zip(LazyEnumerable.from(other), PAIR);

        assertSame(failure,
                assertThrows(IllegalStateException.class, () -> reader.accept(view)));
        assertEquals(1, source.closeCount());
        assertEquals(1, other.closeCount());
    }
}
