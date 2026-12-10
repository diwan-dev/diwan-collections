// --- about start ---
// desc: Tests Arr.dot: nested maps and lists flatten to dot keys, leaves are kept, collisions
//   keep the first position, and null or non-String nested keys are rejected.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class ArrDotTest {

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
        Map<String, Object> root = PathFixtures.map("a", PathFixtures.list(PathFixtures.list("x")));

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
    void dotLaterCollidingEntryWinsAtFirstPosition() {
        Map<String, Object> root = PathFixtures.map(
                "a.b", 1,
                "c", 3,
                "a", PathFixtures.map("b", 2));

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("a.b", 2, "c", 3), result);
        assertEquals(List.of("a.b", "c"), new ArrayList<>(result.keySet()));
    }

    @Test
    void dotLaterCollidingDottedKeyWinsOverNestedEntry() {
        Map<String, Object> root = PathFixtures.map(
                "a", PathFixtures.map("b", 2),
                "c", 3,
                "a.b", 1);

        Map<String, Object> result = Arr.dot(root);

        assertEquals(PathFixtures.map("a.b", 1, "c", 3), result);
        assertEquals(List.of("a.b", "c"), new ArrayList<>(result.keySet()));
    }

    @Test
    void dotRejectsNestedMapWithIntegerKeys() {
        Map<Integer, String> nested = new LinkedHashMap<>();
        nested.put(10, "x");
        Map<String, Object> root = PathFixtures.map("a", nested);

        assertThrows(ClassCastException.class, () -> Arr.dot(root));
    }

    @Test
    void dotRejectsNestedMapWithNullKeyNamedKey() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put(null, "x");
        Map<String, Object> root = PathFixtures.map("a", nested);

        NullPointerException error = assertThrows(NullPointerException.class, () -> Arr.dot(root));

        assertEquals("key", error.getMessage());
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
}
