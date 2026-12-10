// --- about start ---
// desc: The path helpers: read, write, remove, flatten and expand nested maps and lists by path.
// outline: get, getAs, has, set, forget, dot, undot, dataGet, dataSet
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Reads, writes, removes, flattens and expands nested maps and lists by dot path.
 *
 * <p>The rules below hold for every member of this class.
 *
 * <p><b>Walk rule.</b> A path is walked one segment at a time. A {@link Map} is read by the exact
 * {@code String} key equal to the segment. A {@link java.util.List} is read by a canonical index:
 * digits only, no sign, no leading zero except {@code "0"}, below the list size. Nothing else is
 * a node: an object with getters, an array-like type or a {@link java.util.Set}
 * is not walked, and a path that reaches one is missing. A {@link Map} whose keys are not
 * {@code String}s, such as a {@link java.util.TreeMap} with {@link Integer} keys, may throw the
 * JDK {@link ClassCastException} when a {@code String} segment is looked up.
 *
 * <p><b>Split rule.</b> A path is split on every dot and empty segments are kept, so
 * {@code "a..b"} has the segments {@code "a"}, {@code ""} and {@code "b"}, and {@code "a."} has
 * {@code "a"} and {@code ""}.
 *
 * <p><b>Null versus missing.</b> A stored {@code null} is a present value. A path is missing only
 * when a segment has no node to read.
 *
 * <p><b>Fallback.</b> A fallback is a plain value. A {@link java.util.function.Supplier} given as
 * a fallback is returned as it is and never called.
 *
 * <p><b>Writes.</b> A member that changes a tree does not change its input: it returns a new
 * read-only map or list. It copies only the nodes on the path and shares every other branch with
 * the input, so the caller must not change the input afterwards.
 *
 * <p><b>Shape rule.</b> A written node is a list when its keys are the indexes {@code 0} to
 * {@code n-1} in order, with {@code n} at least 1, and a map otherwise.
 *
 * <p><b>Order.</b> The source order of a {@link java.util.HashMap} is unspecified, so the order
 * of a result built from one is unspecified too.
 *
 * <p><b>Cycles.</b> A cycle in the input is not detected. A member that meets one recurses until
 * a {@link StackOverflowError}.
 *
 * <p><b>Null arguments.</b> A {@code null} argument throws a {@link NullPointerException} named
 * by the parameter.
 */
public final class Arr {

    private Arr() {
    }

