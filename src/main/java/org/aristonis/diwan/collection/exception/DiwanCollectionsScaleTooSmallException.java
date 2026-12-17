// --- about start ---
// desc: Thrown for a scale below zero.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a scale below zero.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#SCALE_TOO_SMALL} and
 * its context holds the key {@code scale}.
 */
public final class DiwanCollectionsScaleTooSmallException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param member the name of the operation that rejected the scale
     * @param scale the requested scale
     * @throws NullPointerException if member is {@code null}
     */
    public DiwanCollectionsScaleTooSmallException(String member, int scale) {
        super(DiwanCollectionsErrorCode.SCALE_TOO_SMALL,
                member + " scale must be at least 0: " + scale,
                ExceptionContext.of("scale", scale));
    }
}
