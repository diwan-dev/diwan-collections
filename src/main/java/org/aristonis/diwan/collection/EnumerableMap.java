// --- about start ---
// desc: The read-only map type of the library, with its factories and the snapshot values list.
// outline: type contract; of, adopt and empty factories; values; flip; sortKeys by direction or
//   comparator; mergeWith; union; only; except; filter; mapWithKeys; keyBy; countBy; groupBy;
//   JSON.
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.Collections;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullSortKeyException;
import org.aristonis.diwan.collection.internal.AdoptedEnumerableMap;
import org.aristonis.diwan.collection.internal.CollectionJson;
import org.aristonis.diwan.collection.internal.CopiedEnumerableMap;
import org.aristonis.diwan.collection.internal.MapCombining;
import org.aristonis.diwan.collection.internal.MapKeying;
import org.aristonis.diwan.contracts.support.DiwanContractsJsonEncodingException;
import org.aristonis.diwan.contracts.support.JsonEncoder;
import org.aristonis.diwan.contracts.support.Jsonable;

/**
 * A read-only {@link Map} with the library's ordered operations.
 *
 * <p>The map is ordered by its source: library results keep insertion order, and {@link #of(Map)}
 * and {@link #adopt(Map)} keep the order of the given map. A {@code HashMap} source has no
 * promised order. {@code null} keys and {@code null} values are ordinary entries. Keys are
 * compared by {@code equals} and {@code hashCode} as produced, with no coercion: the
 * {@code Integer} 1, the {@code Long} 1 and the {@code String} "1" are three different keys.
 *
 * <p>The 13 change methods throw {@link UnsupportedOperationException} with the message
 * {@code read-only}, and the key set, the entry set and each entry's {@code setValue} refuse changes too.
 * Kotlin sees this type as a {@code MutableMap}, so a call to {@code put} compiles and throws
 * {@code read-only} at run time.
 *
 * <p>{@link #values()} returns a new snapshot list on each call, not a live view. This differs
 * from {@link Map#values()} on purpose.
 *
 * <p>A map the library made never changes after construction, so it is safe to share once
 * published. A map from {@link #adopt(Map)} is as thread-safe as the map that was handed over.
 *
 * @param <K> the key type
 * @param <V> the value type
 */
public interface EnumerableMap<K, V> extends Map<K, V>, Jsonable {

    /**
     * Returns a read-only map holding a copy of the given entries; it copies unless the map is
     * already one of the library's own read-only copies.
     *
     * <p>The copy keeps {@code null} keys and values and the iteration order of the source; a
     * {@code HashMap} source gives an unspecified order. Later changes to the source do not show
     * in the result.
     *
     * <p>A map returned by {@link #adopt(Map)} reads from the map that was handed over and is not
     * a copy, so this method copies it. To read a map you hand over without copying it, call
     * {@link #adopt(Map)}.
     *
     * @param entries the entries to copy; it may hold {@code null} keys and values
     * @param <K> the key type
     * @param <V> the value type
     * @return a read-only map with the same entries; {@code entries} itself when it is already a
     *     map the library copied
     * @throws NullPointerException if {@code entries} is {@code null}
     */
    static <K, V> EnumerableMap<K, V> of(Map<? extends K, ? extends V> entries) {
        Objects.requireNonNull(entries, "entries");
        if (entries instanceof CopiedEnumerableMap) {
            @SuppressWarnings("unchecked")
            EnumerableMap<K, V> same = (EnumerableMap<K, V>) entries;
            return same;
        }
        return CopiedEnumerableMap.copying(entries);
    }

