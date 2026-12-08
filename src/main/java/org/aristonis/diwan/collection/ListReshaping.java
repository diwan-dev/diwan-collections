package org.aristonis.diwan.collection;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/** The loops behind the list members that split a list in two or map it to another list. */
final class ListReshaping {

    private ListReshaping() {
    }

    /**
     * Splits the source into the elements that pass the test and the ones that fail it.
     *
     * @param source the list to split
     * @param test the condition, called once per element
     * @param <T> the element type
     * @return both parts, in source order
     * @throws NullPointerException if {@code test} is {@code null}
     */
    static <T> Partition<T> partition(List<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        List<T> passed = new ArrayList<>();
        List<T> failed = new ArrayList<>();
        for (T element : source) {
            if (test.test(element)) {
                passed.add(element);
            } else {
                failed.add(element);
            }
        }
        return new Partition<>(EnumerableList.of(passed), EnumerableList.of(failed));
    }

    /**
     * Builds a list of the value the function reads from each element.
     *
     * @param source the list to read
     * @param property the function applied to each element
     * @param <T> the element type
     * @param <R> the result element type
     * @return the results, in source order
     * @throws NullPointerException if {@code property} is {@code null}
     */
    static <T, R> EnumerableList<R> pluck(List<T> source, Function<? super T, ? extends R> property) {
        Objects.requireNonNull(property, "property");
        List<R> out = new ArrayList<>(source.size());
        for (T element : source) {
            out.add(property.apply(element));
        }
        return EnumerableList.of(out);
    }
}
