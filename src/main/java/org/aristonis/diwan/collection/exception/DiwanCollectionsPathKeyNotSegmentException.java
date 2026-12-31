// --- about start ---
// desc: Signals that a map key cannot be a path segment: null, not a String, empty or dotted.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals that a map key is null, not a String, empty or holds a dot, so it cannot be a path
 * segment.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#PATH_KEY_NOT_SEGMENT}
 * and its context holds the keys {@code member}
 * and {@code depth}: the operation name and the nesting depth of the key.
 */
public final class DiwanCollectionsPathKeyNotSegmentException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the given context.
     *
     * @param member the name of the operation that flattened
     * @param depth the nesting depth of the key
     * @throws NullPointerException if member is {@code null}
     */
    public DiwanCollectionsPathKeyNotSegmentException(String member, int depth) {
        super(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT,
                member + " met a key that is not a path segment at depth " + depth,
                ExceptionContext.of("member", member, "depth", depth));
    }
}
