// --- about start ---
// desc: Tests Arr.set: copy-on-path writes, shared untouched branches, scalar replacement and the
//   list-or-map shape rule for nodes the library builds.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.aristonis.diwan.collection.PathFixtures.list;
import static org.aristonis.diwan.collection.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ArrSetTest {

    @Test
    void setOverwritesAnExistingNestedValue() {
        Map<String, Object> root = map("products", map("desk", map("price", 100)));

        EnumerableMap<String, Object> result = Arr.set(root, "products.desk.price", 200);

        assertEquals(map("products", map("desk", map("price", 200))), result);
    }

    @Test
    void setAddsANewKeyAfterTheExistingOnes() {
        Map<String, Object> root = map("products", map("desk", map("price", 100)));

        EnumerableMap<String, Object> result = Arr.set(root, "products.chair", 50);

        Map<?, ?> products = (Map<?, ?>) result.get("products");
        assertEquals(list("desk", "chair"), new ArrayList<Object>(products.keySet()));
    }

    @Test
    void setBuildsAMissingTree() {
        Map<String, Object> root = map("name", "shop");

        EnumerableMap<String, Object> result = Arr.set(root, "a.b.c", 1);

        assertEquals(map("name", "shop", "a", map("b", map("c", 1))), result);
    }

    @Test
    void setThroughAScalarReplacesItWithoutError() {
        Map<String, Object> root = map("a", 5);

        EnumerableMap<String, Object> result = Arr.set(root, "a.b", 1);

        assertEquals(map("a", map("b", 1)), result);
    }

    @Test
    void setThroughAScalarDeepInThePathReplacesIt() {
        Map<String, Object> root = map("a", map("b", "text"));

        EnumerableMap<String, Object> result = Arr.set(root, "a.b.c.d", 1);

        assertEquals(map("a", map("b", map("c", map("d", 1)))), result);
    }

    @Test
    void setThroughAListWithANonIndexSegmentGivesAMap() {
        Map<String, Object> root = map("a", list("products"));

        EnumerableMap<String, Object> result = Arr.set(root, "a.desk.price", 200);

        assertEquals(map("a", map("0", "products", "desk", map("price", 200))), result);
        assertTrue(result.get("a") instanceof EnumerableMap);
    }

    @Test
    void setNullValueKeepsItsPositionAndHasIsTrue() {
        Map<String, Object> root = map("a", 1, "b", 2, "c", 3);

        EnumerableMap<String, Object> result = Arr.set(root, "b", null);

        assertEquals(list("a", "b", "c"), new ArrayList<Object>(result.keySet()));
        assertNull(result.get("b"));
        assertTrue(Arr.has(result, "b"));
    }

    @Test
    void setNullValueAtADeepPathIsStored() {
        Map<String, Object> root = map("a", map("b", 1));

        EnumerableMap<String, Object> result = Arr.set(root, "a.c", null);

        assertTrue(Arr.has(result, "a.c"));
        assertNull(Arr.get(result, "a.c", "fallback"));
    }

    @Test
    void setAtTheNextIndexOfAListGivesAList() {
        Map<String, Object> root = map("a", list("x"));

        EnumerableMap<String, Object> result = Arr.set(root, "a.1", "y");

        assertEquals(list("x", "y"), result.get("a"));
        assertTrue(result.get("a") instanceof EnumerableList);
    }

    @Test
    void setPastTheEndOfAListGivesAMapWithTheGap() {
        Map<String, Object> root = map("a", list("x"));

        EnumerableMap<String, Object> result = Arr.set(root, "a.5", "y");

        assertEquals(map("0", "x", "5", "y"), result.get("a"));
        assertTrue(result.get("a") instanceof EnumerableMap);
    }

    @Test
    void setAtTheSizeOfANestedListAppends() {
        Map<String, Object> root = map("a", map("items", list("p", "q", "r")));

        EnumerableMap<String, Object> result = Arr.set(root, "a.items.3", "s");

        assertEquals(map("a", map("items", list("p", "q", "r", "s"))), result);
    }

    @Test
    void setIntoAMapNodeWithKeysZeroAndOneAtTwoGivesAList() {
        Map<String, Object> root = map("x", map("0", "a", "1", "b"));

        EnumerableMap<String, Object> result = Arr.set(root, "x.2", "c");

        assertEquals(list("a", "b", "c"), result.get("x"));
        assertTrue(result.get("x") instanceof EnumerableList);
    }

    @Test
    void setBuildsAListWhenTheNewNodeHoldsOnlyIndexZero() {
        Map<String, Object> root = map();

        EnumerableMap<String, Object> result = Arr.set(root, "a.0", "x");

        assertEquals(map("a", list("x")), result);
        assertTrue(result.get("a") instanceof EnumerableList);
    }

    @Test
    void setKeepsARootWithKeysZeroAndOneAsAMap() {
        Map<String, Object> root = map("0", "a", "1", "b");

        EnumerableMap<String, Object> result = Arr.set(root, "2", "c");

        assertEquals(map("0", "a", "1", "b", "2", "c"), result);
        assertTrue(result instanceof EnumerableMap);
    }

    @Test
    void setOnAnEmptyRootBuildsNestedMaps() {
        Map<String, Object> root = map();

        EnumerableMap<String, Object> result = Arr.set(root, "a.b", 1);

        assertEquals(map("a", map("b", 1)), result);
        assertTrue(result.get("a") instanceof EnumerableMap);
    }

    @Test
    void setOfASingleSegmentAddsOneKey() {
        Map<String, Object> root = map("a", 1);

        EnumerableMap<String, Object> result = Arr.set(root, "b", 2);

        assertEquals(list("a", "b"), new ArrayList<Object>(result.keySet()));
        assertEquals(2, result.get("b"));
    }

    @Test
    void setOfASingleSegmentReplacesAndKeepsThePosition() {
        Map<String, Object> root = map("a", 1, "b", 2, "c", 3);

        EnumerableMap<String, Object> result = Arr.set(root, "b", 20);

        assertEquals(list("a", "b", "c"), new ArrayList<Object>(result.keySet()));
        assertEquals(20, result.get("b"));
    }

    @Test
    void setResultNodesBuiltByTheLibraryAreEnumerableTypes() {
        Map<String, Object> root = map("a", map("b", 1));

        EnumerableMap<String, Object> result = Arr.set(root, "a.c.d", 2);

        assertTrue(result.get("a") instanceof EnumerableMap);
        Map<?, ?> a = (Map<?, ?>) result.get("a");
        assertTrue(a.get("c") instanceof EnumerableMap);
    }

    @Test
    void setStoresTheValueAsTheSameObject() {
        Object value = new Object();

        EnumerableMap<String, Object> result = Arr.set(map(), "a.b", value);

        assertSame(value, ((Map<?, ?>) result.get("a")).get("b"));
    }

    @Test
    void setStoresAMapValueAsALeafWithoutCopyingIt() {
        Map<String, Object> value = map("k", "v");

        EnumerableMap<String, Object> result = Arr.set(map(), "a.b", value);

        assertSame(value, ((Map<?, ?>) result.get("a")).get("b"));
    }

    @Test
    void setDoesNotChangeTheInputAndSharesUntouchedBranches() {
        HashMap<String, Object> root = new HashMap<>();
        Map<String, Object> a = map("x", 1);
        Map<String, Object> b = map("y", 2);
        root.put("a", a);
        root.put("b", b);

        EnumerableMap<String, Object> result = Arr.set(root, "a.x", 9);

        assertEquals(2, root.size());
        assertSame(a, root.get("a"));
        assertEquals(map("x", 1), a);
        assertSame(b, result.get("b"));
        assertTrue(result.get("a") != a);
    }

    @Test
    void setOnAListNodeDoesNotChangeTheInputList() {
        List<Object> items = list("x");
        Map<String, Object> root = map("a", items);

        Arr.set(root, "a.1", "y");

        assertEquals(list("x"), items);
        assertSame(items, root.get("a"));
    }

    @Test
    void setDoesNotUseTheWholePathAsALiteralKey() {
        Map<String, Object> root = map("a.b", 1, "a", map("b", 2));

        EnumerableMap<String, Object> result = Arr.set(root, "a.b", 9);

        assertEquals(map("a.b", 1, "a", map("b", 9)), result);
    }

    @Test
    void setTurnsAUserMapWithListShapedKeysIntoAList() {
        Map<String, Object> root = map("a", map("0", "x", "1", "y"));

        EnumerableMap<String, Object> result = Arr.set(root, "a.2", "z");

        assertTrue(result.get("a") instanceof EnumerableList);
        assertEquals(list("x", "y", "z"), result.get("a"));
    }

    @Test
    void setTreatsAStarAsAPlainKey() {
        Map<String, Object> root = map("a", map("x", 1));

        EnumerableMap<String, Object> result = Arr.set(root, "a.*", 9);

        assertEquals(map("a", map("x", 1, "*", 9)), result);
        Map<?, ?> a = (Map<?, ?>) result.get("a");
        assertEquals(list("x", "*"), new ArrayList<Object>(a.keySet()));
    }
}
