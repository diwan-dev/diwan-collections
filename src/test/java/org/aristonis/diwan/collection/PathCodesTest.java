// --- about start ---
// desc: Tests the path error codes: their place in the enum, kinds, codes, context keys, the
//   factories that build them, and the errors that Arr throws for getAs and empty segments.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.aristonis.diwan.collection.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class PathCodesTest {

    private static final String PATH_MISMATCH_NAME = "PATH_VALUE_TYPE_MISMATCH";
    private static final String EMPTY_PATH_NAME = "EMPTY_PATH";
    private static final String NAMESPACE_PREFIX = "diwan.collections.";
    private static final String DATA_GET_MEMBER = "dataGet";
    private static final String DATA_SET_MEMBER = "dataSet";
    private static final String MEMBER_KEY = "member";
    private static final String DEPTH_KEY = "depth";
    private static final String POSITION_KEY = "position";

    @Test
    void pathCodesFollowScaleTooSmallInOrder() {
        List<String> names = Arrays.stream(DiwanCollectionsErrorCode.values())
                .map(Enum::name)
                .collect(Collectors.toList());

        List<String> tail = names.subList(names.indexOf("SCALE_TOO_SMALL") + 1, names.size());

        assertEquals(
                Arrays.asList(PATH_MISMATCH_NAME, EMPTY_PATH_NAME, "PATH_MALFORMED",
                        "PATH_SET_CONFLICT", "PATH_KEY_NOT_SEGMENT", "PATH_CYCLE"),
                tail);
    }

    @Test
    void pathValueTypeMismatchIsDataKind() {
        assertEquals(ErrorKind.DATA, DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH.kind());
    }

    @Test
    void emptyPathIsUsageKind() {
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.EMPTY_PATH.kind());
    }

    @Test
    void pathValueTypeMismatchCodeIsNamespacedWithItsName() {
        assertEquals(
                NAMESPACE_PREFIX + PATH_MISMATCH_NAME,
                DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH.code());
    }

    @Test
    void emptyPathCodeIsNamespacedWithItsName() {
        assertEquals(
                NAMESPACE_PREFIX + EMPTY_PATH_NAME,
                DiwanCollectionsErrorCode.EMPTY_PATH.code());
    }

    @Test
    void pathValueTypeMismatchContextKeysAreExactlyMemberExpectedAndActual() {
        assertEquals(
                List.of("member", "expected", "actual"),
                List.copyOf(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH.contextKeys()));
    }

    @Test
    void emptyPathContextKeysAreExactlyMember() {
        assertEquals(
                List.of("member"),
                List.copyOf(DiwanCollectionsErrorCode.EMPTY_PATH.contextKeys()));
    }

    @Test
    void getAsMismatchThrowsTheCollectionsExceptionWithPathValueTypeMismatch() {
        Map<String, Object> root = map("name", "Ada");

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.getAs(root, "name", Integer.class));

        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, thrown.errorCode());
    }

    @Test
    void getAsMismatchMessageNamesActualClassAndExpectedClassButNoPath() {
        Map<String, Object> root = map("name", "Ada");

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.getAs(root, "name", Integer.class));

        assertEquals(
                "diwan.collections.PATH_VALUE_TYPE_MISMATCH: getAs value"
                        + " is java.lang.String, expected java.lang.Integer",
                thrown.getMessage());
    }

    @Test
    void getAsMismatchContextHoldsMemberExpectedAndActualClassNames() {
        Map<String, Object> root = map("name", "Ada");

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.getAs(root, "name", Integer.class));

        assertEquals(
                map("member", "getAs", "expected", "java.lang.Integer",
                        "actual", "java.lang.String"),
                thrown.context());
    }

    @Test
    void getAsMismatchContextNeverHoldsTheStoredValue() {
        Map<String, Object> root = map("value", new PathFixtures.Exploding());

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.getAs(root, "value", Integer.class));

        assertEquals(
                PathFixtures.Exploding.class.getName(), thrown.context().get("actual"));
        assertInstanceOf(String.class, thrown.context().get("actual"));
    }

    @Test
    void getAsMismatchContextCannotBeChanged() {
        Map<String, Object> root = map("name", "Ada");
        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.getAs(root, "name", Integer.class));

        assertThrows(UnsupportedOperationException.class, () -> thrown.context().put("x", 1));
    }

    @Test
    void dataGetWithEmptySegmentsThrowsEmptyPath() {
        Map<String, Object> root = map("name", "Ada");

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.dataGet(root, Collections.<String>emptyList(), null));

        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, thrown.errorCode());
    }

    @Test
    void dataSetWithEmptySegmentsThrowsEmptyPath() {
        Map<String, Object> root = map("name", "Ada");

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.dataSet(root, Collections.<String>emptyList(), "Grace"));

        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, thrown.errorCode());
    }

    @Test
    void emptyPathFromDataGetMessageNamesDataGet() {
        Map<String, Object> root = map("name", "Ada");

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.dataGet(root, Collections.<String>emptyList(), null));

        assertEquals(
                "diwan.collections.EMPTY_PATH: " + DATA_GET_MEMBER + " segments must not be empty",
                thrown.getMessage());
    }

    @Test
    void emptyPathFromDataSetMessageNamesDataSet() {
        Map<String, Object> root = map("name", "Ada");

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.dataSet(root, Collections.<String>emptyList(), "Grace"));

        assertEquals(
                "diwan.collections.EMPTY_PATH: " + DATA_SET_MEMBER + " segments must not be empty",
                thrown.getMessage());
    }

    @Test
    void emptyPathFromDataGetContextHoldsOnlyTheMemberName() {
        Map<String, Object> root = map("name", "Ada");

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.dataGet(root, Collections.<String>emptyList(), null));

        assertEquals(map("member", DATA_GET_MEMBER), thrown.context());
    }

    @Test
    void emptyPathFromDataSetContextNeverHoldsTheStoredValue() {
        Map<String, Object> root = map("name", "Ada");

        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.dataSet(root, Collections.<String>emptyList(),
                        new PathFixtures.Exploding()));

        assertEquals(map("member", DATA_SET_MEMBER), thrown.context());
    }

    @Test
    void emptyPathContextCannotBeChanged() {
        Map<String, Object> root = map("name", "Ada");
        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> Arr.dataGet(root, Collections.<String>emptyList(), null));

        assertThrows(UnsupportedOperationException.class, () -> thrown.context().put("x", 1));
    }

    @Test
    void newCodesHaveTheirKinds() {
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.PATH_MALFORMED.kind());
        assertEquals(ErrorKind.DATA, DiwanCollectionsErrorCode.PATH_SET_CONFLICT.kind());
        assertEquals(ErrorKind.DATA, DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT.kind());
        assertEquals(ErrorKind.DATA, DiwanCollectionsErrorCode.PATH_CYCLE.kind());
    }

    @Test
    void newCodesAreNamespacedWithTheirNames() {
        assertEquals(NAMESPACE_PREFIX + "PATH_MALFORMED",
                DiwanCollectionsErrorCode.PATH_MALFORMED.code());
        assertEquals(NAMESPACE_PREFIX + "PATH_SET_CONFLICT",
                DiwanCollectionsErrorCode.PATH_SET_CONFLICT.code());
        assertEquals(NAMESPACE_PREFIX + "PATH_KEY_NOT_SEGMENT",
                DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT.code());
        assertEquals(NAMESPACE_PREFIX + "PATH_CYCLE",
                DiwanCollectionsErrorCode.PATH_CYCLE.code());
    }

    @Test
    void newCodesContextKeysAreExact() {
        assertEquals(List.of(MEMBER_KEY, POSITION_KEY),
                List.copyOf(DiwanCollectionsErrorCode.PATH_MALFORMED.contextKeys()));
        assertEquals(List.of(MEMBER_KEY, POSITION_KEY, "actual"),
                List.copyOf(DiwanCollectionsErrorCode.PATH_SET_CONFLICT.contextKeys()));
        assertEquals(List.of(MEMBER_KEY, DEPTH_KEY),
                List.copyOf(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT.contextKeys()));
        assertEquals(List.of(MEMBER_KEY, DEPTH_KEY),
                List.copyOf(DiwanCollectionsErrorCode.PATH_CYCLE.contextKeys()));
    }

    @Test
    void pathMalformedFactoryBuildsCodeMessageAndContext() {
        DiwanCollectionsException error = CollectionErrors.pathMalformed("dataGet", 2);

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertEquals(
                "diwan.collections.PATH_MALFORMED: dataGet path has an empty segment at"
                        + " position 2",
                error.getMessage());
        assertEquals(map(MEMBER_KEY, "dataGet", POSITION_KEY, 2), error.context());
    }

    @Test
    void pathSetConflictFactoryKeepsOnlyTheClassNameOfTheValue() {
        DiwanCollectionsException error =
                CollectionErrors.pathSetConflict("dataSet", 1, new PathFixtures.Exploding());

        String actual = PathFixtures.Exploding.class.getName();
        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals(
                "diwan.collections.PATH_SET_CONFLICT: dataSet cannot write segment 1 into a value"
                        + " of type " + actual,
                error.getMessage());
        assertEquals(map(MEMBER_KEY, "dataSet", POSITION_KEY, 1, "actual", actual),
                error.context());
    }

    @Test
    void pathSetConflictFactoryNamesAStoredNullAsNull() {
        DiwanCollectionsException error = CollectionErrors.pathSetConflict("dataSet", 0, null);

        assertEquals("null", error.context().get("actual"));
    }

    @Test
    void pathKeyNotSegmentFactoryBuildsCodeMessageAndContext() {
        DiwanCollectionsException error = CollectionErrors.pathKeyNotSegment("dot", 3);

        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, error.errorCode());
        assertEquals(
                "diwan.collections.PATH_KEY_NOT_SEGMENT: dot met a key that is empty or holds a"
                        + " dot at depth 3",
                error.getMessage());
        assertEquals(map(MEMBER_KEY, "dot", DEPTH_KEY, 3), error.context());
    }

    @Test
    void pathCycleFactoryBuildsCodeMessageAndContext() {
        DiwanCollectionsException error = CollectionErrors.pathCycle("dot", 4);

        assertEquals(DiwanCollectionsErrorCode.PATH_CYCLE, error.errorCode());
        assertEquals("diwan.collections.PATH_CYCLE: dot met a cycle at depth 4",
                error.getMessage());
        assertEquals(map(MEMBER_KEY, "dot", DEPTH_KEY, 4), error.context());
    }

    @Test
    void pathValueTypeMismatchFactoryHasNoPathText() {
        DiwanCollectionsException error =
                CollectionErrors.pathValueTypeMismatch(Integer.class, String.class);

        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, error.errorCode());
        assertEquals(
                "diwan.collections.PATH_VALUE_TYPE_MISMATCH: getAs value is java.lang.String,"
                        + " expected java.lang.Integer",
                error.getMessage());
        assertEquals(map(MEMBER_KEY, "getAs", "expected", "java.lang.Integer",
                "actual", "java.lang.String"), error.context());
    }
}