    /**
     * Returns a read-only map that reads from the given map without copying it.
     *
     * <p>The call hands the map over. The result holds no copy of the entries: every read goes to
     * the given map. Use this method for a map you have just built and will not touch again; use
     * {@link #of(Map)} when you keep the map or may change it.
     *
     * <p>After the call, do not change the given map, do not keep a reference that changes it
     * later and do not pass a view of another map. A later change shows through and gives
     * unspecified results; the result does not throw
     * {@link java.util.ConcurrentModificationException}. The result is as thread-safe as the given
     * map: hand it to another thread through a safe publication. The order is the order of the
     * given map. {@code null} keys and values are kept.
     *
     * <p>The map must be keyed by {@code equals}: a map keyed by identity
     * ({@code IdentityHashMap}) or by a comparator inconsistent with {@code equals} is not
     * supported, and methods that build a new map ({@code sortKeys}, {@code mergeWith},
     * {@code union}) merge such keys.
     *
     * <p>A map this library made as its own read-only copy, or an earlier result of this method,
     * comes back unchanged.
     *
     * @param entries the map to hand over; it may hold {@code null} keys and values
     * @param <K> the key type
     * @param <V> the value type
     * @return a read-only map that reads from {@code entries}, or {@code entries} itself when it
     *     is already a read-only map of this library
     * @throws NullPointerException if {@code entries} is {@code null}
     */
    static <K, V> EnumerableMap<K, V> adopt(Map<K, V> entries) {
        if (entries instanceof CopiedEnumerableMap || entries instanceof AdoptedEnumerableMap) {
            return (EnumerableMap<K, V>) entries;
        }
        return new AdoptedEnumerableMap<>(entries);
    }

    /**
     * Returns a read-only map with no entries.
     *
     * @param <K> the key type
     * @param <V> the value type
     * @return a new empty read-only map
     */
    static <K, V> EnumerableMap<K, V> empty() {
        return CopiedEnumerableMap.keeping(new LinkedHashMap<>());
    }

    /**
     * Returns the values in the order of the map as a new snapshot list.
     *
     * <p>The list is not a live view: a later change to a handed-over map does not show in it.
     *
     * @return a new read-only list of the values, with {@code null} values kept
     */
    @Override
    EnumerableList<V> values();

    /**
     * Returns a read-only map that turns each value into a key and each key into a value.
     *
     * <p>When two keys share a value, the result keeps the last of those keys, at the position
     * the value had first. A {@code null} value becomes a {@code null} key.
     *
     * <p>A mutable value used as a key must not change after this call, or its entry cannot be
     * found.
     *
     * @return a new read-only map of the flipped entries
     */
    default EnumerableMap<V, K> flip() {
        return MapKeying.flip(this);
    }

    /**
     * Returns a read-only map of the entries ordered by key, ascending.
     *
     * <p>The sort is stable. A {@code null} key throws {@code NULL_SORT_KEY} with the entry
     * position. Keys that cannot be compared with each other throw {@link ClassCastException};
     * this is not checked at compile time, and a map of one key never compares.
     *
     * @return a new read-only map of the same entries ordered by key
     * @throws DiwanCollectionsNullSortKeyException if a key is {@code null}
     */
    default EnumerableMap<K, V> sortKeys() {
        return sortKeys(SortDirection.ASC);
    }

    /**
     * Returns a read-only map of the entries ordered by key in the given direction.
     *
     * <p>The sort is stable: keys that compare equal keep receiver order in both directions. A
     * {@code null} key throws {@code NULL_SORT_KEY} with the entry position. Keys that cannot be
     * compared with each other throw {@link ClassCastException}; this is not checked at compile
     * time, and a map of one key never compares.
     *
     * @param direction the sort direction
     * @return a new read-only map of the same entries ordered by key
     * @throws NullPointerException if {@code direction} is {@code null}
     * @throws DiwanCollectionsNullSortKeyException if a key is {@code null}
     */
    default EnumerableMap<K, V> sortKeys(SortDirection direction) {
        return MapKeying.sortKeys(this, direction);
    }

