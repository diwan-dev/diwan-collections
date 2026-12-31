// --- about start ---
// desc: Tests Arr.set: copy-on-path writes, shared untouched branches, conflicts on a value in
//   the way, caller node types and the list-or-map shape rule for nodes the library builds.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.contracts.error.ErrorKind;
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
    void setThroughAScalarThrowsAConflictAndLeavesTheInputUnchanged() {
        Map<String, Object> root = map("a", 5);

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.set(root, "a.b", 1));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals(ErrorKind.DATA, error.errorCode().kind());
        assertEquals("set", error.context().get("member"));
        assertEquals(1, error.context().get("position"));
        assertEquals("java.lang.Integer", error.context().get("actual"));
        assertEquals(map("a", 5), root);
    }

    @Test
    void setThroughANullThrowsAConflictWithActualNull() {
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.set(map("a", null), "a.b", 1));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals("null", error.context().get("actual"));
    }

    @Test
    void setThroughFalsyScalarsThrowsAConflict() {
        for (Object scalar : new Object[] {0, "", false}) {
            DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                    () -> Arr.set(map("a", scalar), "a.b", 1));

            assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
            assertEquals(1, error.context().get("position"));
        }
    }

    @Test
    void setThroughAScalarDeepInThePathReportsItsPosition() {
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.set(map("a", map("b", "text")), "a.b.c.d", 1));

        assertEquals(2, error.context().get("position"));
        assertEquals("java.lang.String", error.context().get("actual"));
    }

    @Test
    void setConflictNeverHoldsThePathOrTheValues() {
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.set(map("a", "secret"), "a.hidden", "payload"));

        String text = error.getMessage() + error.context();
        assertFalse(text.contains("hidden"));
        assertFalse(text.contains("secret"));
        assertFalse(text.contains("payload"));
    }

    @Test
    void setOnAMissingPathBuildsIt() {
        assertEquals(map("a", map("b", 1)), Arr.set(map(), "a.b", 1));
    }

    @Test
    void setIntoAnEmptyMapWritesTheKey() {
        assertEquals(map("a", map("b", 1)), Arr.set(map("a", map()), "a.b", 1));
    }

    @Test
    void setAtTheLastSegmentReplacesAScalar() {
        assertEquals(map("a", 1), Arr.set(map("a", 5), "a", 1));
    }

    @Test
    void setAtTheLastSegmentReplacesANodeWithChildren() {
        assertEquals(map("a", 5), Arr.set(map("a", map("b", 1)), "a", 5));
        assertEquals(map("a", 5), Arr.set(map("a", list(1, 2)), "a", 5));
    }

    @Test
    void setIntoAMapNodeWithKeysZeroAndOneKeepsItAMap() {
        Map<String, Object> root = map("a", map("0", "x", "1", "y"));

        EnumerableMap<String, Object> result = Arr.set(root, "a.2", "z");

        assertTrue(result.get("a") instanceof EnumerableMap);
        assertEquals(map("0", "x", "1", "y", "2", "z"), result.get("a"));
    }

    @Test
    void setAtTheSizeOfACallerListAppendsAndStaysAList() {
        EnumerableMap<String, Object> result = Arr.set(map("a", list("x", "y")), "a.2", "z");

        assertTrue(result.get("a") instanceof EnumerableList);
        assertEquals(list("x", "y", "z"), result.get("a"));
    }

    @Test
    void setPastTheEndOfACallerListThrowsAConflict() {
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.set(map("a", list("x", "y")), "a.5", "z"));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals(1, error.context().get("position"));
    }

    @Test
    void setANonIndexSegmentOnACallerListThrowsAConflict() {
        for (String path : new String[] {"a.k", "a.01", "a.-1"}) {
            DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                    () -> Arr.set(map("a", list("x", "y")), path, "z"));

            assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        }
    }

    @Test
    void setThroughAListWithANonIndexSegmentThrowsAConflict() {
        assertThrows(DiwanCollectionsException.class,
                () -> Arr.set(map("a", list("products")), "a.desk.price", 200));
    }

    @Test
    void setAtAnExistingIndexOfACallerListReplacesTheElement() {
        EnumerableMap<String, Object> result = Arr.set(map("a", list("x", "y")), "a.0", "z");

        assertEquals(list("z", "y"), result.get("a"));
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
    void setAtTheSizeOfANestedListAppends() {
        Map<String, Object> root = map("a", map("items", list("p", "q", "r")));

        EnumerableMap<String, Object> result = Arr.set(root, "a.items.3", "s");

        assertEquals(map("a", map("items", list("p", "q", "r", "s"))), result);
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
    void setTreatsAStarAsAPlainKey() {
        Map<String, Object> root = map("a", map("x", 1));

        EnumerableMap<String, Object> result = Arr.set(root, "a.*", 9);

        assertEquals(map("a", map("x", 1, "*", 9)), result);
        Map<?, ?> a = (Map<?, ?>) result.get("a");
        assertEquals(list("x", "*"), new ArrayList<Object>(a.keySet()));
    }
}
