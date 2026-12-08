package org.aristonis.diwan.collection;

/**
 * Names the order in which {@link EnumerableList#sortBy(java.util.function.Function, SortDirection)}
 * arranges its elements.
 */
public enum SortDirection {

    /**
     * Ascending order, from the smallest key to the largest.
     */
    ASC,

    /**
     * Descending order, from the largest key to the smallest, where equal keys keep the receiver
     * order.
     */
    DESC
}
