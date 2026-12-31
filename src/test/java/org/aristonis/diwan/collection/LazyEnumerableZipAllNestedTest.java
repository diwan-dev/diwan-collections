// --- about start ---
// desc: Tests nested zipAll and how zipAll ends a view other and leaves a raw closeable other open.
// outline: nestedZip*, viewOther*, rawOther*, keepOpenZip*, takeZeroZip*, twoPassesOfOneSource
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.junit.jupiter.api.Test;

class LazyEnumerableZipAllNestedTest {

    private static final BiFunction<String, String, String> JOIN = (x, y) -> x + y;

    private static final BiFunction<String, String, String> BOOM = (x, y) -> {
        throw new IllegalStateException("boom");
    };

    private static CloseCountingSource<String> source(String... items) {
        return new CloseCountingSource<>(Arrays.asList(items));
    }

    @Test
    void nestedZipClosesEachSourceOnceOnTakeOne() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");
        CloseCountingSource<String> c = source("c1", "c2");

        List<String> result = LazyEnumerable.from(a).zipAll(LazyEnumerable.from(b), JOIN)
                .zipAll(LazyEnumerable.from(c), JOIN).take(1).toList();

        assertEquals(Arrays.asList("a1b1c1"), result);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
        assertEquals(1, c.closeCount());
    }

    @Test
    void nestedZipClosesEachSourceOnceAtTheEnd() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");
        CloseCountingSource<String> c = source("c1", "c2");

        List<String> result = LazyEnumerable.from(a).zipAll(LazyEnumerable.from(b), JOIN)
                .zipAll(LazyEnumerable.from(c), JOIN).toList();

        assertEquals(Arrays.asList("a1b1c1", "a2b2c2"), result);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
        assertEquals(1, c.closeCount());
    }

    @Test
    void nestedZipClosesEachSourceOnceWhenTheOuterCombinerThrows() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");
        CloseCountingSource<String> c = source("c1", "c2");
        LazyEnumerable<String> chain = LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), JOIN).zipAll(LazyEnumerable.from(c), BOOM);

        IllegalStateException e = assertThrows(IllegalStateException.class, chain::toList);

        assertEquals("boom", e.getMessage());
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
        assertEquals(1, c.closeCount());
    }

    @Test
    void nestedZipClosesEachSourceOnceWhenTheInnerCombinerThrows() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");
        CloseCountingSource<String> c = source("c1", "c2");
        LazyEnumerable<String> chain = LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), BOOM).zipAll(LazyEnumerable.from(c), JOIN);

        IllegalStateException e = assertThrows(IllegalStateException.class, chain::toList);

        assertEquals("boom", e.getMessage());
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
        assertEquals(1, c.closeCount());
    }

    @Test
    void nestedZipWithKeepOpenOnEverySourceNeverCloses() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");
        CloseCountingSource<String> c = source("c1", "c2");

        List<String> result = LazyEnumerable.from(a).keepOpen()
                .zipAll(LazyEnumerable.from(b).keepOpen(), JOIN)
                .zipAll(LazyEnumerable.from(c).keepOpen(), JOIN).take(1).toList();

        assertEquals(Arrays.asList("a1b1c1"), result);
        assertEquals(0, a.closeCount());
        assertEquals(0, b.closeCount());
        assertEquals(0, c.closeCount());
    }

    @Test
    void nestedZipWithKeepOpenOnTheChainSourceClosesOnlyTheOtherViews() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");
        CloseCountingSource<String> c = source("c1", "c2");

        List<String> result = LazyEnumerable.from(a).keepOpen()
                .zipAll(LazyEnumerable.from(b), JOIN)
                .zipAll(LazyEnumerable.from(c), JOIN).take(1).toList();

        assertEquals(Arrays.asList("a1b1c1"), result);
        assertEquals(0, a.closeCount());
        assertEquals(1, b.closeCount());
        assertEquals(1, c.closeCount());
    }

    @Test
    void viewOtherIsClosedOnceWhenTheOuterChainTakesOne() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");

        List<String> result = LazyEnumerable.from(a).zipAll(LazyEnumerable.from(b), JOIN)
                .take(1).toList();

        assertEquals(Arrays.asList("a1b1"), result);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void viewOtherIsClosedOnceWhenFindFirstStops() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");

        Optional<String> first = LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), JOIN).findFirst();

        assertEquals(Optional.of("a1b1"), first);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void viewOtherIsClosedOnceWhenTheChainSourceEndsFirst() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2", "b3");

        List<String> result = LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), JOIN).toList();

        assertEquals(Arrays.asList("a1b1", "a2b2", "nullb3"), result);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void viewOtherIsClosedOnceWhenItEndsFirst() {
        CloseCountingSource<String> a = source("a1", "a2", "a3");
        CloseCountingSource<String> b = source("b1", "b2");

        List<String> result = LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), JOIN).toList();

        assertEquals(Arrays.asList("a1b1", "a2b2", "a3null"), result);
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void viewOtherIsClosedOnceWhenTheCombinerThrows() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");
        LazyEnumerable<String> chain = LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b), BOOM);

        IllegalStateException e = assertThrows(IllegalStateException.class, chain::toList);

        assertEquals("boom", e.getMessage());
        assertEquals(1, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void viewOtherWithKeepOpenIsNeverClosed() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");

        List<String> result = LazyEnumerable.from(a)
                .zipAll(LazyEnumerable.from(b).keepOpen(), JOIN).take(1).toList();

        assertEquals(Arrays.asList("a1b1"), result);
        assertEquals(1, a.closeCount());
        assertEquals(0, b.closeCount());
    }

    @Test
    void rawCloseableOtherIsNeverClosedOnTakeOne() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> raw = source("r1", "r2");

        List<String> result = LazyEnumerable.from(a).zipAll(raw, JOIN).take(1).toList();

        assertEquals(Arrays.asList("a1r1"), result);
        assertEquals(1, a.closeCount());
        assertEquals(0, raw.closeCount());
    }

    @Test
    void rawCloseableOtherIsNeverClosedByFindFirst() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> raw = source("r1", "r2");

        Optional<String> first = LazyEnumerable.from(a).zipAll(raw, JOIN).findFirst();

        assertEquals(Optional.of("a1r1"), first);
        assertEquals(1, a.closeCount());
        assertEquals(0, raw.closeCount());
    }

    @Test
    void rawCloseableOtherIsNeverClosedAtTheEnd() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> raw = source("r1", "r2");

        List<String> result = LazyEnumerable.from(a).zipAll(raw, JOIN).toList();

        assertEquals(Arrays.asList("a1r1", "a2r2"), result);
        assertEquals(1, a.closeCount());
        assertEquals(0, raw.closeCount());
    }

    @Test
    void rawCloseableOtherIsNeverClosedWhenTheCombinerThrows() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> raw = source("r1", "r2");
        LazyEnumerable<String> chain = LazyEnumerable.from(a).zipAll(raw, BOOM);

        IllegalStateException e = assertThrows(IllegalStateException.class, chain::toList);

        assertEquals("boom", e.getMessage());
        assertEquals(1, a.closeCount());
        assertEquals(0, raw.closeCount());
    }

    @Test
    void keepOpenChainZippedWithAViewClosesOnlyTheOther() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");

        List<String> result = LazyEnumerable.from(a).keepOpen()
                .zipAll(LazyEnumerable.from(b), JOIN).take(1).toList();

        assertEquals(Arrays.asList("a1b1"), result);
        assertEquals(0, a.closeCount());
        assertEquals(1, b.closeCount());
    }

    @Test
    void takeZeroThenZipOpensAndClosesTheChainSourceNever() {
        CloseCountingSource<String> a = source("a1", "a2");
        CloseCountingSource<String> b = source("b1", "b2");

        List<String> result = LazyEnumerable.from(a).take(0)
                .zipAll(LazyEnumerable.from(b), JOIN).toList();

        assertEquals(Arrays.asList("nullb1", "nullb2"), result);
        assertEquals(0, a.iteratorCalls());
        assertEquals(0, a.closeCount());
    }

    @Test
    void zipOfTwoPassesOfOneSourceReadsTwoIndependentPasses() {
        CloseCountingSource<String> a = source("a1", "a2");
        LazyEnumerable<String> view = LazyEnumerable.from(a);

        List<String> result = view.zipAll(view, JOIN).toList();

        assertEquals(Arrays.asList("a1a1", "a2a2"), result);
        assertEquals(2, a.iteratorCalls());
    }
}
