// --- about start ---
// desc: The finders of the lazy view: the first item or a coded error, the only item, and the
//   position of the first match, each over one terminal pass.
// outline: LazyFinders, firstOrFail, sole, search
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.Iterator;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.LazyEnumerable;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;

/**
 * The finders of {@link LazyEnumerable}: each reads one pass of the view, stops at the deciding
 * item and closes the source once. The class is public only because the defaults of the root
 * interface call it; it is not part of the API.
 *
 * <p>Every method reads the view once, as one terminal pass. An endless view ends only when the
 * method finds its item. A stored {@code null} is an item like any other.
 */
public final class LazyFinders {

    /** The number a {@code sole} error reports: the first item and the one that broke it. */
    private static final int SECOND_ITEM_COUNT = 2;

    private LazyFinders() {
    }

    /**
     * Returns the first item of {@code view}, which may be {@code null}, and stops there.
     *
     * @param view the view to read
     * @param <T>  the element type
     * @return the first item
     * @throws DiwanCollectionsItemNotFoundException if the view has no item
     */
    public static <T> T firstOrFail(LazyEnumerable<T> view) {
        return LazyPass.run(view, true, pass -> {
            for (T item : pass) {
                return item;
            }
            throw new DiwanCollectionsItemNotFoundException();
        });
    }

    /**
     * Returns the only item of {@code view}, which may be {@code null}. The read stops at the
     * second item without taking it.
     *
     * @param view the view to read
     * @param <T>  the element type
     * @return the only item
     * @throws DiwanCollectionsItemNotFoundException      if the view has no item
     * @throws DiwanCollectionsMultipleItemsFoundException if the view has a second item; its
     *                                                    count is the number found before the
     *                                                    search stopped
     */
    public static <T> T sole(LazyEnumerable<T> view) {
        return LazyPass.run(view, true, pass -> {
            Iterator<T> it = pass.iterator();
            if (!it.hasNext()) {
                throw new DiwanCollectionsItemNotFoundException();
            }
            T only = it.next();
            if (it.hasNext()) {
                throw new DiwanCollectionsMultipleItemsFoundException(SECOND_ITEM_COUNT);
            }
            return only;
        });
    }

    /**
     * Returns the zero-based position, in {@code view}, of the first item that {@code test}
     * accepts, and stops there.
     *
     * @param view the view to read
     * @param test the test for the wanted item
     * @param <T>  the element type
     * @return the position, or an empty result when no item matches
     * @throws NullPointerException if {@code test} is {@code null}; the view is not read
     */
    public static <T> OptionalLong search(LazyEnumerable<T> view, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return LazyPass.run(view, true, pass -> {
            long position = 0;
            for (T item : pass) {
                if (test.test(item)) {
                    return OptionalLong.of(position);
                }
                position++;
            }
            return OptionalLong.empty();
        });
    }
}
