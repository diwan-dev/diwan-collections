// --- about start ---
// desc: Signals that an operation received an empty list of path segments.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals that an operation received an empty list of path segments.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#EMPTY_PATH} and
 * its context holds the key
 * {@code member}, the name of the operation that rejected the path.
 */
public final class DiwanCollectionsEmptyPathException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the given context.
     *
     * @param member the name of the operation that rejected the path
     * @throws NullPointerException if member is {@code null}
     */
    public DiwanCollectionsEmptyPathException(String member) {
        super(DiwanCollectionsErrorCode.EMPTY_PATH,
                member + " segments must not be empty",
                ExceptionContext.of("member", member));
    }
}