    /**
     * Reads the value at a dot path.
     *
     * <p>The whole path is tried as one key of {@code root} first, so a key that contains dots is
     * found before the path is split. A stored {@code null} is returned as {@code null}; the
     * fallback is returned only for a missing path.
     *
     * @param root the map to read
     * @param path the dot path
     * @param fallback the value for a missing path, may be {@code null}
     * @return the stored value, which may be {@code null}, or {@code fallback} for a missing path
     * @throws NullPointerException if {@code root} or {@code path} is {@code null}
     */
    public static Object get(Map<String, ?> root, String path, Object fallback) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(path, "path");
        Object found = PathWalk.find(root, path);
        return found == PathWalk.MISSING ? fallback : found;
    }

    /**
     * Reads the value at a dot path as a value of the requested type.
     *
     * <p>The path is walked as in {@link #get}, with the whole path tried as one key of
     * {@code root} first. A missing path and a stored {@code null} both give an empty
     * {@link Optional}. A value that is an instance of {@code type}, a subclass included, is
     * returned as it is, with no conversion, so an {@link Integer} is not a {@link Long}. A
     * primitive class such as {@code int.class} is boxed first, so a Kotlin {@code Int::class.java}
     * works. Any other value throws a {@link DiwanCollectionsException} with the code
     * {@code PATH_VALUE_TYPE_MISMATCH}, kind {@code DATA}, and the context {@code path},
     * {@code expected} and {@code actual}, which hold the path and class names only, never the
     * value.
     *
     * @param <T> the requested type
     * @param root the map to read
     * @param path the dot path
     * @param type the requested class, which may be a primitive class
     * @return the value, or an empty {@link Optional} for a missing path or a stored {@code null}
     * @throws NullPointerException if {@code root}, {@code path} or {@code type} is {@code null}
     * @throws DiwanCollectionsException if the value is not an instance of the requested type
     */
    public static <T> Optional<T> getAs(Map<String, ?> root, String path, Class<T> type) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(type, "type");
        return PathWalk.readAs(root, path, type);
    }

    /**
     * Tells whether a dot path exists.
     *
     * <p>The whole path is tried as one key of {@code root} first, as in {@link #get}. A stored
     * {@code null} counts as present, and an empty {@code root} gives {@code false}.
     *
     * @param root the map to read
     * @param path the dot path
     * @return {@code true} when the path exists, {@code false} when it is missing
     * @throws NullPointerException if {@code root} or {@code path} is {@code null}
     */
    public static boolean has(Map<String, ?> root, String path) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(path, "path");
        return PathWalk.has(root, path);
    }

    /**
     * Tells whether every dot path in an {@link Iterable} exists.
     *
     * <p>The Iterable is read exactly once, into a copy, and every element is null-checked before
     * any path is read, so a {@code null} element throws whatever its position. An empty Iterable
     * gives {@code false}. The check stops at the first missing path.
     *
     * @param root the map to read
     * @param paths the dot paths to check
     * @return {@code true} when every path exists, {@code false} when the Iterable is empty or a
     *     path is missing
     * @throws NullPointerException if {@code root} or {@code paths} is {@code null}, or an
     *     element of {@code paths} is {@code null}
     */
    public static boolean has(Map<String, ?> root, Iterable<String> paths) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(paths, "paths");
        return PathWalk.hasAll(root, paths);
    }

    /**
     * Writes a value at a dot path and returns the result as a new map.
     *
     * <p>The whole path is never tried as one key, so a path with dots always walks. Missing nodes
     * are created, and a {@code null}, a scalar or a missing node on the path is replaced by a new
     * map without an error. The value is stored as it is and may be {@code null}.
     *
     * <p>The result is a new read-only {@link EnumerableMap}. Only the nodes on the path are
     * copied; every other branch is the same object as in the input, so the input must not be
     * changed afterwards. A node written with the keys {@code 0} to {@code n-1} in order is an
     * {@link EnumerableList}; a write at the index equal to the size appends, and a write beyond
     * the size gives a map. The root is always a map.
     *
     * @param root the map to read, left unchanged
     * @param path the dot path
     * @param value the value to store, may be {@code null}
     * @return a new read-only map with the value written
     * @throws NullPointerException if {@code root} or {@code path} is {@code null}
     */
    public static EnumerableMap<String, Object> set(
            Map<String, ?> root, String path, Object value) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(path, "path");
        return PathWriting.set(root, path, value);
    }

    /**
     * Removes the entry at a dot path and returns the result as a new map.
     *
     * <p>The whole path is tried as one key of {@code root} first, then the path is walked. A
     * missing path changes nothing: the result has the same content and no error is thrown.
     * Removing the only element of a list leaves an empty list, and removing a middle element
     * leaves a map keyed by the remaining indexes, which are not renumbered.
     *
     * <p>The result is a new read-only {@link EnumerableMap}. Only the nodes on the path are
     * copied; every other branch is the same object as in the input, so the input must not be
     * changed afterwards. The root is always a map.
     *
     * @param root the map to read, left unchanged
     * @param path the dot path, or a key that contains dots
     * @return a new read-only map without the entry
     * @throws NullPointerException if {@code root} or {@code path} is {@code null}
     */
    public static EnumerableMap<String, Object> forget(Map<String, ?> root, String path) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(path, "path");
        return PathWriting.forget(root, path);
    }

    /**
     * Flattens a nested map into one level of dot keys.
     *
     * <p>A nested map or list with entries is flattened, and a list item takes its index as the key
     * segment, so a list of lists gives double-index keys. An empty nested map or list and every
     * other value is a leaf and is stored as the same object. A later entry with an equal flat key
     * replaces the value and keeps the position of the first one. A map that contains itself
     * recurses until a {@link StackOverflowError}.
     *
     * <p>A nested {@link EnumerableMap} or {@link EnumerableList} is flattened like any
     * {@link Map} or {@link List}.
     *
     * <p>The order follows the source, so the order of a result built from a {@link
     * java.util.HashMap} is unspecified. The result is a new read-only {@link EnumerableMap}.
     *
     * @param root the map to flatten, left unchanged
     * @return a new read-only map from each dot key to its leaf value
     * @throws NullPointerException if {@code root} is {@code null}, or if a nested map holds a
     *     {@code null} key
     * @throws ClassCastException if a nested map holds a key that is not a {@link String}
     */
    public static EnumerableMap<String, Object> dot(Map<String, ?> root) {
        Objects.requireNonNull(root, "root");
        return PathFlattening.dot(root);
    }

    /**
     * Expands a map of dot keys into nested maps and lists.
     *
     * <p>Every key is split on every dot, with no shortcut for a key that holds a literal dot.
     * Entries are applied in order, and a later key replaces what an earlier key built. A
     * nested node whose keys are the indexes {@code 0} to {@code n-1} in order, with {@code n}
     * at least 1, is a list; any other nested node is a map. The root is always a map, even
     * when its keys are {@code 0} and {@code 1}. A value that is a {@link Map} or a
     * {@link java.util.List} is stored as the same object.
     *
     * <p>The result is a new read-only {@link EnumerableMap}.
     *
     * @param root the map of dot keys to expand, left unchanged
     * @return a new read-only map of the expanded nodes
     * @throws NullPointerException if {@code root} is {@code null}, or if a key of {@code root}
     *     is {@code null}
     */
    public static EnumerableMap<String, Object> undot(Map<String, ?> root) {
        Objects.requireNonNull(root, "root");
        return PathFlattening.undot(root);
    }

    /**
     * Reads the value at a dot path of a node, with the {@code *} wildcard.
     *
     * <p>The path is split on every dot, and the whole path is never tried as one literal key. A
     * segment equal to {@code *} reads every element of a {@link Map}, its values, or of a
     * {@link List}, in iteration order, and gives a new read-only {@link EnumerableList} that
     * holds {@code null} for an element whose rest of the path is missing. A second {@code *}
     * collapses the lists: the per-element lists are concatenated and every other result is
     * dropped. A {@code *} over something that is not a map or a list gives the fallback. A
     * {@code null}, a scalar or any other non-node root is missing. A stored {@code null} is
     * returned as {@code null}. The fallback is a value: a {@link java.util.function.Supplier}
     * is returned as it is and not called. There is no way to name a literal key {@code *}.
     * A cycle in the input recurses until a {@link StackOverflowError}.
     *
     * @param root the node to read, may be {@code null}
     * @param path the dot path
     * @param fallback the value for a missing path, may be {@code null}
     * @return the stored value, which may be {@code null}, a new read-only list for a wildcard
     *     path, or {@code fallback} for a missing path
     * @throws NullPointerException if {@code path} is {@code null}
     */
    public static Object dataGet(Object root, String path, Object fallback) {
        Objects.requireNonNull(path, "path");
        return PathWalk.dataGet(root, PathWalk.split(path), fallback);
    }

    /**
     * Reads the value at a path of segments of a node, with the {@code *} wildcard.
     *
     * <p>The segments are used as given, so a segment may hold a dot, and the whole path is never
     * tried as one literal key. A segment equal to {@code *} reads every element of a
     * {@link Map}, its values, or of a {@link List}, in iteration order, and gives a new
     * read-only {@link EnumerableList} that holds {@code null} for an element whose rest of the
     * path is missing. A second {@code *} collapses the lists: the per-element lists are
     * concatenated and every other result is dropped. A {@code *} over something that is not a
     * map or a list gives the fallback. A {@code null}, a scalar or any other non-node root is
     * missing. A stored {@code null} is returned as {@code null}. The fallback is a value: a
     * {@link java.util.function.Supplier} is returned as it is and not called. There is no way
     * to name a literal key {@code *}. A cycle in the input recurses until a
     * {@link StackOverflowError}.
     *
     * @param root the node to read, may be {@code null}
     * @param segments the path segments, at least one
     * @param fallback the value for a missing path, may be {@code null}
     * @return the stored value, which may be {@code null}, a new read-only list for a wildcard
     *     path, or {@code fallback} for a missing path
     * @throws NullPointerException if {@code segments} or one of its elements is {@code null}
     * @throws DiwanCollectionsException with {@code EMPTY_PATH} if {@code segments} is empty
     */
    public static Object dataGet(Object root, List<String> segments, Object fallback) {
        return PathWalk.dataGet(root, PathWalk.checked(segments, "dataGet"), fallback);
    }

    /**
     * Writes a value at a dot path of a copy of a node, with the {@code *} wildcard.
     *
     * <p>The path is split on every dot, with no shortcut for a key that holds a literal dot. A
     * segment equal to {@code *} is the wildcard: it replaces every element of a {@link Map} or
     * {@link List}, by the value when it is the last segment and otherwise by the write of the
     * rest of the path, and the keys stay. A {@code *} over something that is not a map or a list
     * replaces it by an empty map and writes nothing. A {@code null}, a scalar or a missing node
     * on the path is replaced by a new map, and a {@code null} or scalar root becomes an empty
     * map.
     *
     * <p>The returned root follows the shape rule like every written node: a list when its keys
     * are exactly 0..n-1 in order (so a map root with the keys {@code "0"} and {@code "1"} comes
     * back as a list), otherwise a map. An empty root keeps the kind it had, and a created root
     * is a map. The result is read-only. The input is left
     * unchanged and every untouched branch is the same object as in the input.
     *
     * @param root the node to copy, may be {@code null}, left unchanged
     * @param path the dot path
     * @param value the value to store, may be {@code null}
     * @return a new read-only map or list with the value written
     * @throws NullPointerException if {@code path} is {@code null}
     */
    public static Object dataSet(Object root, String path, Object value) {
        Objects.requireNonNull(path, "path");
        return PathWriting.dataSet(root, PathWalk.split(path), value);
    }

    /**
     * Writes a value at a path of segments of a copy of a node, with the {@code *} wildcard.
     *
     * <p>The segments are used as given, so a segment may hold a dot, and a segment equal to
     * {@code *} is the wildcard. A {@code *} replaces every element of a {@link Map} or
     * {@link List}, by the value when it is the last segment and otherwise by the write of the
     * rest of the path, and the keys stay. A {@code *} over something that is not a map or a list
     * replaces it by an empty map and writes nothing. A {@code null}, a scalar or a missing node
     * on the path is replaced by a new map, and a {@code null} or scalar root becomes an empty
     * map.
     *
     * <p>The returned root follows the shape rule like every written node: a list when its keys
     * are exactly 0..n-1 in order (so a map root with the keys {@code "0"} and {@code "1"} comes
     * back as a list), otherwise a map. An empty root keeps the kind it had, and a created root
     * is a map. The result is read-only. The input is left
     * unchanged and every untouched branch is the same object as in the input.
     *
     * @param root the node to copy, may be {@code null}, left unchanged
     * @param segments the path segments, at least one
     * @param value the value to store, may be {@code null}
     * @return a new read-only map or list with the value written
     * @throws NullPointerException if {@code segments} or one of its elements is {@code null}
     * @throws DiwanCollectionsException with {@code EMPTY_PATH} if {@code segments} is empty
     */
    public static Object dataSet(Object root, List<String> segments, Object value) {
        return PathWriting.dataSet(root, PathWalk.checked(segments, "dataSet"), value);
    }
}
