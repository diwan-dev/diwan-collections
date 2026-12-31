// --- about start ---
// desc: Thrown for a flatMap function that returned null.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a flatMap function that returned null.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#NULL_FLAT_MAP_RESULT} and
 * its context holds the key {@code index}.
 */
public final class DiwanCollectionsNullFlatMapResultException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param index the position of the element whose result was null
     */
    public DiwanCollectionsNullFlatMapResultException(int index) {
        super(DiwanCollectionsErrorCode.NULL_FLAT_MAP_RESULT,
                "flatMap result is null at index " + index,
                ExceptionContext.of("index", index));
    }
}
