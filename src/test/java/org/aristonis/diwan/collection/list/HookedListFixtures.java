// --- about start ---
// desc: Lists and helpers that the slicing, chunking and aggregate tests share.
// outline: ints, longs, doubles, decimals, strings, counting, Counting, NullNewList,
//   HandWritten, Unreadable
// --- about end ---
package org.aristonis.diwan.collection.list;

import java.math.BigDecimal;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;

import org.aristonis.diwan.collection.EnumerableList;

public final class HookedListFixtures {

    private HookedListFixtures() {
    }

    /**
     * Builds a list of integers.
     *
     * @param values the elements, in order
     * @return a new list holding the values
     */
    public static EnumerableList<Integer> ints(int... values) {
        List<Integer> elements = new ArrayList<>();
        for (int value : values) {
            elements.add(value);
        }
        return EnumerableList.of(elements);
    }

    /**
     * Builds a list of longs.
     *
     * @param values the elements, in order
     * @return a new list holding the values
     */
    public static EnumerableList<Long> longs(long... values) {
        List<Long> elements = new ArrayList<>();
        for (long value : values) {
            elements.add(value);
        }
        return EnumerableList.of(elements);
    }

    /**
     * Builds a list of doubles.
     *
     * @param values the elements, in order
     * @return a new list holding the values
     */
    public static EnumerableList<Double> doubles(double... values) {
        List<Double> elements = new ArrayList<>();
        for (double value : values) {
            elements.add(value);
        }
        return EnumerableList.of(elements);
    }

    /**
     * Builds a list of decimals, each parsed from its text.
     *
     * @param values the elements as decimal text, in order, null allowed
     * @return a new list holding the parsed values, with a null element for a null text
     */
    public static EnumerableList<BigDecimal> decimals(String... values) {
        List<BigDecimal> elements = new ArrayList<>();
        for (String value : values) {
            elements.add(value == null ? null : new BigDecimal(value));
        }
        return EnumerableList.of(elements);
    }

    /**
     * Builds a list of strings.
     *
     * @param values the elements, in order, null allowed
     * @return a new list holding the values
     */
    public static EnumerableList<String> strings(String... values) {
        return EnumerableList.of(Arrays.asList(values));
    }

    /**
     * Builds a counting list of integers.
     *
     * @param values the elements, in order
     * @return a new counting list holding the values
     */
    public static Counting<Integer> counting(int... values) {
        List<Integer> elements = new ArrayList<>();
        for (int value : values) {
            elements.add(value);
        }
        return new Counting<>(elements);
    }

    /**
     * A list that counts and records every call of its result hook and of its sameness hook,
     * and returns a new instance of itself each time.
     *
     * @param <T> the element type
     */
    public static class Counting<T> extends AbstractEnumerableList<T> {

        private final List<T> items;
        private final List<List<T>> received = new ArrayList<>();
        private final Function<Object, Object> key;
        private int newListCalls;
        private int samenessCalls;

        public Counting(List<T> elements) {
            this(elements, null);
        }

        Counting(List<T> elements, Function<Object, Object> key) {
            this.items = new ArrayList<>(elements);
            this.key = key;
        }

        @Override
        public T get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        protected EnumerableList<T> newList(List<T> elements) {
            newListCalls++;
            received.add(new ArrayList<>(elements));
            return new Counting<>(elements, key);
        }

        @Override
        protected Object sameness(Object element) {
            samenessCalls++;
            return key == null ? super.sameness(element) : key.apply(element);
        }

        /**
         * Returns how many times the result hook ran.
         *
         * @return the call count
         */
        public int newListCalls() {
            return newListCalls;
        }

        /**
         * Returns how many times the sameness hook ran.
         *
         * @return the call count
         */
        int samenessCalls() {
            return samenessCalls;
        }

        /**
         * Returns a copy of the elements handed to each call of the result hook.
         *
         * @return the received element lists, in call order
         */
        public List<List<T>> received() {
            return received;
        }
    }

    /**
     * A counting list whose result hook returns null.
     *
     * @param <T> the element type
     */
    public static final class NullNewList<T> extends Counting<T> {

        public NullNewList(List<T> elements) {
            super(elements);
        }

        @Override
        protected EnumerableList<T> newList(List<T> elements) {
            super.newList(elements);
            return null;
        }
    }

    /**
     * A list that implements the interface directly and has no result hook, so its results
     * are plain read-only lists.
     *
     * @param <T> the element type
     */
    static final class HandWritten<T> extends AbstractList<T> implements EnumerableList<T> {

        private final List<T> items;

        HandWritten(List<T> elements) {
            this.items = new ArrayList<>(elements);
        }

        @Override
        public T get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    /**
     * A list that fails on every read, to prove that an operation never reads its receiver.
     *
     * @param <T> the element type
     */
    public static final class Unreadable<T> extends AbstractEnumerableList<T> {

        @Override
        public T get(int index) {
            throw new AssertionError("the list was read");
        }

        @Override
        public int size() {
            throw new AssertionError("the list was read");
        }

        @Override
        public Iterator<T> iterator() {
            throw new AssertionError("the list was read");
        }
    }
}
