// --- about start ---
// desc: Tests EnumerableList.zip: it ends with the shorter side, how often each side is asked, and
//   how it ends a lazy other that has items left.
// outline: length, nulls, endless other, counts, closing
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class EnumerableListZipTest {

    private static final BiFunction<Integer, Integer, String> PAIR = (a, b) -> a + "," + b;

    private static EnumerableList<Integer> ints(Integer... items) {
        return EnumerableList.of(Arrays.asList(items));
    }

    @Test
    void longerReceiverIsCutToTheOther() {
        assertEquals(List.of("1,10", "2,20"), ints(1, 2, 3).zip(List.of(10, 20), PAIR));
    }

    @Test
    void longerOtherIsCutToTheReceiver() {
        assertEquals(List.of("1,10"), ints(1).zip(List.of(10, 20, 30), PAIR));
    }

    @Test
    void anEmptySideGivesAnEmptyList() {
        assertEquals(List.of(), ints().zip(List.of(10, 20), PAIR));
        assertEquals(List.of(), ints(1, 2).zip(List.<Integer>of(), PAIR));
    }

    @Test
    void nullItemsReachTheCombinerAndDoNotEndTheResult() {
        List<String> result = ints(null, 2, 3).zip(Arrays.asList(10, null, 30, 40), PAIR);

        assertEquals(List.of("null,10", "2,null", "3,30"), result);
    }

    @Test
    void anEndlessOtherIsReadOnlyAsFarAsNeeded() {
        Iterable<Integer> endless = () -> Stream.iterate(0, n -> n + 1).iterator();

        assertEquals(List.of("7,0", "8,1"), ints(7, 8).zip(endless, PAIR));
    }

    @Test
    void theOtherIsNotAskedAfterTheReceiverEnds() {
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of(10, 20, 30, 40));

        ints(1, 2).zip(other, PAIR);

        assertEquals(List.of("hasNext:true", "next", "hasNext:true", "next"), other.callLog());
    }

    @Test
    void aLazyOtherWithItemsLeftIsClosedOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(10, 20, 30));

        List<String> result = ints(1).zip(LazyEnumerable.from(source), PAIR);

        assertEquals(List.of("1,10"), result);
        assertEquals(1, source.closeCount());
    }

    @Test
    void aLazyOtherThatEndsFirstIsClosedOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(10));

        List<String> result = ints(1, 2, 3).zip(LazyEnumerable.from(source), PAIR);

        assertEquals(List.of("1,10"), result);
        assertEquals(1, source.closeCount());
    }

    @Test
    void aKeepOpenOtherAndARawCloseableOtherStayOpen() {
        CloseCountingSource<Integer> kept = new CloseCountingSource<>(List.of(10, 20, 30));
        CloseCountingSource<Integer> raw = new CloseCountingSource<>(List.of(10, 20, 30));

        ints(1).zip(LazyEnumerable.from(kept).keepOpen(), PAIR);
        ints(1).zip(raw, PAIR);

        assertEquals(0, kept.closeCount());
        assertEquals(0, raw.closeCount());
    }

    @Test
    void aThrowingCombinerClosesTheLazyOtherOnceAndKeepsItsError() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(10, 20, 30));
        IllegalStateException failure = new IllegalStateException("combiner");

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> ints(1, 2).<Integer, String>zip(LazyEnumerable.from(source), (a, b) -> {
                    throw failure;
                }));

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
    }

    @Test
    void anEmptyReceiverStillClosesALazyOtherOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(10, 20));

        List<String> result = ints().zip(LazyEnumerable.from(source), PAIR);

        assertEquals(List.of(), result);
        assertEquals(1, source.iteratorCalls());
        assertEquals(1, source.closeCount());
    }

    @Test
    void aFailingCloseOfALazyOtherWithItemsLeftIsThrownOnce() {
        IllegalStateException failure = new IllegalStateException("close");
        CloseCountingSource<Integer> source =
                new CloseCountingSource<>(List.of(10, 20, 30), failure);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> ints(1).zip(LazyEnumerable.from(source), PAIR));

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
    }
}
