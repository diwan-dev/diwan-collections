// --- about start ---
// desc: Tests Arr.forget: removing the entry at a dot path (the whole path is never one key),
//   a missing path, list removal with the later elements shifting down, a malformed path and the
//   copy-on-path rule.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.deepCopyOf;
import static org.aristonis.diwan.collection.path.PathFixtures.frozen;
import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.junit.jupiter.api.Test;

class ArrForgetTest {

    @SuppressWarnings("unchecked")
    private static Map<String, ?> frozenMap(Object... keysAndValues) {
        return (Map<String, ?>) frozen(map(keysAndValues));
    }

    private static Object child(Map<String, ?> node, String key) {
        return node.get(key);
    }

    @Test
    void removesTheEntryAtANestedPath() {
        Map<String, ?> input = frozenMap("products", map(
                "desk", map("price", 100, "color", "red"),
                "chair", map("price", 50)));

        EnumerableMap<String, Object> result = Arr.forget(input, "products.desk");

        assertEquals(map("products", map("chair", map("price", 50))), result);
    }

    @Test
    void removesOnlyTheLeafAtADeeperPath() {
        Map<String, ?> input = frozenMap("products", map(
                "desk", map("price", 100, "color", "red"),
                "chair", map("price", 50)));

        EnumerableMap<String, Object> result = Arr.forget(input, "products.desk.price");

        assertEquals(map("products", map(
                "desk", map("color", "red"),
                "chair", map("price", 50))), result);
    }

    @Test
    void removesATopLevelKeyWithoutADot() {
        Map<String, ?> input = frozenMap("a", 1, "b", 2);

        assertEquals(map("b", 2), Arr.forget(input, "a"));
    }

    @Test
    void missingPathReturnsTheInputContent() {
        Map<String, ?> input = frozenMap("a", map("b", 1));

        EnumerableMap<String, Object> result = Arr.forget(input, "a.x.y");

        assertEquals(map("a", map("b", 1)), result);
    }

    @Test
    void missingPathOnALibraryMapReturnsTheSameInstance() {
        EnumerableMap<String, Object> input = EnumerableMap.of(map("a", 1));

        EnumerableMap<String, Object> result = Arr.forget(input, "z.y");

        assertSame(input, result);
    }

    @Test
    void missingPathOnAPlainMapReturnsAnEnumerableMapEqualToIt() {
        Map<String, ?> input = frozenMap("a", 1);

        EnumerableMap<String, Object> result = Arr.forget(input, "z");

        assertEquals(map("a", 1), result);
    }

    @Test
    void theWholePathIsNeverOneKey() {
        Map<String, ?> input = frozenMap("a.b", 1, "c", 2);

        assertEquals(map("a.b", 1, "c", 2), Arr.forget(input, "a.b"));
    }

    @Test
    void dottedKeyStaysAndTheWalkedPathIsRemoved() {
        Map<String, ?> input = frozenMap("a.b", 1, "a", map("b", 2));

        EnumerableMap<String, Object> result = Arr.forget(input, "a.b");

        assertEquals(map("a.b", 1, "a", map()), result);
    }

    @Test
    void emailKeyIsNotRemovedByAPathThatWalksIt() {
        Map<String, ?> input = frozenMap("emails", map("joe@example.com", "x"));

        EnumerableMap<String, Object> result = Arr.forget(input, "emails.joe@example.com");

        assertEquals(map("emails", map("joe@example.com", "x")), result);
    }

    @Test
    void forgetThroughAScalarChangesNothing() {
        Map<String, ?> input = frozenMap("a", 5);

        assertEquals(map("a", 5), Arr.forget(input, "a.b.c"));
    }

    @Test
    void forgetThroughANullChangesNothing() {
        Map<String, ?> input = frozenMap("a", null);

        assertEquals(map("a", null), Arr.forget(input, "a.b"));
    }

    @Test
    void forgetKeepsTheOrderOfTheRemainingKeys() {
        Map<String, ?> input = frozenMap("a", 1, "b", 2, "c", 3, "d", 4);

        EnumerableMap<String, Object> result = Arr.forget(input, "b");

        assertEquals(List.of("a", "c", "d"), new ArrayList<>(result.keySet()));
    }

    @Test
    void forgetRemovesAKeyWhoseValueIsNull() {
        Map<String, ?> input = frozenMap("a", map("b", null, "c", 1));

        assertEquals(map("a", map("c", 1)), Arr.forget(input, "a.b"));
    }

