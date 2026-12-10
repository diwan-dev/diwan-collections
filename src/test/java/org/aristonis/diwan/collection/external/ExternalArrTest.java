// --- about start ---
// desc: Tests the public Arr dot-path API and EnumerableList.wrap from a class in another package,
//   and that the package-private helpers stay hidden.
// --- about end ---
package org.aristonis.diwan.collection.external;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.aristonis.diwan.collection.Arr;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.junit.jupiter.api.Test;

class ExternalArrTest {

    private static final String NESTED_PATH = "a.b";
    private static final String HELPER_PACKAGE = "org.aristonis.diwan.collection.";

    @Test
    void getReadsDotPathFromStringMap() {
        Map<String, Object> root = nestedRoot(1);

        Object value = Arr.get(root, NESTED_PATH, null);

        assertEquals(1, value);
    }

    @Test
    void getReadsKeyFromStringValueMap() {
        Map<String, String> root = new LinkedHashMap<>();
        root.put("a", "value");

        Object value = Arr.get(root, "a", "fallback");

        assertEquals("value", value);
    }

    @Test
    void getAsReturnsTypedValueFromEnumerableMapRoot() {
        EnumerableMap<String, Object> root = EnumerableMap.of(nestedSource("text"));

        Optional<String> value = Arr.getAs(root, NESTED_PATH, String.class);

        assertEquals(Optional.of("text"), value);
    }

    @Test
    void hasReportsPresentPathWhenGivenOnePath() {
        Map<String, Object> root = nestedRoot(1);

        boolean present = Arr.has(root, NESTED_PATH);

        assertTrue(present);
    }

    @Test
    void hasReportsAllPathsPresentWhenGivenList() {
        Map<String, Object> root = nestedRoot(1);
        List<String> paths = Arrays.asList(NESTED_PATH, "a");

        boolean present = Arr.has(root, paths);

        assertTrue(present);
    }

    @Test
    void hasReportsAllPathsPresentWhenGivenSet() {
        Map<String, Object> root = nestedRoot(1);
        Set<String> paths = new LinkedHashSet<>(Arrays.asList(NESTED_PATH, "a"));

        boolean present = Arr.has(root, paths);

        assertTrue(present);
    }

    @Test
    void setReturnsCopyWithValueAtPath() {
        Map<String, Object> root = nestedRoot(1);
        Map<String, Object> expected = nestedRoot(2);

        EnumerableMap<String, Object> result = Arr.set(root, NESTED_PATH, 2);

        assertEquals(expected, result);
    }

    @Test
    void forgetReturnsCopyWithoutKeyAtPath() {
        Map<String, String> root = new LinkedHashMap<>();
        root.put("a", "x");
        Map<String, Object> expected = new LinkedHashMap<>();

        EnumerableMap<String, Object> result = Arr.forget(root, "a");

        assertEquals(expected, result);
    }

    @Test
    void dotFlattensNestedMapToDotKeys() {
        EnumerableMap<String, Object> root = EnumerableMap.of(nestedSource("text"));
        Map<String, Object> expected = new LinkedHashMap<>();
        expected.put(NESTED_PATH, "text");

        EnumerableMap<String, Object> result = Arr.dot(root);

        assertEquals(expected, result);
    }

    @Test
    void undotExpandsDotKeysToNestedMap() {
        Map<String, String> root = new LinkedHashMap<>();
        root.put(NESTED_PATH, "text");

        EnumerableMap<String, Object> result = Arr.undot(root);

        assertEquals(nestedSource("text"), result);
    }

    @Test
    void dataGetReadsDotPathFromObjectRoot() {
        Object root = nestedRoot(1);

        Object value = Arr.dataGet(root, NESTED_PATH, null);

        assertEquals(1, value);
    }

    @Test
    void dataGetReadsSegmentListFromObjectRoot() {
        Object root = nestedRoot(1);
        List<String> segments = Arrays.asList("a", "b");

        Object value = Arr.dataGet(root, segments, "fallback");

        assertEquals(1, value);
    }

    @Test
    void dataSetWritesDotPathAndReturnsRootAsObject() {
        Object root = nestedRoot(1);
        Map<String, Object> expected = nestedRoot(2);

        Object result = Arr.dataSet(root, NESTED_PATH, 2);

        assertEquals(expected, result);
    }

    @Test
    void dataSetWritesSegmentListAndReturnsRootAsObject() {
        Object root = nestedRoot(1);
        List<String> segments = Arrays.asList("a", "b");
        Map<String, Object> expected = nestedRoot(2);

        Object result = Arr.dataSet(root, segments, 2);

        assertEquals(expected, result);
    }

    @Test
    void wrapReturnsListOfOneElement() {
        EnumerableList<String> result = EnumerableList.wrap("x");

        assertEquals(Collections.singletonList("x"), result);
    }

    @Test
    void pathWalkClassIsNotPublic() throws ClassNotFoundException {
        assertFalse(isPublicHelper("PathWalk"));
    }

    @Test
    void pathWritingClassIsNotPublic() throws ClassNotFoundException {
        assertFalse(isPublicHelper("PathWriting"));
    }

    @Test
    void pathFlatteningClassIsNotPublic() throws ClassNotFoundException {
        assertFalse(isPublicHelper("PathFlattening"));
    }

    private static Map<String, Object> nestedSource(Object leaf) {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("b", leaf);
        Map<String, Object> outer = new LinkedHashMap<>();
        outer.put("a", inner);
        return outer;
    }

    private static Map<String, Object> nestedRoot(Object leaf) {
        return nestedSource(leaf);
    }

    private static boolean isPublicHelper(String simpleName) throws ClassNotFoundException {
        Class<?> helper = Class.forName(HELPER_PACKAGE + simpleName, false,
                ExternalArrTest.class.getClassLoader());
        return Modifier.isPublic(helper.getModifiers());
    }
}
