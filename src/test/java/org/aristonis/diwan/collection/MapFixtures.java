// --- about start ---
// desc: Maps, counted functions and an iterable that the map tests share.
// outline: RecordingMap, Counter, counted, CountingIterable, EntrySetCountingMap (entrySetCalls,
//          otherReads), FailingArgumentMap, mapOf
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

public final class MapFixtures {

    private MapFixtures() {
    }

    /**
     * A map whose entries are generated from a key function, so it stores nothing and a
     * large size costs nothing. Each view and lookup call is counted.
     *
     * @param <K> the key type
     * @param <V> the value type
     */
    static final class RecordingMap<K, V> extends AbstractMap<K, V> {

        /** Number of {@code entrySet()} calls. */
        int entrySetCalls;
        /** Number of {@code keySet()} calls. */
        int keySetCalls;
        /** Number of {@code values()} calls. */
        int valuesCalls;
        /** Number of {@code get(Object)} calls. */
        int getCalls;
        /** Number of {@code containsKey(Object)} calls. */
        int containsKeyCalls;
        /** Number of {@code size()} calls. */
        int sizeCalls;
        /** Number of {@code forEach(BiConsumer)} calls. */
        int forEachCalls;

        private final int size;
        private final Function<Integer, K> keyAt;
        private final Function<K, V> valueOf;

        /**
         * Creates a generated map.
         *
         * @param size    the number of entries
         * @param keyAt   the key at a position, counted from zero
         * @param valueOf the value of a key
         */
        RecordingMap(int size, Function<Integer, K> keyAt, Function<K, V> valueOf) {
            this.size = size;
            this.keyAt = keyAt;
            this.valueOf = valueOf;
        }

        @Override
        public Set<Entry<K, V>> entrySet() {
            entrySetCalls++;
            return new AbstractSet<Entry<K, V>>() {
                @Override
                public Iterator<Entry<K, V>> iterator() {
                    return new Iterator<Entry<K, V>>() {
                        private int position;

                        @Override
                        public boolean hasNext() {
                            return position < size;
                        }

                        @Override
                        public Entry<K, V> next() {
                            if (position >= size) {
                                throw new NoSuchElementException();
                            }
                            K key = keyAt.apply(position++);
                            return new SimpleEntry<>(key, valueOf.apply(key));
                        }
                    };
                }

                @Override
                public int size() {
                    return size;
                }
            };
        }

        @Override
        public Set<K> keySet() {
            keySetCalls++;
            return super.keySet();
        }

        @Override
        public java.util.Collection<V> values() {
            valuesCalls++;
            return super.values();
        }

        @Override
        public V get(Object key) {
            getCalls++;
            return super.get(key);
        }

        @Override
        public boolean containsKey(Object key) {
            containsKeyCalls++;
            return super.containsKey(key);
        }

        @Override
        public int size() {
            sizeCalls++;
            return size;
        }

        @Override
        public void forEach(java.util.function.BiConsumer<? super K, ? super V> action) {
            forEachCalls++;
            super.forEach(action);
        }
    }

    /** Counts calls and records the arguments of each call, in call order. */
    public static final class Counter {

        /** Number of calls so far. */
        public int count;
        /** The arguments of each call, in call order; a two-argument call adds both. */
        final List<Object> arguments = new ArrayList<>();
    }

    /**
     * Wraps a function so each call bumps the counter and records its argument.
     *
     * @param counter the counter to bump
     * @param f       the function to run
     * @param <A>     the argument type
     * @param <R>     the result type
     * @return a function that counts, then delegates to {@code f}
     */
    public static <A, R> Function<A, R> counted(Counter counter, Function<A, R> f) {
        return a -> {
            counter.count++;
            counter.arguments.add(a);
            return f.apply(a);
        };
    }

    /**
     * Wraps a two-argument function so each call bumps the counter and records both
     * arguments.
     *
     * @param counter the counter to bump
     * @param f       the function to run
     * @param <A>     the first argument type
     * @param <B>     the second argument type
     * @param <R>     the result type
     * @return a function that counts, then delegates to {@code f}
     */
    public static <A, B, R> BiFunction<A, B, R> counted(Counter counter, BiFunction<A, B, R> f) {
        return (a, b) -> {
            counter.count++;
            counter.arguments.add(a);
            counter.arguments.add(b);
            return f.apply(a, b);
        };
    }

