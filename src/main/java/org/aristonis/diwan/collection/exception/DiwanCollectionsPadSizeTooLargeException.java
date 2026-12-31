// --- about start ---
// desc: Thrown for a pad size that no list can reach.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a pad size that no list can reach.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#PAD_SIZE_TOO_LARGE} and
 * its context holds the key {@code size}.
 */
public final class DiwanCollectionsPadSizeTooLargeException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param size the requested size
     */
    public DiwanCollectionsPadSizeTooLargeException(int size) {
        super(DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE,
                "pad size " + size + " is too large",
                ExceptionContext.of("size", size));
    }
}
