// --- about start ---
// desc: Thrown when a cross join would have more rows than a list can hold.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals a cross join whose result would have more rows than a list can hold.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#PRODUCT_TOO_LARGE} and its context holds
 * the key {@code sizes}, an immutable list of every input list size.
 *
 * <p>The message prints at most 16 sizes. A longer list prints its
 * first 16 sizes, then {@code ", ... (N lists)]"}, for example
 * {@code cross join of sizes [2, 2, ... (40 lists)] is too large} with the first sixteen sizes
 * in place of the first two shown here. The context keeps every size.
 */
public final class DiwanCollectionsProductTooLargeException extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /** The most sizes the message prints before it shortens the list. */
    static final int MAX_SIZES_IN_MESSAGE = 16;

    /**
     * Creates the exception for the input sizes.
     *
     * @param sizes the size of every input list, the receiving list first
     * @throws NullPointerException if {@code sizes} or one of its elements is null
     */
    public DiwanCollectionsProductTooLargeException(List<Integer> sizes) {
        super(DiwanCollectionsErrorCode.PRODUCT_TOO_LARGE,
                "cross join of sizes " + messageSizes(readOnlyCopy(sizes)) + " is too large",
                ExceptionContext.of("sizes", readOnlyCopy(sizes)));
    }

    private static String messageSizes(List<Integer> sizes) {
        if (sizes.size() <= MAX_SIZES_IN_MESSAGE) {
            return sizes.toString();
        }
        String head = sizes.subList(0, MAX_SIZES_IN_MESSAGE).toString();
        return head.substring(0, head.length() - 1) + ", ... (" + sizes.size() + " lists)]";
    }

    // List.copyOf would do this, but it needs Android API 30 and the package supports API 28.
    private static List<Integer> readOnlyCopy(List<Integer> sizes) {
        List<Integer> copy = new ArrayList<>(sizes);
        for (Integer size : copy) {
            Objects.requireNonNull(size, "sizes element");
        }
        return Collections.unmodifiableList(copy);
    }
}