    /**
     * An iterable over a list that counts how often {@code iterator()} is called.
     *
     * @param <T> the element type
     */
    static final class CountingIterable<T> implements Iterable<T> {

        /** Number of {@code iterator()} calls. */
        int iteratorCalls;

        private final List<T> elements;

        /**
         * Creates the iterable.
         *
         * @param elements the elements, in order
         */
        CountingIterable(List<T> elements) {
            this.elements = elements;
        }

        @Override
        public Iterator<T> iterator() {
            iteratorCalls++;
            return elements.iterator();
        }
    }

    /**
     * A linked map that counts reads, so a test can check that an operation reads its
     * argument once: {@code entrySet()} calls apart from every other read path. {@code size()}
     * is not counted, because a receiver's {@code putAll} asks for it before it reads entries.
     *
     * @param <K> the key type
     * @param <V> the value type
     */
    static final class EntrySetCountingMap<K, V> extends LinkedHashMap<K, V> {

        private static final long serialVersionUID = 1L;

        /** Number of {@code entrySet()} calls. */
        int entrySetCalls;
        /**
         * Number of {@code keySet()}, {@code values()}, {@code forEach}, {@code get},
         * {@code containsKey} and {@code getOrDefault} calls.
         */
        int otherReads;

        /**
         * Creates the map with a copy of the given entries.
         *
         * @param entries the entries to copy, in order
         */
        EntrySetCountingMap(Map<K, V> entries) {
            super(entries);
        }

        @Override
        public Set<Map.Entry<K, V>> entrySet() {
            entrySetCalls++;
            return super.entrySet();
        }

        @Override
        public Set<K> keySet() {
            otherReads++;
            return super.keySet();
        }

        @Override
        public java.util.Collection<V> values() {
            otherReads++;
            return super.values();
        }

        @Override
        public void forEach(java.util.function.BiConsumer<? super K, ? super V> action) {
            otherReads++;
            super.forEach(action);
        }

        @Override
        public V get(Object key) {
            otherReads++;
            return super.get(key);
        }

        @Override
        public boolean containsKey(Object key) {
            otherReads++;
            return super.containsKey(key);
        }

        @Override
        public V getOrDefault(Object key, V defaultValue) {
            otherReads++;
            return super.getOrDefault(key, defaultValue);
        }
    }

    /**
     * A map of {@code x=1, y=2} whose entry iterator throws the given exception on the second
     * call to {@code next()}.
     */
    static final class FailingArgumentMap extends LinkedHashMap<String, Integer> {

        private static final long serialVersionUID = 1L;
        private final IllegalStateException failure;

        /**
         * Creates the map.
         *
         * @param failure the exception the entry iterator throws
         */
        FailingArgumentMap(IllegalStateException failure) {
            this.failure = failure;
            put("x", 1);
            put("y", 2);
        }

        @Override
        public Set<Map.Entry<String, Integer>> entrySet() {
            Set<Map.Entry<String, Integer>> entries = super.entrySet();
            return new AbstractSet<>() {
                @Override
                public Iterator<Map.Entry<String, Integer>> iterator() {
                    Iterator<Map.Entry<String, Integer>> inner = entries.iterator();
                    return new Iterator<>() {
                        private int served;

                        @Override
                        public boolean hasNext() {
                            return served >= 1 || inner.hasNext();
                        }

                        @Override
                        public Map.Entry<String, Integer> next() {
                            if (served++ >= 1) {
                                throw failure;
                            }
                            return inner.next();
                        }
                    };
                }

                @Override
                public int size() {
                    return entries.size();
                }
            };
        }
    }

    /**
     * Builds an ordered map from alternating keys and values; null keys and values are
     * allowed.
     *
     * @param keysAndValues key, value, key, value, and so on
     * @param <K>           the key type
     * @param <V>           the value type
     * @return a new map in the given order
     */
    @SuppressWarnings("unchecked")
    static <K, V> LinkedHashMap<K, V> mapOf(Object... keysAndValues) {
        if (keysAndValues.length % 2 != 0) {
            throw new IllegalArgumentException("keys and values must come in pairs");
        }
        LinkedHashMap<K, V> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((K) keysAndValues[i], (V) keysAndValues[i + 1]);
        }
        return map;
    }
}
