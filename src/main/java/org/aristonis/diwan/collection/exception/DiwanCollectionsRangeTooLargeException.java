// --- about start ---
// desc: Thrown for a range that holds more values than a list can contain.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a range that holds more values than a list can contain.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#RANGE_TOO_LARGE} and
 * its context holds the keys {@code from} and {@code to}.
 */
public final class DiwanCollectionsRangeTooLargeException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param from the first value of the range
     * @param to the last value of the range
     */
    public DiwanCollectionsRangeTooLargeException(int from, int to) {
        super(DiwanCollectionsErrorCode.RANGE_TOO_LARGE,
                "Range from " + from + " to " + to + " has more than " + Integer.MAX_VALUE
                        + " values.",
                ExceptionContext.of("from", from, "to", to));
    }
}
