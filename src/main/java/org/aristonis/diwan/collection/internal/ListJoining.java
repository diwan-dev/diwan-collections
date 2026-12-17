// --- about start ---
// desc: Joins the elements of a list into one text.
// outline: implode, join
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Joins the elements of a list into one text, for {@code EnumerableList.implode} and
 * {@code join}.
 */
public final class ListJoining {

    private ListJoining() {
    }

    /**
     * Joins the text form of every element with one glue.
     *
     * @param source the list to join
     * @param glue the text written between two elements
     * @param <T> element type
     * @return the joined text, empty for an empty list
     * @throws NullPointerException if {@code glue} is {@code null}
     */
    public static <T> String implode(List<T> source, CharSequence glue) {
        Objects.requireNonNull(glue, "glue");
        return joinText(source, Function.identity(), glue, glue);
    }

    /**
     * Joins the mapped text of every element with one glue.
     *
     * @param source the list to join
     * @param text the mapper that gives each element's text
     * @param glue the text written between two elements
     * @param <T> element type
     * @return the joined text, empty for an empty list
     * @throws NullPointerException if {@code text} or {@code glue} is {@code null}
     */
    public static <T> String implode(
            List<T> source, Function<? super T, ? extends CharSequence> text, CharSequence glue) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(glue, "glue");
        return joinText(source, text, glue, glue);
    }

    /**
     * Joins the text form of every element, with a different glue before the last element.
     *
     * @param source the list to join
     * @param glue the text written between elements, except before the last
     * @param finalGlue the text written before the last element
     * @param <T> element type
     * @return the joined text, empty for an empty list
     * @throws NullPointerException if {@code glue} or {@code finalGlue} is {@code null}
     */
    public static <T> String join(List<T> source, CharSequence glue, CharSequence finalGlue) {
        Objects.requireNonNull(glue, "glue");
        Objects.requireNonNull(finalGlue, "finalGlue");
        return joinText(source, Function.identity(), glue, finalGlue);
    }

    // implode is join with one glue for both places, so one loop serves all three.
    private static <T> String joinText(
            List<T> source, Function<? super T, ?> text,
            CharSequence glue, CharSequence finalGlue) {
        StringBuilder out = new StringBuilder();
        int last = source.size() - 1;
        int i = 0;
        for (T element : source) {
            if (i > 0) {
                out.append(i == last ? finalGlue : glue);
            }
            out.append(String.valueOf((Object) text.apply(element)));
            i++;
        }
        return out.toString();
    }
}
