// --- about start ---
// desc: Thrown when a values list has a different size than its key list.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a values list whose size differs from the key list.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#SIZE_MISMATCH} and its context holds the
 * keys {@code keyCount} and {@code valueCount}.
 */
public final class DiwanCollectionsSizeMismatchException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the two sizes.
     *
     * @param keyCount the number of keys
     * @param valueCount the number of values
     */
    public DiwanCollectionsSizeMismatchException(int keyCount, int valueCount) {
        super(DiwanCollectionsErrorCode.SIZE_MISMATCH,
                keyCount + " keys but " + valueCount + " values",
                ExceptionContext.of("keyCount", keyCount, "valueCount", valueCount));
    }
}