    @Test
    void forgetOfTheLastListElementKeepsAList() {
        Map<String, ?> input = frozenMap("a", list("x", "y", "z"));

        EnumerableMap<String, Object> result = Arr.forget(input, "a.2");

        assertTrue(child(result, "a") instanceof EnumerableList);
        assertEquals(list("x", "y"), child(result, "a"));
    }

    @Test
    void forgetOfAMiddleListElementShiftsTheLaterOnes() {
        Map<String, ?> input = frozenMap("a", list("x", "y", "z"));

        EnumerableMap<String, Object> result = Arr.forget(input, "a.1");

        assertTrue(child(result, "a") instanceof EnumerableList);
        assertEquals(list("x", "z"), child(result, "a"));
        assertNull(Arr.get(result, "a.2", null));
    }

    @Test
    void forgetOfAnIndexPastTheEndChangesNothing() {
        Map<String, ?> input = frozenMap("a", list("x", "y"));

        assertEquals(map("a", list("x", "y")), Arr.forget(input, "a.5"));
    }

    @Test
    void emptySegmentInAStringPathThrowsMalformed() {
        Map<String, ?> input = frozenMap("a", 1);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.forget(input, "a..b"));

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertEquals("forget", error.context().get("member"));
        assertFalse(error.getMessage().contains("a..b"));
    }

    @Test
    void forgetOfTheFirstListElementShiftsTheRest() {
        Map<String, ?> input = frozenMap("a", list("x", "y", "z"));

        EnumerableMap<String, Object> result = Arr.forget(input, "a.0");

        assertTrue(child(result, "a") instanceof EnumerableList);
        assertEquals(list("y", "z"), child(result, "a"));
    }

    @Test
    void forgetOfTheOnlyListElementGivesAnEmptyList() {
        Map<String, ?> input = frozenMap("a", list("x"));

        EnumerableMap<String, Object> result = Arr.forget(input, "a.0");

        assertTrue(child(result, "a") instanceof EnumerableList);
        assertTrue(((List<?>) child(result, "a")).isEmpty());
    }

    @Test
    void forgetOfBothElementsOfATwoElementListGivesAnEmptyList() {
        Map<String, ?> input = frozenMap("a", list("x", "y"));

        EnumerableMap<String, Object> once = Arr.forget(input, "a.1");
        EnumerableMap<String, Object> twice = Arr.forget(once, "a.0");

        assertTrue(child(twice, "a") instanceof EnumerableList);
        assertTrue(((List<?>) child(twice, "a")).isEmpty());
    }

    @Test
    void forgetOfTheOnlyKeyOfAMapNodeGivesAnEmptyMap() {
        Map<String, ?> input = frozenMap("a", map("0", "x"));

        EnumerableMap<String, Object> result = Arr.forget(input, "a.0");

        assertTrue(child(result, "a") instanceof Map);
        assertFalse(child(result, "a") instanceof List);
        assertTrue(((Map<?, ?>) child(result, "a")).isEmpty());
    }

    @Test
    void forgetLeavesTheInputUnchanged() {
        Map<String, ?> input = frozenMap("a", map("b", 1, "c", list("x", "y")), "d", 2);
        Object before = deepCopyOf(input);

        Arr.forget(input, "a.c.0");

        assertEquals(before, deepCopyOf(input));
    }

    @Test
    void forgetSharesTheSiblingBranchAndCopiesTheNodesOnThePath() {
        Map<String, ?> input = frozenMap(
                "a", map("b", map("c", 1, "d", 2), "e", map("f", 3)),
                "g", map("h", 4));

        EnumerableMap<String, Object> result = Arr.forget(input, "a.b.c");

        assertSame(input.get("g"), result.get("g"));
        assertNotSame(input.get("a"), result.get("a"));
        Map<?, ?> inputA = (Map<?, ?>) input.get("a");
        Map<?, ?> resultA = (Map<?, ?>) result.get("a");
        assertSame(inputA.get("e"), resultA.get("e"));
        assertNotSame(inputA.get("b"), resultA.get("b"));
    }

    @Test
    void resultIsReadOnlyAtTheRootAndOnThePath() {
        Map<String, ?> input = frozenMap("a", map("b", 1, "c", 2));

        EnumerableMap<String, Object> result = Arr.forget(input, "a.b");

        PathFixtures.assertReadOnly(result);
        PathFixtures.assertReadOnly(result.get("a"));
    }
}
