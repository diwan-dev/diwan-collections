// --- about start ---
// desc: Thrown for a sum that overflows a long.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a sum that overflows a long.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#SUM_OVERFLOW} and
 * its context is empty.
 */
public final class DiwanCollectionsSumOverflowException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     */
    public DiwanCollectionsSumOverflowException() {
        super(DiwanCollectionsErrorCode.SUM_OVERFLOW,
                "sum overflows a long",
                ExceptionContext.of());
    }
}
