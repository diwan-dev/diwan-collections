// --- about start ---
// desc: Tests the collections error codes: namespace, code form, case name, unmodifiable context
// keys and unique codes. The shipped names, kinds and context keys are checked by the pin test.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.aristonis.diwan.contracts.error.ErrorCode;
import org.junit.jupiter.api.Test;

class DiwanCollectionsErrorCodeTest {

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

        assertEquals(DiwanCollectionsErrorCode.values().length, codes.size());
    }

    @Test
    void enumImplementsTheSharedErrorCodeContract() {
        assertTrue(ErrorCode.class.isAssignableFrom(DiwanCollectionsErrorCode.class));
    }
}
