// --- about start ---
// desc: Tests the exact read counts of Arr: one get per node of a path, a containsKey only
//   after a null, one copy per written node, and one iteration per map in dot and undot.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.path.PathFixtures.CountingMap;
import org.junit.jupiter.api.Test;

class ArrCostTest {

    private static final String PATH = "a.b.c.d.e";
    private static final String LEAF = "leaf";
    private static final int DEPTH = 5;
    private static final List<String> KEYS = Arrays.asList("a", "b", "c", "d", "e");

    /** A depth 5 chain of counting maps, each with one counting sibling off the path. */
    private static final class Chain {
        final CountingMap[] pathNodes = new CountingMap[DEPTH];
        final CountingMap[] offPathNodes = new CountingMap[DEPTH];

        Chain() {
            Object child = LEAF;
            for (int level = DEPTH - 1; level >= 0; level--) {
                offPathNodes[level] = PathFixtures.counting(PathFixtures.map("x", "off"));
                pathNodes[level] = PathFixtures.counting(
                        PathFixtures.map(KEYS.get(level), child, "side", offPathNodes[level]));
                child = pathNodes[level];
            }
        }

        CountingMap root() {
            return pathNodes[0];
        }
    }

    private static void assertOffPathUntouched(Chain chain) {
        for (CountingMap node : chain.offPathNodes) {
            assertEquals(0, node.getCalls());
            assertEquals(0, node.containsKeyCalls());
            assertEquals(0, node.entrySetCalls());
        }
    }

    private static void assertPathReads(Chain chain) {
        for (int level = 0; level < DEPTH; level++) {
            CountingMap node = chain.pathNodes[level];
            assertEquals(1, node.getCalls(), "gets at level " + level);
            assertEquals(0, node.containsKeyCalls(), "containsKey at level " + level);
            assertEquals(0, node.entrySetCalls(), "entrySet at level " + level);
        }
        assertOffPathUntouched(chain);
    }

    @Test
    void getReadsEachNodeOnceAndNeverIterates() {
        Chain chain = new Chain();

        Object result = Arr.get(chain.root(), PATH, null);

        assertEquals(LEAF, result);
        assertPathReads(chain);
    }

    @Test
    void hasReadsEachNodeOnceAndNeverIterates() {
        Chain chain = new Chain();

        boolean result = Arr.has(chain.root(), PATH);

        assertTrue(result);
        assertPathReads(chain);
    }

    @Test
    void getAddsOneContainsKeyOnlyWhereTheGetReturnedNull() {
        CountingMap nullHolder = PathFixtures.counting(PathFixtures.map("n", null));
        CountingMap root = PathFixtures.counting(PathFixtures.map("a", nullHolder));

        Object result = Arr.get(root, "a.n", "fallback");

        assertNull(result);
        assertEquals(1, root.getCalls());
        assertEquals(0, root.containsKeyCalls());
        assertEquals(1, nullHolder.getCalls());
        assertEquals(1, nullHolder.containsKeyCalls());
        assertEquals(0, nullHolder.entrySetCalls());
    }

    @Test
    void setCopiesEachPathNodeOnceAndReadsNothingElse() {
        Chain chain = new Chain();

        Arr.set(chain.root(), PATH, "new");

        for (int level = 0; level < DEPTH; level++) {
            CountingMap node = chain.pathNodes[level];
            assertEquals(1, node.entrySetCalls(), "entrySet at level " + level);
            assertEquals(0, node.getCalls(), "gets at level " + level);
            assertEquals(0, node.containsKeyCalls(), "containsKey at level " + level);
        }
        assertOffPathUntouched(chain);
    }

    @Test
    void dotIteratesEveryMapOfTheChainExactlyOnceAndNeverReadsByKey() {
        Chain chain = new Chain();

        Object result = Arr.dot(chain.root());

        assertEquals(DEPTH + 1, ((Map<?, ?>) result).size());
        for (int level = 0; level < DEPTH; level++) {
            assertEquals(1, chain.pathNodes[level].entrySetCalls(), "path level " + level);
            assertEquals(0, chain.pathNodes[level].getCalls(), "path gets " + level);
            assertEquals(1, chain.offPathNodes[level].entrySetCalls(), "side level " + level);
            assertEquals(0, chain.offPathNodes[level].getCalls(), "side gets " + level);
        }
    }

    @Test
    void dotIteratesEachNestedMapExactlyOnce() {
        CountingMap inner = PathFixtures.counting(PathFixtures.map("c", 1, "d", 2));
        CountingMap middle = PathFixtures.counting(PathFixtures.map("b", inner, "e", 3));
        CountingMap root = PathFixtures.counting(PathFixtures.map("a", middle, "f", 4));

        Object result = Arr.dot(root);

        assertEquals(PathFixtures.map("a.b.c", 1, "a.b.d", 2, "a.e", 3, "f", 4), result);
        assertEquals(1, root.entrySetCalls());
        assertEquals(1, middle.entrySetCalls());
        assertEquals(1, inner.entrySetCalls());
        assertEquals(0, root.getCalls() + middle.getCalls() + inner.getCalls());
        assertEquals(0, root.containsKeyCalls() + middle.containsKeyCalls()
                + inner.containsKeyCalls());
    }

    @Test
    void undotIteratesTheInputOnceAndTakesValuesFromTheEntries() {
        CountingMap root = PathFixtures.counting(
                PathFixtures.map("p.a", "one", "p.b", "two", "p.c", "three"));

        Object result = Arr.undot(root);

        assertEquals(PathFixtures.map("p",
                PathFixtures.map("a", "one", "b", "two", "c", "three")), result);
        assertEquals(1, root.entrySetCalls());
        assertEquals(0, root.getCalls());
        assertEquals(0, root.containsKeyCalls());
    }
}
