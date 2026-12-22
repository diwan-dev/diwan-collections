// --- about start ---
// desc: Tests that every Arr member rejects a null argument with a NullPointerException
//   named after the parameter, and accepts the nulls its contract allows.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathKeyNotSegmentException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

final class ArrNullArgumentTest {

    private static final String ROOT = "root";
    private static final String PATH = "path";
    private static final String PATHS = "paths";
    private static final String TYPE = "type";
    private static final String SEGMENTS = "segments";

    @Test
    void getRejectsNullRootByName() {
        assertNullArgument(() -> Arr.get(null, PATH, null), ROOT);
    }

    @Test
    void getRejectsNullPathByName() {
        assertNullArgument(() -> Arr.get(PathFixtures.map(), null, null), PATH);
    }

    @Test
    void getAcceptsNullFallbackForMissingPath() {
        assertNull(Arr.get(PathFixtures.map(), "missing", null));
    }

    @Test
    void getAsRejectsNullRootByName() {
        assertNullArgument(() -> Arr.getAs(null, PATH, String.class), ROOT);
    }

    @Test
    void getAsRejectsNullPathByName() {
        assertNullArgument(() -> Arr.getAs(PathFixtures.map(), null, String.class), PATH);
    }

    @Test
    void getAsRejectsNullTypeByName() {
        assertNullArgument(() -> Arr.getAs(PathFixtures.map(), PATH, null), TYPE);
    }

    @Test
    void hasRejectsNullRootByName() {
        assertNullArgument(() -> Arr.has(null, PATH), ROOT);
    }

    @Test
    void hasRejectsNullPathByName() {
        assertNullArgument(() -> Arr.has(PathFixtures.map(), (String) null), PATH);
    }

    @Test
    void hasIterableRejectsNullRootByName() {
        assertNullArgument(() -> Arr.has(null, Arrays.asList("a")), ROOT);
    }

    @Test
    void hasIterableRejectsNullPathsByName() {
        assertNullArgument(() -> Arr.has(PathFixtures.map(), (Iterable<String>) null), PATHS);
    }

    @Test
    void hasIterableRejectsNullElementAloneByName() {
        assertNullArgument(() -> Arr.has(PathFixtures.map(), Arrays.asList((String) null)), PATHS);
    }

    @Test
    void hasIterableRejectsNullElementAfterPresentPathByName() {
        Executable call = () -> Arr.has(PathFixtures.map("a", 1), Arrays.asList("a", null));
        assertNullArgument(call, PATHS);
    }

    @Test
    void hasIterableRejectsNullElementAfterMissingPathByName() {
        Executable call = () -> Arr.has(PathFixtures.map("a", 1), Arrays.asList("missing", null));
        assertNullArgument(call, PATHS);
    }

    @Test
    void setRejectsNullRootByName() {
        assertNullArgument(() -> Arr.set(null, PATH, "value"), ROOT);
    }

    @Test
    void setRejectsNullPathByName() {
        assertNullArgument(() -> Arr.set(PathFixtures.map(), null, "value"), PATH);
    }

    @Test
    void setAcceptsNullValueAndStoresIt() {
        LinkedHashMap<String, Object> expected = PathFixtures.map("a", null);
        assertEquals(expected, Arr.set(PathFixtures.map(), "a", null));
    }

    @Test
    void forgetRejectsNullRootByName() {
        assertNullArgument(() -> Arr.forget(null, PATH), ROOT);
    }

    @Test
    void forgetRejectsNullPathByName() {
        assertNullArgument(() -> Arr.forget(PathFixtures.map(), null), PATH);
    }

    @Test
    void dotRejectsNullRootByName() {
        assertNullArgument(() -> Arr.dot(null), ROOT);
    }

    @Test
    void undotRejectsNullRootByName() {
        assertNullArgument(() -> Arr.undot(null), ROOT);
    }

    @Test
    void undotRejectsNullKeyAsNotASegment() {
        LinkedHashMap<String, Object> root = new LinkedHashMap<>();
        root.put(null, "value");
        DiwanCollectionsPathKeyNotSegmentException error =
                assertThrows(
                        DiwanCollectionsPathKeyNotSegmentException.class, () -> Arr.undot(root));
        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, error.errorCode());
        assertEquals("undot", error.context().get("member"));
    }

    @Test
    void deepCopyRejectsNullMapRootByName() {
        assertNullArgument(() -> Arr.deepCopy((Map<String, Object>) null), ROOT);
    }

    @Test
    void deepCopyRejectsNullListRootByName() {
        assertNullArgument(() -> Arr.deepCopy((List<Object>) null), ROOT);
    }

    @Test
    void deepUnmodifiableRejectsNullMapRootByName() {
        assertNullArgument(() -> Arr.deepUnmodifiable((Map<String, Object>) null), ROOT);
    }

    @Test
    void deepUnmodifiableRejectsNullListRootByName() {
        assertNullArgument(() -> Arr.deepUnmodifiable((List<Object>) null), ROOT);
    }

    @Test
    void dataGetWithPathRejectsNullPathByName() {
        assertNullArgument(() -> Arr.dataGet(PathFixtures.map(), (String) null, null), PATH);
    }

    @Test
    void dataGetWithPathAcceptsNullRootAndNullFallback() {
        assertNull(Arr.dataGet(null, "a", null));
    }

    @Test
    void dataGetWithSegmentsRejectsNullSegmentsByName() {
        assertNullArgument(() -> Arr.dataGet(PathFixtures.map(), (List<String>) null,
                null), SEGMENTS);
    }

    @Test
    void dataGetWithSegmentsRejectsNullElementByName() {
        assertNullArgument(() -> Arr.dataGet(PathFixtures.map(), Arrays.asList("a", null), null),
                SEGMENTS);
    }

    @Test
    void dataSetWithPathRejectsNullPathByName() {
        assertNullArgument(() -> Arr.dataSet(PathFixtures.map(), (String) null, "value"), PATH);
    }

    @Test
    void dataSetWithPathAcceptsNullRootAndNullValue() {
        assertDoesNotThrow(() -> Arr.dataSet(null, "a", null));
    }

    @Test
    void dataSetWithSegmentsRejectsNullSegmentsByName() {
        assertNullArgument(() -> Arr.dataSet(PathFixtures.map(),
                (List<String>) null, "value"), SEGMENTS);
    }

    @Test
    void dataSetWithSegmentsRejectsNullElementByName() {
        assertNullArgument(() -> Arr.dataSet(PathFixtures.map(),
                Arrays.asList("a", null), "value"), SEGMENTS);
    }

    @Test
    void twoNullArgumentsNameTheFirstInDeclarationOrder() {
        assertNullArgument(() -> Arr.get(null, null, null), ROOT);
    }

    @Test
    void setWithTwoNullArgumentsNamesRootFirst() {
        assertNullArgument(() -> Arr.set(null, null, null), ROOT);
    }

    private static void assertNullArgument(Executable call, String expectedName) {
        NullPointerException thrown = assertThrows(NullPointerException.class, call);
        assertEquals(NullPointerException.class, thrown.getClass());
        assertEquals(expectedName, thrown.getMessage());
    }
}
