// --- about start ---
// desc: Tests the shipped error codes: names, order, namespace, kinds and context keys.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.aristonis.diwan.contracts.error.ErrorCode;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class DiwanCollectionsErrorCodeTest {

    @Test
    void valuesListTheFourteenCodesInOrder() {
        List<String> names = Arrays.stream(DiwanCollectionsErrorCode.values())
                .map(Enum::name)
                .collect(Collectors.toList());
        List<String> shippedNames = List.of(
                "ITEM_NOT_FOUND",
                "MULTIPLE_ITEMS_FOUND",
                "RANGE_TOO_LARGE",
                "PAD_SIZE_TOO_LARGE",
                "NULL_SORT_KEY",
                "NULL_FLAT_MAP_RESULT",
                "NULL_CALLBACK_RESULT");

        assertEquals(shippedNames, names.subList(0, shippedNames.size()));
        assertEquals(
                List.of(
                        "ITEM_NOT_FOUND",
                        "MULTIPLE_ITEMS_FOUND",
                        "RANGE_TOO_LARGE",
                        "PAD_SIZE_TOO_LARGE",
                        "NULL_SORT_KEY",
                        "NULL_FLAT_MAP_RESULT",
                        "NULL_CALLBACK_RESULT",
                        "GROUP_COUNT_TOO_SMALL",
                        "STEP_TOO_SMALL",
                        "SIZE_TOO_SMALL",
                        "SUM_OVERFLOW",
                        "SCALE_TOO_SMALL",
                        "PATH_VALUE_TYPE_MISMATCH",
                        "EMPTY_PATH"),
                names);
    }

    @Test
    void everyCodeUsesTheCollectionsNamespace() {
        for (DiwanCollectionsErrorCode code : DiwanCollectionsErrorCode.values()) {
            assertEquals("diwan.collections", code.namespace(), code.name());
        }
    }

    @Test
    void codeIsNamespaceDotCaseName() {
        for (DiwanCollectionsErrorCode code : DiwanCollectionsErrorCode.values()) {
            assertEquals("diwan.collections." + code.name(), code.code(), code.name());
        }
    }

    @Test
    void caseNameEqualsEnumName() {
        for (DiwanCollectionsErrorCode code : DiwanCollectionsErrorCode.values()) {
            assertEquals(code.name(), code.caseName());
        }
    }

    @Test
    void kindSeparatesDataCodesFromUsageCodes() {
        assertEquals(ErrorKind.DATA, DiwanCollectionsErrorCode.ITEM_NOT_FOUND.kind());
        assertEquals(ErrorKind.DATA, DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.RANGE_TOO_LARGE.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.NULL_SORT_KEY.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.NULL_FLAT_MAP_RESULT.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.STEP_TOO_SMALL.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.SIZE_TOO_SMALL.kind());
        assertEquals(ErrorKind.DATA, DiwanCollectionsErrorCode.SUM_OVERFLOW.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.SCALE_TOO_SMALL.kind());
        assertEquals(ErrorKind.DATA, DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH.kind());
        assertEquals(ErrorKind.USAGE, DiwanCollectionsErrorCode.EMPTY_PATH.kind());
    }

    @Test
    void contextKeysListTheDocumentedKeysInOrder() {
        assertEquals(List.of(), keys(DiwanCollectionsErrorCode.ITEM_NOT_FOUND));
        assertEquals(List.of("count"), keys(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND));
        assertEquals(List.of("from", "to"), keys(DiwanCollectionsErrorCode.RANGE_TOO_LARGE));
        assertEquals(List.of("size"), keys(DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE));
        assertEquals(List.of("index"), keys(DiwanCollectionsErrorCode.NULL_SORT_KEY));
        assertEquals(List.of("index"), keys(DiwanCollectionsErrorCode.NULL_FLAT_MAP_RESULT));
        assertEquals(List.of("member", "argument"),
                keys(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT));
        assertEquals(List.of("groups"), keys(DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL));
        assertEquals(List.of("step"), keys(DiwanCollectionsErrorCode.STEP_TOO_SMALL));
        assertEquals(List.of("size"), keys(DiwanCollectionsErrorCode.SIZE_TOO_SMALL));
        assertEquals(List.of(), keys(DiwanCollectionsErrorCode.SUM_OVERFLOW));
        assertEquals(List.of("scale"), keys(DiwanCollectionsErrorCode.SCALE_TOO_SMALL));
        assertEquals(List.of("path", "expected", "actual"),
                keys(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH));
        assertEquals(List.of("member"), keys(DiwanCollectionsErrorCode.EMPTY_PATH));
    }

    @Test
    void contextKeysCannotBeChanged() {
        Set<String> keys = DiwanCollectionsErrorCode.RANGE_TOO_LARGE.contextKeys();

        assertThrows(UnsupportedOperationException.class, () -> keys.add("extra"));
    }

    @Test
    void codeStringsAreUnique() {
        Set<String> codes = new HashSet<>();
        for (DiwanCollectionsErrorCode code : DiwanCollectionsErrorCode.values()) {
            codes.add(code.code());
        }

        assertEquals(14, codes.size());
    }

    @Test
    void enumImplementsTheSharedErrorCodeContract() {
        assertTrue(ErrorCode.class.isAssignableFrom(DiwanCollectionsErrorCode.class));
    }

    private static List<String> keys(DiwanCollectionsErrorCode code) {
        return List.copyOf(code.contextKeys());
    }
}
