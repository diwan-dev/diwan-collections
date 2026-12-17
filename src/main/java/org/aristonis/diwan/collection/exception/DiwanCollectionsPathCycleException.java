// --- about start ---
// desc: Signals that a map or list is already on the branch being flattened.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals that a map or list is already on the branch being flattened.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#PATH_CYCLE} and
 * its context holds the keys {@code member} and
 * {@code depth}: the operation name and the nesting depth where the cycle closed.
 */
public final class DiwanCollectionsPathCycleException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the given context.
     *
     * @param member the name of the operation that flattened
     * @param depth the nesting depth where the cycle closed
     * @throws NullPointerException if member is {@code null}
     */
    public DiwanCollectionsPathCycleException(String member, int depth) {
        super(DiwanCollectionsErrorCode.PATH_CYCLE,
                member + " met a cycle at depth " + depth,
                ExceptionContext.of("member", member, "depth", depth));
    }
}
