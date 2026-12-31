// --- about start ---
// desc: Thrown for a sort key function that returned null.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a sort key function that returned null.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#NULL_SORT_KEY} and
 * its context holds the key {@code index}.
 */
public final class DiwanCollectionsNullSortKeyException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the rejected value.
     *
     * @param member the operation that read the key, for example {@code sortedBy}
     * @param index the position of the element whose key was null
     * @throws NullPointerException if member is {@code null}
     */
    public DiwanCollectionsNullSortKeyException(String member, int index) {
        super(DiwanCollectionsErrorCode.NULL_SORT_KEY,
                member + " key is null at index " + index,
                ExceptionContext.of("index", index));
    }
}
