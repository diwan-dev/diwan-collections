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
    void valuesListTheSevenCodesInOrder() {
        List<String> names = Arrays.stream(DiwanCollectionsErrorCode.values())
                .map(Enum::name)
                .collect(Collectors.toList());

        assertEquals(
                List.of(
                        "ITEM_NOT_FOUND",
                        "MULTIPLE_ITEMS_FOUND",
                        "RANGE_TOO_LARGE",
                        "PAD_SIZE_TOO_LARGE",
                        "NULL_SORT_KEY",
                        "NULL_FLAT_MAP_RESULT",
                        "NULL_CALLBACK_RESULT"),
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

        assertEquals(7, codes.size());
    }

    @Test
    void enumImplementsTheSharedErrorCodeContract() {
        assertTrue(ErrorCode.class.isAssignableFrom(DiwanCollectionsErrorCode.class));
    }

    private static List<String> keys(DiwanCollectionsErrorCode code) {
        return List.copyOf(code.contextKeys());
    }
}
