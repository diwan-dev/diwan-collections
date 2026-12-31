// --- about start ---
// desc: Tests the six path exception classes: code, exact context, message, and the
//   class that Arr throws at a real call.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import static org.aristonis.diwan.collection.exception.ExceptionFixtures.context;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.path.Arr;
import org.junit.jupiter.api.Test;

class PathErrorExceptionsTest {

    private static final String PREFIX = "diwan.collections.";

    private static void check(DiwanCollectionsException error, DiwanCollectionsErrorCode code,
            String text, Map<String, Object> expected) {
        assertEquals(code, error.errorCode());
        assertEquals(PREFIX + code.name() + ": " + text, error.getMessage());
        assertEquals(expected, error.context());
        assertEquals(new LinkedHashMap<>(expected).keySet().toString(),
                error.context().keySet().toString());
    }

    @Test
    void pathValueTypeMismatchCarriesCodeMessageAndContext() {
        check(new DiwanCollectionsPathValueTypeMismatchException("getAs", Integer.class,
                String.class),
                DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH,
                "getAs value is java.lang.String, expected java.lang.Integer",
                context("member", "getAs", "expected", "java.lang.Integer",
                        "actual", "java.lang.String"));
    }

    @Test
    void emptyPathCarriesCodeMessageAndContext() {
        check(new DiwanCollectionsEmptyPathException("dataGet"),
                DiwanCollectionsErrorCode.EMPTY_PATH,
                "dataGet segments must not be empty", context("member", "dataGet"));
    }

    @Test
    void pathMalformedCarriesCodeMessageAndContext() {
        check(new DiwanCollectionsPathMalformedException("get", 2),
                DiwanCollectionsErrorCode.PATH_MALFORMED,
                "get path has an empty segment at position 2",
                context("member", "get", "position", 2));
    }

    @Test
    void pathSetConflictCarriesCodeMessageAndContext() {
        check(new DiwanCollectionsPathSetConflictException("dataSet", 1, "java.lang.String"),
                DiwanCollectionsErrorCode.PATH_SET_CONFLICT,
                "dataSet cannot write segment 1 into a value of type java.lang.String",
                context("member", "dataSet", "position", 1, "actual", "java.lang.String"));
    }

    @Test
    void pathKeyNotSegmentCarriesCodeMessageAndContext() {
        check(new DiwanCollectionsPathKeyNotSegmentException("dot", 3),
                DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT,
                "dot met a key that is not a path segment at depth 3",
                context("member", "dot", "depth", 3));
    }

    @Test
    void pathCycleCarriesCodeMessageAndContext() {
        check(new DiwanCollectionsPathCycleException("dot", 4),
                DiwanCollectionsErrorCode.PATH_CYCLE,
                "dot met a cycle at depth 4", context("member", "dot", "depth", 4));
    }

    @Test
    void getAsThrowsPathValueTypeMismatch() {
        Map<String, Object> root = Collections.singletonMap("name", "Ada");

        assertThrows(DiwanCollectionsPathValueTypeMismatchException.class,
                () -> Arr.getAs(root, "name", Integer.class));
    }

    @Test
    void dataGetWithNoSegmentsThrowsEmptyPath() {
        assertThrows(DiwanCollectionsEmptyPathException.class,
                () -> Arr.dataGet(Collections.emptyMap(), Collections.<String>emptyList(), null));
    }

    @Test
    void getWithEmptyPathThrowsPathMalformed() {
        assertThrows(DiwanCollectionsPathMalformedException.class,
                () -> Arr.get(Collections.<String, Object>emptyMap(), "", null));
    }

    @Test
    void dataSetIntoScalarRootThrowsPathSetConflict() {
        DiwanCollectionsPathSetConflictException error =
                assertThrows(DiwanCollectionsPathSetConflictException.class,
                () -> Arr.dataSet("scalar", "a", 1));

        assertEquals("java.lang.String", error.context().get("actual"));
    }

    @Test
    void dotWithDottedKeyThrowsPathKeyNotSegment() {
        Map<String, Object> root = Collections.singletonMap("a.b", 1);

        assertThrows(DiwanCollectionsPathKeyNotSegmentException.class, () -> Arr.dot(root));
    }

    @Test
    void dotOnACycleThrowsPathCycle() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("self", root);

        assertThrows(DiwanCollectionsPathCycleException.class, () -> Arr.dot(root));
    }
}
