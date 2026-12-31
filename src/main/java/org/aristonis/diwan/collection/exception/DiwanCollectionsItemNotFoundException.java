// --- about start ---
// desc: Thrown when a lookup on a list finds no matching element.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;

/**
 * Signals that a lookup on an {@link EnumerableList} found no matching element.
 *
 * <p>{@code firstOrFail()} and {@code sole()} throw it when the list is empty, and
 * {@code firstOrFail(Predicate)} and {@code sole(Predicate)} throw it when no element matches.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#ITEM_NOT_FOUND} and its context is
 * empty.
 */
public final class DiwanCollectionsItemNotFoundException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with the fixed text {@code "No item was found."}.
     */
    public DiwanCollectionsItemNotFoundException() {
        super(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, "No item was found.",
                ExceptionContext.of());
    }
}
