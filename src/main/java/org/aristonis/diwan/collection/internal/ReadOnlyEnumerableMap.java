// --- about start ---
// desc: The shared read-only base of the library's own maps: every read goes to an
//   unmodifiable view and every change method throws.
// --- about end ---
package org.aristonis.diwan.collection.internal;

import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.list.ListBridge;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * The shared read-only base of the library's own maps. Reads go to an unmodifiable view of the
 * source map, and every change method throws {@link UnsupportedOperationException}.
 *
 * @param <K> the key type
 * @param <V> the value type
 */
public abstract class ReadOnlyEnumerableMap<K, V> extends AbstractMap<K, V>
        implements EnumerableMap<K, V> {

    private static final String READ_ONLY = "read-only";

    private final Map<K, V> view;

    /**
     * Creates a map that reads through to a source map.
     *
     * @param source the map to read through to
     * @throws NullPointerException if {@code source} is {@code null}
     */
    ReadOnlyEnumerableMap(Map<K, V> source) {
        this.view = Collections.unmodifiableMap(Objects.requireNonNull(source, "entries"));
    }

    /**
     * Returns a snapshot of the values in iteration order. The list is new on every call and is
     * not a live view of the map.
     *
     * @return a read-only list of the values
     */
    @Override
    public EnumerableList<V> values() {
        return ListBridge.keeping(new ArrayList<>(view.values()));
    }

    /**
     * Returns the value mapped to a key.
     *
     * @param key the key to look up
     * @return the mapped value, or {@code null} when absent
     */
    @Override
    public V get(Object key) {
        return view.get(key);
    }

    /**
     * Tests whether a key is present.
     *
     * @param key the key to look for
     * @return {@code true} when the key is present
     */
    @Override
    public boolean containsKey(Object key) {
        return view.containsKey(key);
    }

    /**
     * Tests whether a value is present.
     *
     * @param value the value to look for
     * @return {@code true} when some key maps to the value
     */
    @Override
    public boolean containsValue(Object value) {
        return view.containsValue(value);
    }

    /**
     * Returns the number of entries.
     *
     * @return the entry count
     */
    @Override
    public int size() {
        return view.size();
    }

    /**
     * Tests whether the map has no entries.
     *
     * @return {@code true} when there are no entries
     */
    @Override
    public boolean isEmpty() {
        return view.isEmpty();
    }

    /**
     * Returns the value mapped to a key, or a fallback.
     *
     * @param key the key to look up
     * @param defaultValue the fallback
     * @return the mapped value, or the fallback when the key is absent
     */
    @Override
    public V getOrDefault(Object key, V defaultValue) {
        return view.getOrDefault(key, defaultValue);
    }

    /**
     * Runs an action on every entry in iteration order.
     *
     * @param action the action to run on each key and value
     * @throws NullPointerException if {@code action} is {@code null}
     */
    @Override
    public void forEach(BiConsumer<? super K, ? super V> action) {
        Objects.requireNonNull(action, "action");
        view.forEach(action);
    }

    /**
     * Returns the read-only entry set, backed by this map.
     *
     * @return the read-only entry set
     */
    @Override
    public Set<Map.Entry<K, V>> entrySet() {
        return view.entrySet();
    }

    /**
     * Returns the read-only key set, backed by this map.
     *
     * @return the read-only key set
     */
    @Override
    public Set<K> keySet() {
        return view.keySet();
    }

    /**
     * Compares this map with another object by entries.
     *
     * @param o the object to compare with
     * @return {@code true} when {@code o} is a map with the same entries
     */
    @Override
    public boolean equals(Object o) {
        return o == this || view.equals(o);
    }

    /**
     * Returns the hash code of the entries.
     *
     * @return the entry hash code
     */
    @Override
    public int hashCode() {
        return view.hashCode();
    }

    /**
     * Returns the text form of the entries.
     *
     * @return the text form
     */
    @Override
    public String toString() {
        return view.toString();
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @param value the value, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final V put(K key, V value) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final V remove(Object key) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param entries the entries, ignored
     * @throws UnsupportedOperationException always
     */
    @Override
    public final void putAll(Map<? extends K, ? extends V> entries) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @throws UnsupportedOperationException always
     */
    @Override
    public final void clear() {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @param value the value, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final V putIfAbsent(K key, V value) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @param value the value, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final boolean remove(Object key, Object value) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @param oldValue the expected value, ignored
     * @param newValue the new value, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final boolean replace(K key, V oldValue, V newValue) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @param value the value, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final V replace(K key, V value) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param function the function, ignored
     * @throws UnsupportedOperationException always
     */
    @Override
    public final void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @param function the function, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final V computeIfAbsent(K key, Function<? super K, ? extends V> function) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @param function the function, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final V computeIfPresent(
            K key, BiFunction<? super K, ? super V, ? extends V> function) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @param function the function, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final V compute(K key, BiFunction<? super K, ? super V, ? extends V> function) {
        throw new UnsupportedOperationException(READ_ONLY);
    }

    /**
     * Always throws, because the map is read-only.
     *
     * @param key the key, ignored
     * @param value the value, ignored
     * @param function the function, ignored
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public final V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> function) {
        throw new UnsupportedOperationException(READ_ONLY);
    }
}
