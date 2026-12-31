// --- about start ---
// desc: Library-internal gateway that lets other packages of the library build and read the
//   list parts without making them public.
// outline: copying, keeping, adopting, isCopied, isOwn, newListOf, samenessOf
// --- about end ---
package org.aristonis.diwan.collection.list;

import java.util.List;
import org.aristonis.diwan.collection.EnumerableList;

/**
 * Library-internal gateway to the list package parts that stay package-private.
 *
 * <p>This class is {@code @hidden}: it is library-internal and application code never calls it.
 * {@code newListOf} and {@code samenessOf} open the protected hooks of
 * {@link AbstractEnumerableList} only for the library.
 *
 * <p><b>Thread safety.</b> The class holds no state, so its methods are safe to call from any
 * thread. The lists they return follow the rules of their own class.
 *
 * @hidden
 */
public final class ListBridge {

    private ListBridge() {
    }

    /**
     * Returns a read-only list over a copy of the given elements.
     *
     * @param source the elements to copy
     * @param <T> the element type
     * @return a list that does not see a later change to {@code source}
     * @throws NullPointerException if {@code source} is {@code null}
     */
    public static <T> EnumerableList<T> copying(List<? extends T> source) {
        return new CopiedEnumerableList<>(source);
    }

    /**
     * Returns a read-only list that reads from a fresh list, without a copy.
     *
     * @param fresh the working list the caller just built; the caller must not use or change it
     *     afterwards
     * @param <T> the element type
     * @return a list that reads from {@code fresh}
     * @throws NullPointerException with message {@code elements} if {@code fresh} is {@code null}
     */
    public static <T> EnumerableList<T> keeping(List<T> fresh) {
        return CopiedEnumerableList.keeping(fresh);
    }

    /**
     * Returns a read-only list that reads from the given list, without a copy.
     *
     * @param source the list to read from; the caller must not change it afterwards
     * @param <T> the element type
     * @return a list that reads from {@code source}
     * @throws NullPointerException if {@code source} is {@code null}
     */
    public static <T> EnumerableList<T> adopting(List<T> source) {
        return new AdoptedEnumerableList<>(source);
    }

    /**
     * Tells whether a list is the library's copied list.
     *
     * @param list the object to test, may be {@code null}
     * @return {@code true} if {@code list} is a copied list
     */
    public static boolean isCopied(Object list) {
        return list instanceof CopiedEnumerableList;
    }

    /**
     * Tells whether a list is one of the library's own lists, copied or adopted.
     *
     * @param list the object to test, may be {@code null}
     * @return {@code true} if {@code list} is a copied or an adopted list
     */
    public static boolean isOwn(Object list) {
        return list instanceof CopiedEnumerableList || list instanceof AdoptedEnumerableList;
    }

    /**
     * Builds a result list through the {@code newList} hook of a list.
     *
     * @param source the list whose hook shapes the result
     * @param elements the elements of the result
     * @param <T> the element type
     * @return what the hook returns, which may be {@code null}
     */
    public static <T> EnumerableList<T> newListOf(AbstractEnumerableList<T> source,
            List<T> elements) {
        return source.newList(elements);
    }

    /**
     * Reads the sameness key of an element through the {@code sameness} hook of a list.
     *
     * @param source the list whose hook defines sameness
     * @param element the element to read
     * @return the raw result of the hook
     */
    public static Object samenessOf(AbstractEnumerableList<?> source, Object element) {
        return source.sameness(element);
    }
}
