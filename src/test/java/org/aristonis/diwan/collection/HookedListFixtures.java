// --- about start ---
// desc: Lists and helpers that the slicing and chunking tests share.
// outline: ints, strings, counting, Counting, NullNewList, HandWritten, Unreadable
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

final class HookedListFixtures {

    private HookedListFixtures() {
    }

    /**
     * Builds a list of integers.
     *
     * @param values the elements, in order
     * @return a new list holding the values
     */
    static EnumerableList<Integer> ints(int... values) {
        List<Integer> elements = new ArrayList<>();
        for (int value : values) {
            elements.add(value);
        }
        return EnumerableList.of(elements);
    }

    /**
     * Builds a list of strings.
     *
     * @param values the elements, in order, null allowed
     * @return a new list holding the values
     */
    static EnumerableList<String> strings(String... values) {
        return EnumerableList.of(Arrays.asList(values));
    }

    /**
     * Builds a counting list of integers.
     *
     * @param values the elements, in order
     * @return a new counting list holding the values
     */
    static Counting<Integer> counting(int... values) {
        List<Integer> elements = new ArrayList<>();
        for (int value : values) {
            elements.add(value);
        }
        return new Counting<>(elements);
    }

    /**
     * A list that counts and records every call of its result hook and returns a new
     * instance of itself each time.
     *
     * @param <T> the element type
     */
    static class Counting<T> extends AbstractEnumerableList<T> {

        private final List<T> items;
        private final List<List<T>> received = new ArrayList<>();
        private int newListCalls;

        Counting(List<T> elements) {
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

        @Override
        protected EnumerableList<T> newList(List<T> elements) {
            newListCalls++;
            received.add(new ArrayList<>(elements));
            return new Counting<>(elements);
        }

        /**
         * Returns how many times the result hook ran.
         *
         * @return the call count
         */
        int newListCalls() {
            return newListCalls;
        }

        /**
         * Returns a copy of the elements handed to each call of the result hook.
         *
         * @return the received element lists, in call order
         */
        List<List<T>> received() {
            return received;
        }
    }

    /**
     * A counting list whose result hook returns null.
     *
     * @param <T> the element type
     */
    static final class NullNewList<T> extends Counting<T> {

        NullNewList(List<T> elements) {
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
    static final class Unreadable<T> extends AbstractEnumerableList<T> {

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
