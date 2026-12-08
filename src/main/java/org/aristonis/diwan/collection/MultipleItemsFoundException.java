package org.aristonis.diwan.collection;

/**
 * Signals that a lookup on an {@link EnumerableList} expected one element and found several.
 *
 * <p>{@code sole()} and {@code sole(Predicate)} throw it when more than one element matches.
 */
public final class MultipleItemsFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The number of elements that matched. */
    private final int count;

    /**
     * Creates the exception for the given number of matching elements.
     *
     * @param count the number of elements that matched
     */
    public MultipleItemsFoundException(int count) {
        super(count + " items were found.");
        this.count = count;
    }

    /**
     * Returns the number of elements that matched.
     *
     * @return the match count given at construction
     */
    public int getCount() {
        return count;
    }
}