    /**
     * Returns a read-only map of the entries ordered by key with a comparator.
     *
     * <p>Every key is kept. The sort is stable, so keys the comparator ties keep receiver
     * order. The comparator decides how a {@code null} key sorts, for example
     * {@code Comparator.nullsFirst(Comparator.naturalOrder())}; with a comparator that does not
     * accept {@code null}, its failure propagates as it is. The comparator must be consistent:
     * an inconsistent one may make the sort throw {@link IllegalArgumentException}. This map is
     * never changed.
     *
     * <p>The order is the comparator's plain order; strings compare character by character, so
     * the key {@code "10"} sorts before {@code "2"}.
     *
     * @param order the comparator that gives the key order
     * @return a new read-only map of the same entries in the comparator's key order
     * @throws NullPointerException if {@code order} is {@code null}
     * @throws IllegalArgumentException if the comparator is found to violate its contract
     */
    default EnumerableMap<K, V> sortKeys(Comparator<? super K> order) {
        return MapKeying.sortKeys(this, order);
    }

    /**
     * Returns a read-only map of this map's entries with the entries of another map put on top.
     *
     * <p>This map's keys keep their order. On a shared key the other map's value wins, a
     * {@code null} value too. Keys only in the other map are appended in its order. Keys match
     * by {@code equals}: the {@code Integer} 1 and the {@code String} "1" are two keys, and
     * numeric keys are never renumbered.
     *
     * <p>The argument is read once, at call time; later changes to it do not show in the
     * result. A map that another thread changes during the call is not read at one moment: a
     * concurrent map gives a mix of old and new entries, and a plain map may throw
     * {@link ConcurrentModificationException}. Lock a synchronized map around the call or pass a
     * copy. Neither map is changed.
     *
     * <p>The method is not named {@code merge}: {@link Map#merge(Object, Object, BiFunction)}
     * is a different method that changes a map in place, and on this read-only map it throws.
     *
     * @param other the map whose entries win on a shared key
     * @return a new read-only map with the entries of both maps
     * @throws NullPointerException if {@code other} is {@code null}
     * @throws ConcurrentModificationException if a plain map changes while it is read
     */
    default EnumerableMap<K, V> mergeWith(Map<? extends K, ? extends V> other) {
        return MapCombining.mergeWith(this, other);
    }

    /**
     * Returns a read-only map of this map's entries with the entries of another map added for
     * the keys this map lacks. This map wins.
     *
     * <p>Every key and value of this map stays, including a stored {@code null}, 0, empty string
     * or {@code false}. Keys only in the other map are appended in its order with their values,
     * a {@code null} too. Keys match by {@code equals}: the {@code Integer} 1 and the
     * {@code String} "1" are two keys, and numeric keys are never renumbered.
     *
     * <p>The argument is read once, at call time; later changes to it do not show in the
     * result. A map that another thread changes during the call is not read at one moment: a
     * concurrent map gives a mix of old and new entries, and a plain map may throw
     * {@link ConcurrentModificationException}. Lock a synchronized map around the call or pass a
     * copy. Neither map is changed. For the form where the other map wins, see
     * {@link #mergeWith(Map)}.
     *
     * @param other the map whose entries are added for keys this map lacks
     * @return a new read-only map with the entries of both maps
     * @throws NullPointerException if {@code other} is {@code null}
     * @throws ConcurrentModificationException if a plain map changes while it is read
     */
    default EnumerableMap<K, V> union(Map<? extends K, ? extends V> other) {
        return MapCombining.union(this, other);
    }

    /**
     * Returns a read-only map of the entries whose keys are listed, in source order.
     *
     * <p>Listed keys that this map does not hold are ignored, so an empty iterable gives an
     * empty map. The iterable is read once. Membership is by {@code equals} and {@code hashCode}
     * as in a {@code HashSet}, and a {@code null} key in the iterable matches a {@code null} key
     * of this map. Keys are plain values: a key with dots, such as {@code "a.b"}, is one key and
     * is not a path.
     *
     * @param keys the keys to keep; it may hold {@code null}
     * @return a new read-only map of the kept entries in source order
     * @throws NullPointerException if {@code keys} is {@code null}
     */
    default EnumerableMap<K, V> only(Iterable<? extends K> keys) {
        return MapKeying.only(this, keys);
    }

