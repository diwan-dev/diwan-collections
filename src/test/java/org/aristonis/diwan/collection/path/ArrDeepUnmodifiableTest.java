// --- about start ---
// desc: Tests Arr.deepUnmodifiable: a read-only cover that reads through to the source, guards
//   every nested map and list on every way of reaching it and copies nothing.
// outline: equality, refused changes, live source, cover of a cover, keys and lookups, leaves,
//   derived results, path members over a cover, linked and indexed lists, JSON
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.RandomAccess;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.junit.jupiter.api.Test;

final class ArrDeepUnmodifiableTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private static Map<String, Object> sample() {
        return PathFixtures.map(
                "m", PathFixtures.map("k", PathFixtures.map("x", 1)),
                "l", PathFixtures.list(PathFixtures.map("y", 2), PathFixtures.list(3)));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object node) {
        return (Map<String, Object>) node;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object node) {
        return (List<Object>) node;
    }

    private static void assertAllFullyReadOnly(Iterable<?> nodes) {
        int seen = 0;
        for (Object node : nodes) {
            PathFixtures.assertFullyReadOnly(node);
            seen++;
        }
        assertTrue(seen > 0, "no node reached");
    }

    @Test
    void equalsTheSourceBothWaysWithTheSameHashCode() {
        Map<String, Object> map = sample();
        List<Object> list = PathFixtures.list(sample(), PathFixtures.list(1));

        EnumerableMap<String, Object> safeMap = Arr.deepUnmodifiable(map);
        EnumerableList<Object> safeList = Arr.deepUnmodifiable(list);

        assertTrue(safeMap.equals(map));
        assertTrue(map.equals(safeMap));
        assertEquals(map.hashCode(), safeMap.hashCode());
        assertTrue(safeList.equals(list));
        assertTrue(list.equals(safeList));
        assertEquals(list.hashCode(), safeList.hashCode());
    }

    @Test
    void refusesChangesToEveryNodeReachedThroughAMap() {
        Map<String, Object> safe = Arr.deepUnmodifiable(sample());
        assertEquals(sample(), safe);

        PathFixtures.assertFullyReadOnly(safe);
        PathFixtures.assertFullyReadOnly(safe.get("m"));
        PathFixtures.assertFullyReadOnly(asMap(safe.get("m")).get("k"));
        PathFixtures.assertFullyReadOnly(safe.getOrDefault("l", null));
        assertAllFullyReadOnly(safe.values());
        assertAllFullyReadOnly(safe.entrySet().stream()
                .map(Map.Entry::getValue).collect(Collectors.toList()));
        List<Object> visited = new ArrayList<>();
        safe.forEach((key, value) -> visited.add(value));
        assertAllFullyReadOnly(visited);
        for (Object entry : safe.entrySet().toArray()) {
            PathFixtures.assertFullyReadOnly(((Map.Entry<?, ?>) entry).getValue());
        }
    }

    @Test
    void refusesChangesToEveryNodeReachedThroughAList() {
        List<Object> source = asList(sample().get("l"));
        List<Object> safe = Arr.deepUnmodifiable(source);
        assertEquals(source, safe);

        PathFixtures.assertFullyReadOnly(safe);
        PathFixtures.assertFullyReadOnly(safe.get(0));
        PathFixtures.assertFullyReadOnly(safe.get(1));
        assertAllFullyReadOnly(safe);
        List<Object> forward = new ArrayList<>();
        safe.listIterator().forEachRemaining(forward::add);
        assertAllFullyReadOnly(forward);
        ListIterator<Object> fromOne = safe.listIterator(1);
        PathFixtures.assertFullyReadOnly(fromOne.next());
        PathFixtures.assertFullyReadOnly(fromOne.previous());
        assertAllFullyReadOnly(safe.subList(0, 2));
        PathFixtures.assertFullyReadOnly(safe.subList(1, 2).get(0));
        assertAllFullyReadOnly(safe.stream().collect(Collectors.toList()));
        assertAllFullyReadOnly(List.of(safe.toArray()));
        assertThrows(UnsupportedOperationException.class,
                () -> safe.listIterator().add("v"));
    }

    @Test
    void readsThroughToTheSourceAndLeavesItChangeable() {
        Map<String, Object> source = sample();
        Map<String, Object> safe = Arr.deepUnmodifiable(source);
        assertEquals(sample(), source);

        source.put("new", 1);
        asMap(source.get("m")).put("k", 2);

        assertEquals(1, safe.get("new"));
        assertEquals(2, asMap(safe.get("m")).get("k"));
    }

    @Test
    void aCoverGivenAgainComesBackAsTheSameInstance() {
        Map<String, Object> safeMap = Arr.deepUnmodifiable(sample());
        List<Object> safeList = Arr.deepUnmodifiable(PathFixtures.list(1));
        Map<String, Object> plain = PathFixtures.map("m", safeMap, "l", safeList);

        assertSame(safeMap, Arr.deepUnmodifiable(safeMap));
        assertSame(safeList, Arr.deepUnmodifiable(safeList));
        assertSame(safeMap, Arr.deepUnmodifiable(plain).get("m"));
        assertSame(safeList, Arr.deepUnmodifiable(plain).get("l"));
    }

    @Test
    void guardsTheNestedValuesOfALibraryCopy() {
        Map<String, Object> source = PathFixtures.map("l", PathFixtures.list(1));

        Map<String, Object> safe = Arr.deepUnmodifiable(EnumerableMap.of(source));

        PathFixtures.assertFullyReadOnly(safe.get("l"));
    }

    @Test
    void tellsAStoredNullFromAMissingKey() {
        Map<String, Object> source = PathFixtures.map("n", null);
        source.put(null, "under null");

        Map<String, Object> safe = Arr.deepUnmodifiable(source);

        assertNull(safe.get("n"));
        assertNull(safe.get("missing"));
        assertTrue(safe.containsKey("n"));
        assertFalse(safe.containsKey("missing"));
        assertNull(safe.getOrDefault("n", "other"));
        assertEquals("other", safe.getOrDefault("missing", "other"));
        assertEquals("under null", safe.get(null));
    }

    @Test
    void keepsTheLookupOfAComparatorMap() {
        TreeMap<String, Object> source = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        source.put("Key", PathFixtures.map("a", 1));

        Map<String, Object> safe = Arr.deepUnmodifiable(source);

        assertTrue(safe.containsKey("KEY"));
        assertEquals(PathFixtures.map("a", 1), safe.get("key"));
    }

    @Test
    void readsAMapThatContainsItselfLevelByLevel() {
        Map<String, Object> source = PathFixtures.map();
        source.put("self", source);

        assertTimeoutPreemptively(TIMEOUT, () -> {
            Object node = Arr.deepUnmodifiable(source);
            for (int i = 0; i < 3; i++) {
                node = asMap(node).get("self");
                assertInstanceOf(EnumerableMap.class, node);
            }
        });
    }

    @Test
    void theCallReadsNothing() {
        PathFixtures.CountingMap inner = PathFixtures.counting(PathFixtures.map("a", 1));
        PathFixtures.CountingMap outer = PathFixtures.counting(PathFixtures.map("x", inner));

        Arr.deepUnmodifiable(outer);

        for (PathFixtures.CountingMap map : List.of(inner, outer)) {
            assertEquals(0, map.entrySetCalls());
            assertEquals(0, map.getCalls());
            assertEquals(0, map.containsKeyCalls());
        }
    }

    @Test
    void storesLeavesAsTheSameObjectAndDoesNotGuardASet() {
        PathFixtures.Plain plain = new PathFixtures.Plain("p");
        Set<Object> set = new HashSet<>();
        int[] array = {1};
        Map<String, Object> source = PathFixtures.map(
                "plain", plain, "set", set, "array", array);

        Map<String, Object> safe = Arr.deepUnmodifiable(source);

        assertSame(plain, safe.get("plain"));
        assertSame(set, safe.get("set"));
        assertSame(array, safe.get("array"));
        asSet(safe.get("set")).add("v");
        assertEquals(Set.of("v"), set);
    }

    @SuppressWarnings("unchecked")
    private static Set<Object> asSet(Object leaf) {
        return (Set<Object>) leaf;
    }

    @Test
    void derivedResultsStillRefuseChangesToNestedValues() {
        List<Object> list = PathFixtures.list(PathFixtures.map("a", 1));
        EnumerableList<Object> safeList = Arr.deepUnmodifiable(list);
        EnumerableMap<String, Object> safeMap = Arr.deepUnmodifiable(sample());

        assertAllFullyReadOnly(safeList.filter(item -> true));
        assertAllFullyReadOnly(safeList.map(item -> item));
        assertAllFullyReadOnly(safeMap.only(List.of("m", "l")).values());
        assertAllFullyReadOnly(safeMap.values());
    }

    @Test
    void pathMembersOverACoverStillRefuseChangesToNestedValues() {
        Map<String, Object> safe = Arr.deepUnmodifiable(sample());

        PathFixtures.assertFullyReadOnly(Arr.get(safe, "m.k", null));
        assertAllFullyReadOnly(asList(Arr.dataGet(safe, "l.*", null)));
        Map<String, Object> written = Arr.set(safe, "new", 1);
        PathFixtures.assertFullyReadOnly(written.get("m"));
        PathFixtures.assertFullyReadOnly(written.get("l"));
        Map<String, Object> removed = asMap(Arr.dataForget(safe, "l.1"));
        PathFixtures.assertFullyReadOnly(removed.get("m"));
        PathFixtures.assertFullyReadOnly(asList(removed.get("l")).get(0));
    }

    @Test
    void isRandomAccessOnlyWhenTheSourceIs() {
        List<Object> indexed = PathFixtures.list(PathFixtures.list(1));
        List<Object> linked = new LinkedList<>(indexed);

        assertInstanceOf(RandomAccess.class, Arr.deepUnmodifiable(indexed));
        assertInstanceOf(RandomAccess.class, Arr.deepUnmodifiable(linked).get(0));
        assertFalse(Arr.deepUnmodifiable(linked) instanceof RandomAccess);
    }

    @Test
    void aCoverOfADeepCopyNeitherFollowsTheDataNorAcceptsChanges() {
        Map<String, Object> data = sample();
        Map<String, Object> safe = Arr.deepUnmodifiable(Arr.deepCopy(data));

        data.put("new", 1);
        asMap(data.get("m")).put("new", 1);
        asMap(asMap(data.get("m")).get("k")).put("x", 9);
        asList(data.get("l")).add(9);

        assertEquals(sample(), safe);
        PathFixtures.assertFullyReadOnly(safe);
        PathFixtures.assertFullyReadOnly(asMap(safe.get("m")).get("k"));
        PathFixtures.assertFullyReadOnly(asList(safe.get("l")).get(1));
    }

    @Test
    void walksALinkedListWithoutReadingByIndex() {
        GetCountingList source = new GetCountingList();
        source.add(PathFixtures.map("a", 1));
        source.add(2);
        List<Object> expected = PathFixtures.list(PathFixtures.map("a", 1), 2);

        List<Object> safe = Arr.deepUnmodifiable(source);
        List<Object> looped = new ArrayList<>();
        for (Object item : safe) {
            looped.add(item);
        }

        assertEquals(expected, looped);
        ListIterator<Object> items = safe.listIterator(2);
        assertEquals(2, items.previous());
        assertTrue(safe.equals(expected));
        assertEquals(expected.hashCode(), safe.hashCode());
        assertEquals(expected, safe.stream().collect(Collectors.toList()));
        assertEquals(0, source.getCalls);
    }

    @Test
    void writesTheSameCompactJsonAsALibraryCopy() {
        Map<String, Object> source = sample();

        assertEquals(EnumerableMap.of(source).toJson(), Arr.deepUnmodifiable(source).toJson());
        List<Object> list = asList(source.get("l"));
        assertEquals(EnumerableList.of(list).toJson(), Arr.deepUnmodifiable(list).toJson());
    }

    @Test
    void writesNestedCoversCompactInPrettyJson() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("m", PathFixtures.map("a", 1, "b", 2));

        String pretty = Arr.deepUnmodifiable(source).toPrettyJson();

        assertTrue(pretty.contains("{\"a\":1,\"b\":2}"), pretty);
    }

    private static final class GetCountingList extends LinkedList<Object> {

        private static final long serialVersionUID = 1L;

        private int getCalls;

        @Override
        public Object get(int index) {
            getCalls++;
            return super.get(index);
        }
    }
}
