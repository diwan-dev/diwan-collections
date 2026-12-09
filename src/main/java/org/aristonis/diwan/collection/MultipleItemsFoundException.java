// --- about start ---
// desc: Thrown when a lookup expected one element and found several.
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.Collections;

/**
 * Signals that a lookup on an {@link EnumerableList} expected one element and found several.
 *
 * <p>{@code sole()} and {@code sole(Predicate)} throw it when more than one element matches.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#MULTIPLE_ITEMS_FOUND} and its context
 * holds the key {@code count}, the number of elements that matched.
 */
public final class MultipleItemsFoundException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the given number of matching elements.
     *
     * @param count the number of elements that matched
     */
    public MultipleItemsFoundException(int count) {
        super(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, count + " items were found.",
                Collections.<String, Object>singletonMap("count", count));
    }

    /**
     * Returns the number of elements that matched.
     *
     * @return the match count given at construction
     */
    public int getCount() {
        return (Integer) context().get("count");
    }
}
