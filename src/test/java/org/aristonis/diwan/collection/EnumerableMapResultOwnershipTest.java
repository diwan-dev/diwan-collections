// --- about start ---
// desc: Tests that every keyed result is the library's own read-only map, on maps and lists.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.MapFixtures.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class EnumerableMapResultOwnershipTest {

    private static final String READ_ONLY_MESSAGE = "read-only";

    private static EnumerableMap<String, Integer> mapReceiver() {
        return EnumerableMap.of(mapOf("b", 2, "a", 1, "c", 3));
    }

    private static EnumerableList<String> listReceiver() {
        return EnumerableList.make("bb", "a", "ccc", "a");
    }

    @SuppressWarnings("unchecked")
    private static void assertOwnedResult(Object receiver, Supplier<Object> copyOfReceiver,
            Supplier<EnumerableMap<?, ?>> operation) {
        Object before = copyOfReceiver.get();

        EnumerableMap<?, ?> result = operation.get();

        assertNotSame(receiver, result);
        assertSame(result, EnumerableMap.of(result));
        assertSame(result, EnumerableMap.adopt(result));
        Map<Object, Object> writable = (Map<Object, Object>) result;
        UnsupportedOperationException thrown = assertThrows(
                UnsupportedOperationException.class, () -> writable.put("x", "y"));
        assertEquals(READ_ONLY_MESSAGE, thrown.getMessage());
        assertEquals(before, copyOfReceiver.get());
    }

    private static void assertMapResultOwned(
            java.util.function.Function<EnumerableMap<String, Integer>, EnumerableMap<?, ?>> op) {
        EnumerableMap<String, Integer> receiver = mapReceiver();
        assertOwnedResult(receiver, () -> new LinkedHashMap<>(receiver),
                () -> op.apply(receiver));
    }

    private static void assertListResultOwned(
            java.util.function.Function<EnumerableList<String>, EnumerableMap<?, ?>> op) {
        EnumerableList<String> receiver = listReceiver();
        assertOwnedResult(receiver, () -> new ArrayList<>(receiver),
                () -> op.apply(receiver));
    }

    @Test
    void mapFlipReturnsTheLibrarysReadOnlyCopy() {
        assertMapResultOwned(EnumerableMap::flip);
    }

    @Test
    void mapSortKeysReturnsTheLibrarysReadOnlyCopy() {
        assertMapResultOwned(EnumerableMap::sortKeys);
    }

    @Test
    void mapOnlyReturnsTheLibrarysReadOnlyCopy() {
        assertMapResultOwned(m -> m.only(asList("a", "c")));
    }

    @Test
    void mapExceptReturnsTheLibrarysReadOnlyCopy() {
        assertMapResultOwned(m -> m.except(asList("a")));
    }

    @Test
    void mapMapWithKeysReturnsTheLibrarysReadOnlyCopy() {
        assertMapResultOwned(m -> m.mapWithKeys(
                (v, k) -> Collections.singletonMap(k + v, v * 10)));
    }

    @Test
    void mapKeyByReturnsTheLibrarysReadOnlyCopy() {
        assertMapResultOwned(m -> m.keyBy((v, k) -> k + v));
    }

    @Test
    void mapGroupByReturnsTheLibrarysReadOnlyCopy() {
        assertMapResultOwned(m -> m.groupBy((v, k) -> v % 2));
    }

    @Test
    void mapCountByReturnsTheLibrarysReadOnlyCopy() {
        assertMapResultOwned(m -> m.countBy((v, k) -> v % 2));
    }

    @Test
    void listFlipReturnsTheLibrarysReadOnlyCopy() {
        assertListResultOwned(EnumerableList::flip);
    }

    @Test
    void listMapWithKeysReturnsTheLibrarysReadOnlyCopy() {
        assertListResultOwned(l -> l.mapWithKeys(
                n -> Collections.singletonMap(n.length(), n)));
    }

    @Test
    void listKeyByReturnsTheLibrarysReadOnlyCopy() {
        assertListResultOwned(l -> l.keyBy(String::length));
    }

    @Test
    void listGroupByReturnsTheLibrarysReadOnlyCopy() {
        assertListResultOwned(l -> l.groupBy(String::length));
    }

    @Test
    void listCountByWithoutFunctionReturnsTheLibrarysReadOnlyCopy() {
        assertListResultOwned(EnumerableList::countBy);
    }

    @Test
    void listCountByWithFunctionReturnsTheLibrarysReadOnlyCopy() {
        assertListResultOwned(l -> l.countBy(String::length));
    }

    @Test
    void anEarlierResultIsUnchangedWhenTheAdoptedSourceChangesAfterwards() {
        Map<String, Integer> source = mapOf("a", 1, "b", 2);
        EnumerableMap<String, Integer> adopted = EnumerableMap.adopt(source);
        EnumerableMap<String, Integer> result = adopted.keyBy((v, k) -> k + v);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a1", 1);
        expected.put("b2", 2);

        source.put("c", 3);
        source.remove("a");

        assertEquals(expected, result);
    }
}
