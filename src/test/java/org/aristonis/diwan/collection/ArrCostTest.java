// --- about start ---
// desc: Tests that Arr reads each node of a path once per step, copies only the nodes on a
//   written path, and iterates each map once in dot and undot.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.aristonis.diwan.collection.PathFixtures.CountingMap;
import org.junit.jupiter.api.Test;

class ArrCostTest {

    private static final String PATH = "a.b.c.d.e";
    private static final String LEAF = "leaf";
    private static final int DEPTH = 5;
    private static final int ROOT_MAX_GETS = 2;
    private static final int NODE_MAX_GETS = 1;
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

    private static void assertReadBounds(Chain chain) {
        for (int level = 0; level < DEPTH; level++) {
            CountingMap node = chain.pathNodes[level];
            int maxGets = level == 0 ? ROOT_MAX_GETS : NODE_MAX_GETS;
            assertTrue(node.getCalls() <= maxGets, "gets at level " + level);
            assertTrue(node.containsKeyCalls() <= 1, "containsKey at level " + level);
            assertEquals(0, node.entrySetCalls(), "entrySet at level " + level);
        }
        assertOffPathUntouched(chain);
    }

    @Test
    void getReadsEachNodeAtMostOncePerStepAndNeverIterates() {
        Chain chain = new Chain();

        Object result = Arr.get(chain.root(), PATH, null);

        assertEquals(LEAF, result);
        assertReadBounds(chain);
    }

    @Test
    void hasReadsEachNodeAtMostOncePerStepAndNeverIterates() {
        Chain chain = new Chain();

        boolean result = Arr.has(chain.root(), PATH);

        assertTrue(result);
        assertReadBounds(chain);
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
    void dotIteratesEachNestedMapExactlyOnce() {
        CountingMap inner = PathFixtures.counting(PathFixtures.map("c", 1, "d", 2));
        CountingMap middle = PathFixtures.counting(PathFixtures.map("b", inner, "e", 3));
        CountingMap root = PathFixtures.counting(PathFixtures.map("a", middle, "f", 4));

        Object result = Arr.dot(root);

        assertEquals(PathFixtures.map("a.b.c", 1, "a.b.d", 2, "a.e", 3, "f", 4), result);
        assertEquals(1, root.entrySetCalls());
        assertEquals(1, middle.entrySetCalls());
        assertEquals(1, inner.entrySetCalls());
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
