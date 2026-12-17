// --- about start ---
// desc: Thrown for a step below one.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a step below one.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#STEP_TOO_SMALL} and
 * its context holds the key {@code step}.
 */
public final class DiwanCollectionsStepTooSmallException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param member the name of the operation that rejected the step
     * @param step the requested step
     * @throws NullPointerException if member is {@code null}
     */
    public DiwanCollectionsStepTooSmallException(String member, int step) {
        super(DiwanCollectionsErrorCode.STEP_TOO_SMALL,
                member + " step must be at least 1: " + step,
                ExceptionContext.of("step", step));
    }
}
