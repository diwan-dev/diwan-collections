// --- about start ---
// desc: Tests that values() returns a new read-only list in map order, copied from the map.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import org.junit.jupiter.api.Test;

class EnumerableMapValuesTest {

    private static final String READ_ONLY_MESSAGE = "read-only";

    private static void assertReadOnly(EnumerableList<Integer> list) {
        UnsupportedOperationException thrown = assertThrows(UnsupportedOperationException.class,
                () -> list.add(4));

        assertEquals(READ_ONLY_MESSAGE, thrown.getMessage());
    }

    @Test
    void valuesOfAMapReturnsTheValuesInKeyOrder() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.mapOf("a", 1, "b", 2, "c", 3));

        EnumerableList<Integer> result = map.values();

        assertEquals(Arrays.asList(1, 2, 3), result);
    }

    @Test
    void valuesIsAnEnumerableListAssignableToTheEnumerableListType() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.mapOf("a", 1, "b", 2, "c", 3));

        EnumerableList<Integer> result = map.values();

        assertTrue(result instanceof EnumerableList<?>);
    }

    @Test
    void valuesHasOneEntryPerMapEntry() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.mapOf("a", 1, "b", 2, "c", 3));

        EnumerableList<Integer> result = map.values();

        assertEquals(3, result.size());
    }

    @Test
    void valuesFollowTheOrderOfAReorderedMap() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.mapOf("c", 3, "a", 1, "b", 2));

        EnumerableList<Integer> result = map.values();

        assertEquals(Arrays.asList(3, 1, 2), result);
    }

    @Test
    void valuesKeepsDuplicateValues() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.mapOf("a", 1, "b", 1));

        EnumerableList<Integer> result = map.values();

        assertEquals(Arrays.asList(1, 1), result);
    }

    @Test
    void valuesKeepsNullValues() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.mapOf("a", null, "b", 2));

        EnumerableList<Integer> result = map.values();

        assertEquals(Arrays.asList(null, 2), result);
    }

    @Test
    void valuesOfAnEmptyMapIsAnEmptyList() {
        EnumerableMap<String, Integer> map = EnumerableMap.empty();

        EnumerableList<Integer> result = map.values();

        assertTrue(result.isEmpty());
    }

    @Test
    void valuesCalledTwiceOnACopiedMapReturnsTwoEqualListsThatAreDifferentInstances() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.mapOf("a", 1, "b", 2, "c", 3));

        EnumerableList<Integer> first = map.values();
        EnumerableList<Integer> second = map.values();

        assertNotSame(first, second);
        assertEquals(first, second);
    }

    @Test
    void valuesCalledTwiceOnAnAdoptedMapReturnsTwoDifferentInstances() {
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(
                MapFixtures.mapOf("a", 1, "b", 2, "c", 3));

        EnumerableList<Integer> first = map.values();
        EnumerableList<Integer> second = map.values();

        assertNotSame(first, second);
    }

    @Test
    void valuesOfACopiedMapIsReadOnly() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.mapOf("a", 1, "b", 2, "c", 3));

        assertReadOnly(map.values());
    }

    @Test
    void valuesOfAnAdoptedMapIsReadOnlyOnEveryCall() {
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(
                MapFixtures.mapOf("a", 1, "b", 2, "c", 3));

        assertReadOnly(map.values());
        assertReadOnly(map.values());
    }

    @Test
    void valuesIsASnapshotThatIgnoresLaterPutsOnTheAdoptedSource() {
        LinkedHashMap<String, Integer> source = MapFixtures.mapOf("a", 1, "b", 2);
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(source);
        EnumerableList<Integer> before = map.values();

        source.put("c", 3);

        assertEquals(Arrays.asList(1, 2), before);
    }

    @Test
    void adoptedMapValuesHaveTheSameContentAsCopiedMapValues() {
        EnumerableList<Integer> copied = EnumerableMap.of(
                MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3)).values();

        EnumerableList<Integer> adopted = EnumerableMap.adopt(
                MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3)).values();

        assertEquals(copied, adopted);
    }

    @Test
    void valuesSupportsSortByLikeAnyEnumerableList() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(
                MapFixtures.mapOf("a", 3, "b", 1, "c", 2));

        EnumerableList<Integer> sorted = map.values().sortedBy(v -> v);

        assertEquals(Arrays.asList(1, 2, 3), sorted);
    }
}
