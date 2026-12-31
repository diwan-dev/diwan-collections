// --- about start ---
// desc: Thrown for a size below one.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a size below one.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#SIZE_TOO_SMALL} and
 * its context holds the key {@code size}.
 */
public final class DiwanCollectionsSizeTooSmallException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param member the name of the operation that rejected the size
     * @param argument the name of the size argument
     * @param size the requested size
     * @throws NullPointerException if member or argument is {@code null}
     */
    public DiwanCollectionsSizeTooSmallException(String member, String argument, int size) {
        super(DiwanCollectionsErrorCode.SIZE_TOO_SMALL,
                member + " " + argument + " must be at least 1: " + size,
                ExceptionContext.of("size", size));
    }
}
