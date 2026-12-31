// --- about start ---
// desc: The passed and failed halves that partition returns.
// outline: Partition, constructor, passed, failed, component1, component2
// --- about end ---
package org.aristonis.diwan.collection.list;

import org.aristonis.diwan.collection.EnumerableList;

/**
 * Holds the two halves produced by {@link EnumerableList#partition(java.util.function.Predicate)}.
 *
 * <p>This is a generic result holder, not a domain type. Both parts are read-only lists, so a
 * caller can read them but cannot change them. The holder is read through four accessors:
 * {@link #passed()} and {@link #failed()} return the two parts by name, and {@link #component1()}
 * and {@link #component2()} return the same parts for destructuring.
 *
 * <p>{@link #component1()} and {@link #component2()} exist so that Kotlin can destructure the
 * holder into its two parts.
 *
 * @param <T> the element type of both parts
 */
public final class Partition<T> {

    private final EnumerableList<T> passed;
    private final EnumerableList<T> failed;

    /**
     * Pairs the passed and the failed halves without checking them.
     *
     * @param passed the read-only list of passing elements
     * @param failed the read-only list of failing elements
     */
    public Partition(EnumerableList<T> passed, EnumerableList<T> failed) {
        this.passed = passed;
        this.failed = failed;
    }

    /**
     * Returns the elements for which the predicate returned {@code true}.
     *
     * @return the read-only list of passing elements, in receiver order, possibly empty
     */
    public EnumerableList<T> passed() {
        return passed;
    }

    /**
     * Returns the elements for which the predicate returned {@code false}.
     *
     * @return the read-only list of failing elements, in receiver order, possibly empty
     */
    public EnumerableList<T> failed() {
        return failed;
    }

    /**
     * Returns the same list as {@link #passed()}, for destructuring.
     *
     * @return the read-only list of passing elements, possibly empty
     */
    public EnumerableList<T> component1() {
        return passed;
    }

    /**
     * Returns the same list as {@link #failed()}, for destructuring.
     *
     * @return the read-only list of failing elements, possibly empty
     */
    public EnumerableList<T> component2() {
        return failed;
    }
}
