// --- about start ---
// desc: Tests that every Arr result is read-only and is the library's own copy of
//   its kind, and that an unchanged forget returns the input.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.junit.jupiter.api.Test;

final class ArrReadOnlyTest {

    @Test
    void setResultIsReadOnly() {
        Map<String, Object> root = PathFixtures.map("a", PathFixtures.map("b", 1));

        Map<String, Object> result = Arr.set(root, "a.b", 2);

        PathFixtures.assertReadOnly(result);
    }

    @Test
    void forgetResultIsReadOnly() {
        Map<String, Object> root = PathFixtures.map("a", PathFixtures.map("b", 1, "c", 2));

        Map<String, Object> result = Arr.forget(root, "a.b");

        PathFixtures.assertReadOnly(result);
    }

    @Test
    void dotResultIsReadOnly() {
        Map<String, Object> root = PathFixtures.map("a", PathFixtures.map("b", 1));

        Map<String, Object> result = Arr.dot(root);

        PathFixtures.assertReadOnly(result);
    }

    @Test
    void undotResultIsReadOnly() {
        Map<String, Object> root = PathFixtures.map("a.b", 1);

        Map<String, Object> result = Arr.undot(root);

        PathFixtures.assertReadOnly(result);
    }

    @Test
    void dataSetWithMapRootResultIsReadOnly() {
        Map<String, Object> root = PathFixtures.map("a", PathFixtures.map("b", 1));

        Object result = Arr.dataSet(root, "a.b", 2);

        PathFixtures.assertReadOnly(result);
    }

    @Test
    void dataSetWithListRootResultIsReadOnly() {
        List<Object> root = PathFixtures.list("x", "y");

        Object result = Arr.dataSet(root, "0", "z");

        PathFixtures.assertReadOnly(result);
    }

    @Test
    void dataGetWildcardResultIsReadOnly() {
        Map<String, Object> root = PathFixtures.map(
                "items",
                PathFixtures.list(PathFixtures.map("name", "x"), PathFixtures.map("name", "y")));

        Object result = Arr.dataGet(root, "items.*.name", null);

        PathFixtures.assertReadOnly(result);
    }

    @Test
    void nestedNodeBuiltByLibraryIsReadOnly() {
        Map<String, Object> root = PathFixtures.map("a", 1);
        Map<String, Object> written = Arr.set(root, "b.c", 2);

        Object node = Arr.get(written, "b", null);

        PathFixtures.assertReadOnly(node);
    }

    @Test
    void setResultIsLibraryMapInstance() {
        Map<String, Object> root = PathFixtures.map("a", 1);

        Map<String, Object> result = Arr.set(root, "a", 2);

        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void forgetResultIsLibraryMapInstance() {
        Map<String, Object> root = PathFixtures.map("a", PathFixtures.map("b", 1, "c", 2));

        Map<String, Object> result = Arr.forget(root, "a.b");

        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void dataGetWildcardResultIsLibraryListInstance() {
        Map<String, Object> root = PathFixtures.map(
                "items",
                PathFixtures.list(PathFixtures.map("name", "x"), PathFixtures.map("name", "y")));

        List<Object> result = asList(Arr.dataGet(root, "items.*.name", null));

        assertSame(result, EnumerableList.of(result));
    }

    @Test
    void dataSetWithListRootResultIsLibraryListInstance() {
        List<Object> root = PathFixtures.list("x", "y");

        List<Object> result = asList(Arr.dataSet(root, "0", "z"));

        assertSame(result, EnumerableList.of(result));
    }

    @Test
    void forgetOfMissingPathReturnsLibraryInputUnchanged() {
        Map<String, Object> input = EnumerableMap.of(PathFixtures.map("a", 1));

        Map<String, Object> result = Arr.forget(input, "missing");

        assertSame(input, result);
    }

    @Test
    void repeatedSetCallsReturnDifferentInstances() {
        Map<String, Object> root = PathFixtures.map("a", 1);

        Map<String, Object> first = Arr.set(root, "a", 2);
        Map<String, Object> second = Arr.set(root, "a", 2);

        assertNotSame(first, second);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object node) {
        return (List<Object>) node;
    }
}
