// --- about start ---
// desc: Tests the source-close exception class: code, kind, cause, empty context, message.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class SourceCloseFailedExceptionTest {

    @Test
    void carriesCodeKindCauseAndEmptyContext() {
        IOException cause = new IOException("disk gone");

        DiwanCollectionsSourceCloseFailedException error =
                new DiwanCollectionsSourceCloseFailedException(cause);

        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
        assertEquals(ErrorKind.ENVIRONMENT, error.errorCode().kind());
        assertSame(cause, error.getCause());
        assertTrue(error.context().isEmpty());
    }

    @Test
    void messageHasPrefixAndNoCauseText() {
        DiwanCollectionsSourceCloseFailedException error =
                new DiwanCollectionsSourceCloseFailedException(new IOException("secret detail"));

        assertTrue(error.getMessage().startsWith("diwan.collections.SOURCE_CLOSE_FAILED: "));
        assertFalse(error.getMessage().contains("secret detail"));
    }
}
