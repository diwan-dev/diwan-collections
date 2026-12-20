// --- about start ---
// desc: Joins the elements of an iterable into one text, holding one item back.
// outline: implode, join
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.Objects;
import java.util.function.Function;

/**
 * Joins the elements of an iterable into one text, for {@code EnumerableList.implode} and
 * {@code join}.
 */
public final class ListJoining {

    private ListJoining() {
    }

    /**
     * Joins the text form of every element with one glue.
     *
     * @param source the elements to join
     * @param glue the text written between two elements
     * @param <T> element type
     * @return the joined text, empty for an empty list
     * @throws NullPointerException if {@code glue} is {@code null}
     */
    public static <T> String implode(Iterable<? extends T> source, CharSequence glue) {
        Objects.requireNonNull(glue, "glue");
        return joinText(source, Function.identity(), glue, glue);
    }

    /**
     * Joins the mapped text of every element with one glue.
     *
     * @param source the elements to join
     * @param text the mapper that gives each element's text
     * @param glue the text written between two elements
     * @param <T> element type
     * @return the joined text, empty for an empty list
     * @throws NullPointerException if {@code text} or {@code glue} is {@code null}
     */
    public static <T> String implode(
            Iterable<? extends T> source, Function<? super T, ? extends CharSequence> text,
            CharSequence glue) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(glue, "glue");
        return joinText(source, text, glue, glue);
    }

    /**
     * Joins the text form of every element, with a different glue before the last element.
     *
     * @param source the elements to join
     * @param glue the text written between elements, except before the last
     * @param finalGlue the text written before the last element
     * @param <T> element type
     * @return the joined text, empty for an empty list
     * @throws NullPointerException if {@code glue} or {@code finalGlue} is {@code null}
     */
    public static <T> String join(
            Iterable<? extends T> source, CharSequence glue, CharSequence finalGlue) {
        Objects.requireNonNull(glue, "glue");
        Objects.requireNonNull(finalGlue, "finalGlue");
        return joinText(source, Function.identity(), glue, finalGlue);
    }

    // implode is join with one glue for both places, so one loop serves all three.
    private static <T> String joinText(
            Iterable<? extends T> source, Function<? super T, ?> text,
            CharSequence glue, CharSequence finalGlue) {
        StringBuilder out = new StringBuilder();
        String held = null;
        boolean isFirstWritten = true;
        for (T element : source) {
            String current = String.valueOf((Object) text.apply(element));
            if (held != null) {
                if (!isFirstWritten) {
                    out.append(glue);
                }
                out.append(held);
                isFirstWritten = false;
            }
            held = current;
        }
        if (held != null) {
            if (!isFirstWritten) {
                out.append(finalGlue);
            }
            out.append(held);
        }
        return out.toString();
    }
}
