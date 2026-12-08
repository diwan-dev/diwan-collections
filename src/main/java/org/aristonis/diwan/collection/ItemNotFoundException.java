package org.aristonis.diwan.collection;

/**
 * Signals that a lookup on an {@link EnumerableList} found no matching element.
 *
 * <p>{@code firstOrFail()} and {@code sole()} throw it when the list is empty, and
 * {@code firstOrFail(Predicate)} and {@code sole(Predicate)} throw it when no element matches.
 */
public final class ItemNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with the fixed message {@code "No item was found."}.
     */
    public ItemNotFoundException() {
        super("No item was found.");
    }
}
