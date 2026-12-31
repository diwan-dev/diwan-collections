// --- about start ---
// desc: Signals that a path write met a value it cannot write into.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals that a path write met a value it cannot write into.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#PATH_SET_CONFLICT} and
 * its context holds the keys {@code member},
 * {@code position} and {@code actual}: the operation name, the index of the segment being
 * written and the class name of the value met.
 */
public final class DiwanCollectionsPathSetConflictException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the given context.
     *
     * @param member the name of the operation that wrote
     * @param position the index of the segment being written
     * @param actual the class name of the value met, or {@code "null"} for a stored null
     * @throws NullPointerException if member or actual is {@code null}
     */
    public DiwanCollectionsPathSetConflictException(String member, int position, String actual) {
        super(DiwanCollectionsErrorCode.PATH_SET_CONFLICT,
                member + " cannot write segment " + position + " into a value of type "
                        + actual,
                ExceptionContext.of("member", member, "position", position, "actual", actual));
    }
}
