// --- about start ---
// desc: Thrown for a count below zero.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a count below zero.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#COUNT_TOO_SMALL} and
 * its context holds the key {@code count}.
 */
public final class DiwanCollectionsCountTooSmallException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param member the name of the operation that rejected the count
     * @param count the requested count
     * @throws NullPointerException if member is {@code null}
     */
    public DiwanCollectionsCountTooSmallException(String member, int count) {
        super(DiwanCollectionsErrorCode.COUNT_TOO_SMALL,
                member + " count must be at least 0: " + count,
                ExceptionContext.of("count", count));
    }
}
