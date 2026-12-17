// --- about start ---
// desc: Thrown for a callback or hook that returned null.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a callback or hook that returned null.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#NULL_CALLBACK_RESULT} and
 * its context holds the keys {@code member} and {@code argument}.
 */
public final class DiwanCollectionsNullCallbackResultException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param member the name of the operation that called it
     * @param argument the name of the callback argument
     * @throws NullPointerException if member or argument is {@code null}
     */
    public DiwanCollectionsNullCallbackResultException(String member, String argument) {
        super(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT,
                member + " " + argument + " returned null",
                ExceptionContext.of("member", member, "argument", argument));
    }
}