    /**
     * Returns a read-only map of the entries whose keys are not listed, in source order.
     *
     * <p>Listed keys that this map does not hold are ignored, so an empty iterable gives a copy
     * of this map. The iterable is read once. Membership is by {@code equals} and
     * {@code hashCode} as in a {@code HashSet}, and a {@code null} key in the iterable drops a
     * {@code null} key of this map. Keys are plain values: a key with dots, such as
     * {@code "a.b"}, is one key and is not a path.
     *
     * @param keys the keys to drop; it may hold {@code null}
     * @return a new read-only map of the remaining entries in source order
     * @throws NullPointerException if {@code keys} is {@code null}
     */
    default EnumerableMap<K, V> except(Iterable<? extends K> keys) {
        return MapKeying.except(this, keys);
    }

    /**
     * Returns a read-only map of the entries the test accepts, in source order.
     *
     * <p>The test is called once per entry, in order, with the key first and the value second.
     * {@code null} keys and values are passed to it as ordinary entries. The result holds the
     * same value objects as this map, not copies. This map is not changed, and it must not be
     * changed during the call. An exception thrown by the test reaches the caller unchanged.
     *
     * @param test the condition on a key and its value
     * @return a new read-only map of the kept entries in source order
     * @throws NullPointerException if {@code test} is {@code null}
     */
    default EnumerableMap<K, V> filter(BiPredicate<? super K, ? super V> test) {
        return MapKeying.filter(this, test);
    }

    /**
     * Returns a read-only map built from the pairs the mapper returns for each entry.
     *
     * <p>The mapper is called once per entry, in order, with the key first and the value second.
     * Each returned map contributes its pairs in the order that map iterates, so a
     * {@code HashMap} result has an arbitrary order: use {@code Collections.singletonMap} or a
     * {@code LinkedHashMap} when the order matters. An empty returned map adds nothing. A later
     * equal key replaces the value and keeps its first position.
     *
     * @param mapper the function from a key and its value to the pairs to add
     * @param <K2> the key type of the result
     * @param <V2> the value type of the result
     * @return a new read-only map of the collected pairs
     * @throws NullPointerException if {@code mapper} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the mapper
     *     returns {@code null}
     */
    default <K2, V2> EnumerableMap<K2, V2> mapWithKeys(
            BiFunction<? super K, ? super V, ? extends Map<? extends K2, ? extends V2>> mapper) {
        return MapKeying.mapWithKeys(this, mapper);
    }

    /**
     * Returns a read-only map keyed by the key the function computes for each entry.
     *
     * <p>The function runs once per entry, in order, with the key first and the value second. A
     * later equal key replaces the value and keeps the position of the first. A {@code null} key
     * returned by the function is kept as an ordinary key.
     *
     * @param key the function from a key and its value to the new key
     * @param <K2> the key type of the result
     * @return a new read-only map of the values under their new keys
     * @throws NullPointerException if {@code key} is {@code null}
     */
    default <K2> EnumerableMap<K2, V> keyBy(
            BiFunction<? super K, ? super V, ? extends K2> key) {
        return MapKeying.keyBy(this, key);
    }

    /**
     * Returns a read-only map of how many entries the function computes for each key.
     *
     * <p>The function runs once per entry, in order, with the key first and the value second.
     * Keys keep the order in which they are first seen, and a {@code null} key returned by the
     * function is counted like any other key. Each count is a {@code Long}. A keyed map has no
     * {@code countBy()} without an argument: use {@code values().countBy()} to count equal
     * values.
     *
     * @param key the function from a key and its value to the key to count
     * @param <K2> the key type of the result
     * @return a new read-only map from each computed key to its count
     * @throws NullPointerException if {@code key} is {@code null}
     */
    default <K2> EnumerableMap<K2, Long> countBy(
            BiFunction<? super K, ? super V, ? extends K2> key) {
        return MapKeying.countBy(this, key);
    }

