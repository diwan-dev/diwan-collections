// --- about start ---
// desc: Signals that a string path is empty or has an empty segment.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals that a string path is empty or has an empty segment.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#PATH_MALFORMED} and
 * its context holds the keys {@code member}
 * and {@code position}: the operation name and the index of the empty segment.
 */
public final class DiwanCollectionsPathMalformedException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the given context.
     *
     * @param member the name of the operation that rejected the path
     * @param position the index of the empty segment
     * @throws NullPointerException if member is {@code null}
     */
    public DiwanCollectionsPathMalformedException(String member, int position) {
        super(DiwanCollectionsErrorCode.PATH_MALFORMED,
                member + " path has an empty segment at position " + position,
                ExceptionContext.of("member", member, "position", position));
    }
}
