// --- about start ---
// desc: Signals that a source the chain owns failed with a checked exception on close.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals that a source the chain owns failed with a checked exception when it was closed.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#SOURCE_CLOSE_FAILED} and its context
 * is empty. The checked exception is the cause.
 */
public final class DiwanCollectionsSourceCloseFailedException
        extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the failed close.
     *
     * @param cause the checked exception that {@code close()} threw
     */
    public DiwanCollectionsSourceCloseFailedException(Exception cause) {
        super(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED,
                "the source failed to close",
                ExceptionContext.of(), cause);
    }
}