    /**
     * Returns a read-only map from each computed key to the read-only list of its values.
     *
     * <p>The function runs once per entry, in order, with the key first and the value second.
     * Keys keep the order in which they are first seen, and the values of a group keep receiver
     * order. A {@code null} key returned by the function is kept as an ordinary key.
     *
     * @param key the function from a key and its value to the group key
     * @param <K2> the key type of the result
     * @return a new read-only map from each computed key to its group
     * @throws NullPointerException if {@code key} is {@code null}
     */
    default <K2> EnumerableMap<K2, EnumerableList<V>> groupBy(
            BiFunction<? super K, ? super V, ? extends K2> key) {
        return MapKeying.groupBy(this, key);
    }

    /**
     * Writes the entries, in order, as a compact JSON object with the built-in strict writer.
     *
     * <p>Every key must be a {@code String}; the caller converts other keys first. The writer
     * accepts the value model of {@code StrictJsonEncoder}; text is data and is not made safe to
     * place in HTML. A nested collection is written by its own {@code toJson(JsonEncoder)}. The
     * map is as thread-safe as its source: an adopted source that changes while the text is
     * written may throw {@link ConcurrentModificationException}, which reaches the caller
     * unchanged, because only the iterator and for-each are fail-fast.
     *
     * @return the JSON object text
     * @throws DiwanContractsJsonEncodingException with code {@code JSON_KEY_NOT_STRING} if a key is
     *     {@code null} or not a {@code String}, or if a value is outside the value model of the
     *     writer
     * @throws ConcurrentModificationException if an adopted source changes while it is read
     */
    @Override
    default String toJson() {
        return CollectionJson.compact(Collections.unmodifiableMap(this), CollectionJson.BUILT_IN);
    }

    /**
     * Writes the entries, in order, as a compact JSON object with the given encoder.
     *
     * <p>The encoder receives a read-only view of the entries, never this map. Override this
     * method to change how this map is written when nested in another value.
     *
     * @param encoder the encoder that writes the text
     * @return the text the encoder returns
     * @throws NullPointerException if {@code encoder} is {@code null}; the message is
     *     {@code "encoder"} and no entry is read first
     * @throws DiwanContractsJsonEncodingException if the encoder rejects a key or a value, for
     *     example with code {@code JSON_KEY_NOT_STRING}
     * @throws ConcurrentModificationException if an adopted source changes while it is read
     */
    @Override
    default String toJson(JsonEncoder encoder) {
        return CollectionJson.compact(Collections.unmodifiableMap(this), encoder);
    }

    /**
     * Writes the entries, in order, as an indented JSON object with the built-in strict writer.
     *
     * <p>Only this map's own levels are indented; a nested {@code Jsonable}, such as an
     * {@code EnumerableList} or {@code EnumerableMap}, stays compact because it is placed as its
     * own text, while a plain {@code List} or {@code Map} is indented. Every key must be a
     * {@code String}. Text is data and is not made safe to place in HTML.
     *
     * @return the pretty JSON object text
     * @throws DiwanContractsJsonEncodingException with code {@code JSON_KEY_NOT_STRING} if a key is
     *     {@code null} or not a {@code String}, or if a value is outside the value model of the
     *     writer
     * @throws ConcurrentModificationException if an adopted source changes while it is read
     */
    default String toPrettyJson() {
        return CollectionJson.pretty(Collections.unmodifiableMap(this), CollectionJson.BUILT_IN);
    }

    /**
     * Writes the entries, in order, as an indented JSON object with the given encoder.
     *
     * <p>The encoder receives a read-only view of the entries, never this map.
     *
     * @param encoder the encoder that writes the text
     * @return the text the encoder returns
     * @throws NullPointerException if {@code encoder} is {@code null}; the message is
     *     {@code "encoder"} and no entry is read first
     * @throws DiwanContractsJsonEncodingException if the encoder rejects a key or a value, for
     *     example with code {@code JSON_KEY_NOT_STRING}
     * @throws ConcurrentModificationException if an adopted source changes while it is read
     */
    default String toPrettyJson(JsonEncoder encoder) {
        return CollectionJson.pretty(Collections.unmodifiableMap(this), encoder);
    }
}
