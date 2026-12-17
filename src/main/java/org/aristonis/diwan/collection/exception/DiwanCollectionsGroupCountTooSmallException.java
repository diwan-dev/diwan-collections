// --- about start ---
// desc: Thrown for a group count below one.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a group count below one.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#GROUP_COUNT_TOO_SMALL} and
 * its context holds the key {@code groups}.
 */
public final class DiwanCollectionsGroupCountTooSmallException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param member the name of the operation that rejected the count
     * @param groups the requested group count
     * @throws NullPointerException if member is {@code null}
     */
    public DiwanCollectionsGroupCountTooSmallException(String member, int groups) {
        super(DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL,
                member + " groups must be at least 1: " + groups,
                ExceptionContext.of("groups", groups));
    }
}
