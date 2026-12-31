// --- about start ---
// desc: Tests Arr.deepCopy: a changeable copy of every map and list that keeps keys, order,
//   leaves, shared nodes and loops, reads each map once and does not recurse.
// outline: content and independence, order and keys, leaves, shared nodes and loops, deep and
//   wide trees, roots, covers as input
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.aristonis.diwan.collection.EnumerableMap;
import org.junit.jupiter.api.Test;

final class ArrDeepCopyTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final int CHAIN_LENGTH = 100_000;
    private static final int DOUBLED_LEVELS = 30;

    private static Map<String, Object> sample() {
        return PathFixtures.map(
                "a", PathFixtures.map(
                        "b", PathFixtures.list(1, PathFixtures.map("c", "d")),
                        "e", "f"),
                "g", 2);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object node) {
        return (Map<String, Object>) node;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object node) {
        return (List<Object>) node;
    }

    private static Map<String, Object> doubled() {
        Map<String, Object> node = PathFixtures.map();
        for (int level = 0; level < DOUBLED_LEVELS; level++) {
            node = PathFixtures.map("a", node, "b", node);
        }
        return node;
    }

    private static int distinctNodes(Object root) {
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Object> pending = new ArrayList<>();
        pending.add(root);
        while (!pending.isEmpty()) {
            Object node = pending.remove(pending.size() - 1);
            if (node instanceof Map<?, ?> map && seen.add(node)) {
                pending.addAll(map.values());
            }
        }
        return seen.size();
    }

    @Test
    void copiesEveryMapAndListIntoNewLinkedHashMapsAndArrayLists() {
        Map<String, Object> source = sample();

        Map<String, Object> copy = Arr.deepCopy(source);

        assertEquals(sample(), copy);
        assertEquals(LinkedHashMap.class, copy.getClass());
        assertNotSame(source, copy);
        Map<String, Object> a = asMap(copy.get("a"));
        assertEquals(LinkedHashMap.class, a.getClass());
        assertNotSame(source.get("a"), a);
        List<Object> b = asList(a.get("b"));
        assertEquals(ArrayList.class, b.getClass());
        assertNotSame(asMap(source.get("a")).get("b"), b);
        assertEquals(LinkedHashMap.class, b.get(1).getClass());
        assertNotSame(asList(asMap(source.get("a")).get("b")).get(1), b.get(1));
    }

    @Test
    void sourceChangesAfterTheCallDoNotReachTheCopy() {
        Map<String, Object> source = sample();
        Map<String, Object> copy = Arr.deepCopy(source);

        source.put("g", 9);
        asMap(source.get("a")).put("e", 9);
        asList(asMap(source.get("a")).get("b")).add(9);
        asMap(asList(asMap(source.get("a")).get("b")).get(1)).put("c", 9);

        assertEquals(sample(), copy);
    }

    @Test
    void changesToTheCopyDoNotReachTheSource() {
        Map<String, Object> source = sample();
        Map<String, Object> copy = Arr.deepCopy(source);

        copy.put("g", 9);
        asMap(copy.get("a")).put("e", 9);
        asList(asMap(copy.get("a")).get("b")).add(9);
        asMap(asList(asMap(copy.get("a")).get("b")).get(1)).put("c", 9);

        assertEquals(sample(), source);
    }

    @Test
    void keepsTheIterationOrderOfTheSource() {
        Map<String, Object> linked = PathFixtures.map("z", 1, "a", 2, "m", 3);
        TreeMap<String, Object> reversed = new TreeMap<>(Collections.reverseOrder());
        reversed.putAll(linked);

        assertEquals(List.of("z", "a", "m"), new ArrayList<>(Arr.deepCopy(linked).keySet()));
        assertEquals(List.of("z", "m", "a"), new ArrayList<>(Arr.deepCopy(reversed).keySet()));
    }

    @Test
    void keepsNullsFalsyValuesAndEmptyContainers() {
        Map<String, Object> source = PathFixtures.map(
                "null", null, "text", "", "zero", 0, "flag", false,
                "map", PathFixtures.map(), "list", PathFixtures.list());
        source.put(null, "under null");

        Map<String, Object> copy = Arr.deepCopy(source);

        assertEquals(source, copy);
        assertTrue(copy.containsKey("null"));
        assertNull(copy.get("null"));
        assertEquals("under null", copy.get(null));
        assertNotSame(source.get("map"), copy.get("map"));
        assertNotSame(source.get("list"), copy.get("list"));
    }

    @Test
    void keepsKeysOfDifferentTypesApart() {
        Map<Object, Object> source = new LinkedHashMap<>();
        source.put(1, "int");
        source.put(1L, "long");
        source.put("1", "text");

        Map<Object, Object> copy = Arr.deepCopy(source);

        assertEquals(source, copy);
        assertEquals(3, copy.size());
    }

    @Test
    void storesLeavesAsTheSameObjectWithoutCallingThem() {
        PathFixtures.Plain plain = new PathFixtures.Plain("p");
        Set<Object> set = new HashSet<>();
        int[] array = {1};
        PathFixtures.Exploding exploding = new PathFixtures.Exploding();
        Map<String, Object> source = PathFixtures.map(
                "plain", plain, "set", set, "array", array,
                "list", PathFixtures.list(exploding));

        Map<String, Object> copy = Arr.deepCopy(source);

        assertSame(plain, copy.get("plain"));
        assertSame(set, copy.get("set"));
        assertSame(array, copy.get("array"));
        assertTrue(asList(copy.get("list")).get(0) == exploding);
    }

    @Test
    void oneListReachedTwiceIsOneListInTheCopy() {
        List<Object> shared = PathFixtures.list(1);
        Map<String, Object> source = PathFixtures.map(
                "x", shared, "y", shared,
                "p", PathFixtures.list(2), "q", PathFixtures.list(2));

        Map<String, Object> copy = Arr.deepCopy(source);

        assertSame(copy.get("x"), copy.get("y"));
        assertNotSame(shared, copy.get("x"));
        assertNotSame(copy.get("p"), copy.get("q"));
    }

    @Test
    void aMapThatContainsItselfGivesACopyThatContainsItself() {
        Map<String, Object> source = PathFixtures.map();
        source.put("self", source);

        assertTimeoutPreemptively(TIMEOUT, () -> {
            Map<String, Object> copy = Arr.deepCopy(source);

            assertTrue(copy != source);
            assertTrue(copy.get("self") == copy);
        });
    }

    @Test
    void aListThatContainsItselfGivesACopyThatContainsItself() {
        List<Object> source = PathFixtures.list();
        source.add(source);

        assertTimeoutPreemptively(TIMEOUT, () -> {
            List<Object> copy = Arr.deepCopy(source);

            assertTrue(copy != source);
            assertTrue(copy.get(0) == copy);
        });
    }

    @Test
    void aLoopThroughAListClosesOnTheCopiedNodes() {
        Map<String, Object> source = PathFixtures.map();
        source.put("l", PathFixtures.list(source));

        assertTimeoutPreemptively(TIMEOUT, () -> {
            Map<String, Object> copy = Arr.deepCopy(source);

            assertTrue(copy.get("l") != source.get("l"));
            assertTrue(asList(copy.get("l")).get(0) == copy);
        });
    }

    @Test
    void copiesAVeryDeepChainWithoutOverflowingTheStack() {
        Map<String, Object> source = PathFixtures.map();
        for (int i = 0; i < CHAIN_LENGTH; i++) {
            source = PathFixtures.map("n", source);
        }
        Map<String, Object> deep = source;

        assertTimeoutPreemptively(TIMEOUT, () -> {
            Object original = deep;
            Object copy = Arr.deepCopy(deep);
            int depth = 0;
            while (!((Map<?, ?>) original).isEmpty()) {
                assertTrue(original != copy);
                original = ((Map<?, ?>) original).get("n");
                copy = ((Map<?, ?>) copy).get("n");
                depth++;
            }
            assertEquals(CHAIN_LENGTH, depth);
            assertTrue(((Map<?, ?>) copy).isEmpty());
        });
    }

    @Test
    void sharedLevelsDoNotGrowInTheCopy() {
        Map<String, Object> source = doubled();

        assertTimeoutPreemptively(TIMEOUT,
                () -> assertEquals(DOUBLED_LEVELS + 1, distinctNodes(Arr.deepCopy(source))));
    }

    @Test
    void aListRootGivesAList() {
        List<Object> source = PathFixtures.list(PathFixtures.map("a", 1));

        List<Object> copy = Arr.deepCopy(source);

        assertEquals(source, copy);
        assertNotSame(source.get(0), copy.get(0));
    }

    @Test
    void emptyRootsGiveNewChangeableContainers() {
        Map<String, Object> map = Collections.emptyMap();
        List<Object> list = Collections.emptyList();

        Map<String, Object> mapCopy = Arr.deepCopy(map);
        List<Object> listCopy = Arr.deepCopy(list);
        mapCopy.put("a", 1);
        listCopy.add(1);

        assertEquals(1, mapCopy.size());
        assertEquals(1, listCopy.size());
    }

    @Test
    void readOnlyLibraryRootsGiveChangeableCopiesAtEveryLevel() {
        List<Map<String, Object>> roots = List.of(
                EnumerableMap.of(sample()),
                EnumerableMap.adopt(sample()),
                Arr.deepUnmodifiable(sample()));

        for (Map<String, Object> root : roots) {
            Map<String, Object> copy = Arr.deepCopy(root);

            copy.put("g", 9);
            asMap(copy.get("a")).put("e", 9);
            asList(asMap(copy.get("a")).get("b")).add(9);
            asMap(asList(asMap(copy.get("a")).get("b")).get(1)).put("c", 9);
            assertEquals(sample(), root);
        }
    }

    @Test
    void readsEachMapOnce() {
        PathFixtures.CountingMap inner = PathFixtures.counting(PathFixtures.map("a", 1));
        PathFixtures.CountingMap outer = PathFixtures.counting(
                PathFixtures.map("x", inner, "y", inner));

        Arr.deepCopy(outer);

        for (PathFixtures.CountingMap map : List.of(inner, outer)) {
            assertEquals(1, map.entrySetCalls());
            assertEquals(0, map.getCalls());
            assertEquals(0, map.containsKeyCalls());
        }
    }

    @Test
    void aCoverOfAMapThatContainsItselfGivesAClosedLoop() {
        Map<String, Object> source = PathFixtures.map();
        source.put("self", source);

        assertTimeoutPreemptively(TIMEOUT, () -> {
            Map<String, Object> copy = Arr.deepCopy(Arr.deepUnmodifiable(source));

            assertTrue(copy.get("self") == copy);

            Map<String, Object> wrapped = Arr.deepCopy(
                    EnumerableMap.of(Arr.deepUnmodifiable(source)));
            Map<String, Object> looped = asMap(wrapped.get("self"));
            assertTrue(looped.get("self") == looped);
        });
    }

    @Test
    void coversOfSharedLevelsDoNotGrowInTheCopy() {
        Map<String, Object> source = doubled();

        assertTimeoutPreemptively(TIMEOUT, () -> {
            Map<String, Object> cover = Arr.deepUnmodifiable(source);

            assertEquals(DOUBLED_LEVELS + 1, distinctNodes(Arr.deepCopy(cover)));
            assertEquals(DOUBLED_LEVELS + 1,
                    distinctNodes(Arr.deepCopy(EnumerableMap.of(cover))));
        });
    }
}
