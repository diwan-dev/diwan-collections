// --- about start ---
// desc: Tests Arr.dot: nested maps and lists flatten to dot keys, leaves are kept, keys with
//   dots or empty keys, cycles, null and non-String keys are rejected, and deep nesting works.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathKeyNotSegmentException;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

final class ArrDotTest {

    private static final int DEEP_LEVELS = 10_000;

    @Test
    void dotFlattensNestedMapsToDotKeys() {
        Map<String, Object> root = PathFixtures.map(
                "user", PathFixtures.map(
                        "name", "Ana",
                        "address", PathFixtures.map("city", "Cairo")));

        Map<String, Object> result = Arr.dot(root);

        assertEquals(
                PathFixtures.map("user.name", "Ana", "user.address.city", "Cairo"),
                result);
    }

    @Test
    void dotKeepsEmptyNestedMapAsLeaf() {
        Map<String, Object> root = PathFixtures.map(
                "a", PathFixtures.map(),
                "b", PathFixtures.map("c", PathFixtures.map()));

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("a", PathFixtures.map(), "b.c", PathFixtures.map()), result);
    }

    @Test
    void dotTurnsListItemsIntoIndexKeys() {
        Map<String, Object> root = PathFixtures.map(
                "user", PathFixtures.map("languages", PathFixtures.list("en", "ar")));

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("user.languages.0", "en", "user.languages.1", "ar"), result);
    }

    @Test
    void dotFlattensListOfListsToDoubleIndexKeys() {
        Map<String, Object> root = PathFixtures.map(
                "a", PathFixtures.list(PathFixtures.list("x")));

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("a.0.0", "x"), result);
    }

    @Test
    void dotKeepsNullNestedLeafAsNull() {
        Map<String, Object> root = PathFixtures.map(
                "user", PathFixtures.map("nick", null));

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("user.nick", null), result);
    }

    @Test
    void dotKeepsNullRootValueAsNullLeaf() {
        Map<String, Object> root = PathFixtures.map("a", null);

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("a", null), result);
    }

    @Test
    void dotKeepsEmptyListLeafAsSameInstance() {
        List<Object> tags = PathFixtures.list();
        Map<String, Object> root = PathFixtures.map("tags", tags);

        Map<String, Object> result = Arr.dot(root);

        assertSame(tags, result.get("tags"));
    }

    @Test
    void dotRejectsNestedMapWithIntegerKeys() {
        Map<Integer, String> nested = new LinkedHashMap<>();
        nested.put(10, "x");
        Map<String, Object> root = PathFixtures.map("a", nested);

        DiwanCollectionsPathKeyNotSegmentException error =
                assertThrows(
                        DiwanCollectionsPathKeyNotSegmentException.class, () -> Arr.dot(root));

        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, error.errorCode());
        assertEquals(PathFixtures.map("member", "dot", "depth", 1), error.context());
    }

    @Test
    void dotRejectsNestedMapWithNullKey() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put(null, "x");
        Map<String, Object> root = PathFixtures.map("a", nested);

        DiwanCollectionsPathKeyNotSegmentException error =
                assertThrows(
                        DiwanCollectionsPathKeyNotSegmentException.class, () -> Arr.dot(root));

        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, error.errorCode());
        assertEquals(PathFixtures.map("member", "dot", "depth", 1), error.context());
    }

    @Test
    void dotKeepsPlainObjectLeafAsSameInstance() {
        PathFixtures.Plain plain = new PathFixtures.Plain("label");
        Map<String, Object> root = PathFixtures.map("p", plain);

        Map<String, Object> result = Arr.dot(root);

        assertSame(plain, result.get("p"));
    }

    @Test
    void dotKeepsSetLeafAsSameInstance() {
        Set<String> values = Collections.singleton("x");
        Map<String, Object> root = PathFixtures.map("s", values);

        Map<String, Object> result = Arr.dot(root);

        assertSame(values, result.get("s"));
    }

    @Test
    void dotKeepsArrayLeafAsSameInstance() {
        int[] numbers = {1, 2};
        Map<String, Object> root = PathFixtures.map("arr", numbers);

        Map<String, Object> result = Arr.dot(root);

        assertSame(numbers, result.get("arr"));
    }

    @Test
    void dotOfEmptyRootIsEmpty() {
        Map<String, Object> result = Arr.dot(PathFixtures.map());

        assertEquals(PathFixtures.map(), result);
    }

    @Test
    void dotResultIsEnumerableMapInSourceIterationOrder() {
        Map<String, Object> root = PathFixtures.map("z", 1, "a", 2, "m", 3);

        Map<String, Object> result = Arr.dot(root);

        assertTrue(result instanceof EnumerableMap);
        assertEquals(List.of("z", "a", "m"), new ArrayList<>(result.keySet()));
    }

    @Test
    void dotFlattensANestedEnumerableMapLikeAMap() {
        Map<String, Object> root = PathFixtures.map(
                "a", EnumerableMap.of(PathFixtures.map("b", 1)));

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("a.b", 1), result);
    }

    @Test
    void dotRejectsADottedKeyAtDepthZero() {
        Map<String, Object> root = PathFixtures.map("a.b", 1);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dot(root));

        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, error.errorCode());
        assertEquals(PathFixtures.map("member", "dot", "depth", 0), error.context());
    }

    @Test
    void dotRejectsAnEmptyKeyAtDepthOne() {
        Map<String, Object> root = PathFixtures.map("a", PathFixtures.map("", 1));

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dot(root));

        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, error.errorCode());
        assertEquals(PathFixtures.map("member", "dot", "depth", 1), error.context());
    }

    @Test
    void dotThenUndotRoundTripsAPlainNestedKey() {
        Map<String, Object> root = PathFixtures.map("a", PathFixtures.map("b", 1));

        Map<String, Object> flat = Arr.dot(root);

        assertEquals(PathFixtures.map("a.b", 1), flat);
        assertEquals(root, Arr.undot(flat));
    }

    @Test
    void dotRejectsAMapThatHoldsItself() {
        Map<String, Object> root = PathFixtures.map("x", 1);
        root.put("self", root);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dot(root));

        assertEquals(DiwanCollectionsErrorCode.PATH_CYCLE, error.errorCode());
        assertEquals(ErrorKind.DATA, error.errorCode().kind());
        assertEquals("dot", error.context().get("member"));
    }

    @Test
    void dotRejectsATwoStepCycle() {
        Map<String, Object> a = PathFixtures.map();
        Map<String, Object> b = PathFixtures.map("a", a);
        a.put("b", b);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dot(a));

        assertEquals(DiwanCollectionsErrorCode.PATH_CYCLE, error.errorCode());
    }

    @Test
    void dotRejectsACycleThroughAList() {
        Map<String, Object> root = new LinkedHashMap<>();
        List<Object> list = new ArrayList<>();
        list.add(root);
        root.put("k", list);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dot(root));

        assertEquals(DiwanCollectionsErrorCode.PATH_CYCLE, error.errorCode());
        assertEquals(ErrorKind.DATA, error.errorCode().kind());
        assertEquals("dot", error.context().get("member"));
    }

    @Test
    void dotRejectsACycleSeenThroughAReadOnlyCover() {
        Map<String, Object> root = PathFixtures.map();
        root.put("self", root);
        Map<String, Object> cover = Arr.deepUnmodifiable(root);

        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            DiwanCollectionsException error =
                    assertThrows(DiwanCollectionsException.class, () -> Arr.dot(cover));

            assertEquals(DiwanCollectionsErrorCode.PATH_CYCLE, error.errorCode());
        });
    }

    @Test
    void dotFlattensANodeReachedByTwoBranchesUnderBothKeys() {
        Map<String, Object> shared = PathFixtures.map("k", 1);
        Map<String, Object> root = PathFixtures.map("x", shared, "y", shared);

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("x.k", 1, "y.k", 1), result);
    }

    @Test
    void dotFlattensADeepDiamondUnderBothKeys() {
        Map<String, Object> shared = PathFixtures.map("v", 1);
        Map<String, Object> root = PathFixtures.map(
                "x", shared,
                "y", PathFixtures.map("z", shared));

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("x.v", 1, "y.z.v", 1), result);
    }

    @Test
    void dotFlattensASharedListUnderTwoKeys() {
        List<Object> shared = PathFixtures.list(1, 2);
        Map<String, Object> root = PathFixtures.map("a", shared, "b", shared);

        Map<String, Object> result = Arr.dot(root);

        assertEquals(
                PathFixtures.map("a.0", 1, "a.1", 2, "b.0", 1, "b.1", 2),
                result);
    }

    @Test
    void dotResultIsReadOnly() {
        Map<String, Object> result = Arr.dot(PathFixtures.map("a", PathFixtures.map("b", 1)));

        assertFalse(result.isEmpty());
        PathFixtures.assertReadOnly(result);
    }

    @Test
    void dotFlattensTenThousandNestedLevelsWithoutOverflow() {
        Map<String, Object> node = PathFixtures.map("k", 1);
        for (int i = 0; i < DEEP_LEVELS; i++) {
            node = PathFixtures.map("n", node);
        }

        Map<String, Object> result = Arr.dot(node);

        assertEquals(1, result.size());
        String key = result.keySet().iterator().next();
        assertEquals(DEEP_LEVELS + 1, key.split("\\.").length);
        assertTrue(key.endsWith(".k"));
        assertEquals(1, result.values().iterator().next());
    }
}
