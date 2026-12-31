// --- about start ---
// desc: Read-only base class for list implementations; refuses every mutator and holds the
//   protected result and sameness hooks.
// outline: newList, sameness, the final mutators
// --- about end ---
package org.aristonis.diwan.collection.list;

import java.util.AbstractList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import org.aristonis.diwan.collection.EnumerableList;

/**
 * Base class for read-only {@link EnumerableList} implementations.
 *
 * <p>A subclass supplies {@link #get(int)} and {@link #size()}. Every method that would change
 * the list throws {@link UnsupportedOperationException}, and {@link #subList(int, int)} returns an
 * unmodifiable view. Every change method is {@code final}, so a subclass cannot make the list
 * writable.
 *
 * <p>The class is not marked {@link java.util.RandomAccess}; a subclass declares it when its
 * {@code get} runs in constant time.
 *
 * <p>{@code removeFirst} and {@code removeLast} refuse like the other change methods. On Java 21
 * and later they override the {@link List} methods of the same name, so an empty list refuses them
 * the same way. {@code reversed()} on Java 21 and later returns a plain read-only {@link List}
 * view, not an {@link EnumerableList}.
 *
 * <p>A subclass can shape what its operations return and how they compare elements by overriding
 * {@link #newList(List)} and {@link #sameness(Object)}. Both have defaults, so a subclass that
 * overrides neither behaves as a plain list. The default {@code newList} keeps the list it
 * receives instead of copying it. The {@code groupBy} operation builds each group through
 * {@code newList}.
 *
 * @param <T> the element type
 */
public abstract class AbstractEnumerableList<T> extends AbstractList<T>
        implements EnumerableList<T> {

    static final String READ_ONLY = "read-only";

    /**
     * Creates the base state for a subclass.
     */
    protected AbstractEnumerableList() {
        super();
    }

    /**
     * Builds the result of an operation that keeps elements of this list.
     *
     * <p>The library calls this method from the thread that runs the operation, once per result
     * list (twice for {@code partition}), once per inner list for {@code chunk},
     * {@code chunkWhile}, {@code chunkBy}, {@code split}, {@code splitIn} and {@code sliding},
     * and not at all for an empty result of those. {@code mode()} calls it once per call, also
     * for an empty result, and its result is never this list. The argument is a working list
     * that nothing else holds and the library no longer changes. The argument holds exactly the
     * result elements in order, and it may include {@code null}. The default keeps it as the
     * storage of the result, without a copy. An override may do the same; it must not keep
     * another reference that changes the list later, and an override that passes a list to
     * {@code super.newList} must pass one that nothing else changes.
     *
     * <p>The return value must be a read-only list that holds exactly those elements in that
     * order, and it must not be this list. The default returns a plain read-only list. The method
     * must not change this list. The method returns a new list on every call: never a cached or
     * shared instance, because the inner lists of one result must be different objects.
     *
     * <p>The operations that call it are {@code sortedBy}, {@code sortUsing}, {@code unique} (both
     * forms), {@code duplicates()}, {@code diff}, {@code intersection}, {@code filter},
     * {@code reject}, {@code concat}, {@code reverse}, {@code shuffled},
     * {@code partition}, {@code take}, {@code takeLast}, {@code skip}, {@code slice}, {@code nth},
     * {@code forPage}, {@code takeUntil}, {@code takeWhile}, {@code skipUntil},
     * {@code skipWhile}, {@code chunk}, {@code chunkWhile}, {@code chunkBy}, {@code split},
     * {@code splitIn}, {@code sliding}, {@code mode()} and {@code groupBy}, which calls it
     * once per group in key order. The outer list of {@code chunk}, {@code chunkWhile},
     * {@code chunkBy}, {@code split}, {@code splitIn} and {@code sliding} is a plain list and
     * does not call this method. The outer map of {@code groupBy} is a plain map
     * and does not call it. {@code pad}, {@code applyWhenEmpty}, {@code map}, {@code pluck},
     * {@code flatMap}, {@code zip}, {@code zipAll} and {@code duplicates(function)} never call it.
     * The scalar aggregates {@code sum}, {@code sumDouble}, {@code sumDecimal}, {@code avg},
     * {@code median}, {@code min}, {@code max}, {@code percentage}, {@code percentageDecimal},
     * {@code reduce} and {@code every}, and {@code mode(Function)} never call it either: the
     * aggregates return a scalar, and {@code mode(Function)} returns a list built without this
     * method.
     *
     * <p>A {@code null} return throws a {@code DiwanCollectionsException} with the code
     * {@code NULL_CALLBACK_RESULT}, the member set to the operation name (mode for {@code mode()})
     * and the argument set to {@code newList}.
     *
     * @param elements the elements of the result, in order
     * @return the read-only result list
     */
    protected EnumerableList<T> newList(List<T> elements) {
        return CopiedEnumerableList.keeping(elements);
    }

    /**
     * Returns the key that decides whether two elements count as the same.
     *
     * <p>{@code unique()}, {@code duplicates()}, {@code diff} and {@code intersection} call it for
     * the elements of this list and for the elements of the other iterable, and {@code mode()}
     * calls it once per non-null element of this list. All of them compare the keys with
     * {@code equals} and {@code hashCode}.
     *
     * <p>The method must be a pure function of the element: the same key for equal use and no side
     * effects. It must accept any object, including {@code null} and objects of other types. A
     * {@code null} result is replaced by the element itself. The default returns the element.
     *
     * <p>{@code unique(function)}, {@code duplicates(function)}, {@code contains},
     * {@code indexOf}, {@code equals} and {@code mode(Function)} never call it.
     *
     * @param element an element of this list or of the other iterable, possibly null
     * @return the key of the element
     */
    protected Object sameness(Object element) {
        return element;
    }

    /**
     * Tells whether the list has no elements.
     *
     * @return {@code true} when {@link #size()} is zero
     */
    @Override
    public boolean isEmpty() {
        return size() == 0;
    }

    /**
     * Returns an unmodifiable view of a range of this list.
     *
     * @param fromIndex the start of the range, inclusive
     * @param toIndex the end of the range, exclusive
     * @return an unmodifiable view of the range
     * @throws IndexOutOfBoundsException if an index is out of range
     * @throws IllegalArgumentException if {@code fromIndex} is greater than {@code toIndex}
     */
    @Override
    public List<T> subList(int fromIndex, int toIndex) {
        return java.util.Collections.unmodifiableList(super.subList(fromIndex, toIndex));
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param element ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final boolean add(T element) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param index ignored
     * @param element ignored
     * @throws UnsupportedOperationException always
     */
    @Override
    public final void add(int index, T element) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param elements ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final boolean addAll(Collection<? extends T> elements) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param index ignored
     * @param elements ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final boolean addAll(int index, Collection<? extends T> elements) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param index ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final T remove(int index) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param element ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final boolean remove(Object element) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param elements ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final boolean removeAll(Collection<?> elements) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param elements ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final boolean retainAll(Collection<?> elements) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param filter ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final boolean removeIf(Predicate<? super T> filter) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param operator ignored
     * @throws UnsupportedOperationException always
     */
    @Override
    public final void replaceAll(UnaryOperator<T> operator) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param comparator ignored
     * @throws UnsupportedOperationException always
     */
    @Override
    public final void sort(Comparator<? super T> comparator) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @throws UnsupportedOperationException always
     */
    @Override
    public final void clear() {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @param index ignored
     * @param element ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final T set(int index, T element) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @return the removed element, which is never returned
     * @throws UnsupportedOperationException always
     */
    public final T removeFirst() {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the list is read-only.
     *
     * @return the removed element, which is never returned
     * @throws UnsupportedOperationException always
     */
    public final T removeLast() {
        throw new UnsupportedOperationException(READ_ONLY);
    }
}
