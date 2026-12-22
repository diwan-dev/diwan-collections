// --- about start ---
// desc: The path helpers: read, write, remove, flatten and expand nested maps and lists by path,
//     with one walk rule, strict path errors and writes that never change their input; also
//     copy or guard a whole tree.
// outline: get, getAs, has, set, forget, dot, undot, dataGet, dataSet, dataFill (string path and
//     segment list), dataForget (string path and segment list), deepCopy (map and list),
//     deepUnmodifiable (map and list)
// --- about end ---
package org.aristonis.diwan.collection.path;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.exception.DiwanCollectionsEmptyPathException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathCycleException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathKeyNotSegmentException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathMalformedException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathSetConflictException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathValueTypeMismatchException;
import org.aristonis.diwan.collection.internal.Covers;

/**
 * Reads, writes, removes, flattens and expands nested maps and lists by dot path, and copies or
 * guards a whole tree of them.
 *
 * <p>The rules below hold for every member of this class.
 *
 * <p><b>Walk rule.</b> A path is walked one segment at a time. A {@link Map} is read by the exact
 * {@code String} key equal to the segment. A {@link java.util.List} is read by a canonical index:
 * digits only, no sign, no leading zero except {@code "0"}, below the list size. Nodes are
 * {@link Map} and {@link List} only: an object with getters, an array-like type or a
 * {@link java.util.Set} is not walked, and a path that reaches one is missing. A {@link Map}
 * whose keys are not {@code String}s, such as a {@link java.util.TreeMap} with {@link Integer}
 * keys, may throw the JDK {@link ClassCastException} when a {@code String} segment is looked up.
 *
 * <p><b>Path strings.</b> A {@code String} path always splits on the dot and is never tried as
 * one key, so a key that holds a dot cannot be named by a {@code String} path. An empty path or
 * an empty segment, as in {@code "a..b"} or {@code "a."}, throws a
 * {@link DiwanCollectionsException} with {@code PATH_MALFORMED}, kind {@code USAGE}. The
 * segment-list forms of {@link #dataGet(Object, List, Object)},
 * {@link #dataSet(Object, List, Object)}, {@link #dataFill(Object, List, Object)} and
 * {@link #dataForget(Object, List)} take the segments as given, so a segment may be empty or
 * hold a dot, and an empty list throws {@code EMPTY_PATH}, kind {@code USAGE}.
 *
 * <p><b>Null versus missing.</b> A stored {@code null} is a present value. A path is missing only
 * when a segment has no node to read. For {@code dataFill} a stored {@code null} at the last
 * segment is present too, so it is kept and never filled.
 *
 * <p><b>Fallback.</b> A fallback is a plain value. A {@link java.util.function.Supplier} given as
 * a fallback is returned as it is and never called.
 *
 * <p><b>Writes.</b> A member that changes a tree does not change its input: it returns a new
 * read-only map or list. It copies only the nodes on the path and shares every other branch with
 * the input, so the caller must not change the input afterwards. A node the caller gave keeps its
 * type: a {@link Map} stays a map and a {@link List} stays a list. On a list, a write at the
 * index equal to the size appends; a larger index or a segment that is not an index throws
 * {@code PATH_SET_CONFLICT}, kind {@code DATA}. A scalar or a stored {@code null} in the way of a
 * write throws {@code PATH_SET_CONFLICT} too and nothing changes, while a write at the last
 * segment replaces the value found there. {@code dataFill} writes only where the last segment is
 * missing and keeps every present value, and {@code dataForget} removes the value at the last
 * segment; removing a list element shifts the later indexes down by one. A missing parent that a
 * write creates counts as a write, also when the last segment is then not written. When nothing
 * is written or removed, the result is the same instance only for a node the library copied; an
 * adopt view and a plain JDK {@link Map} or {@link List} come back as a read-only copy, a
 * {@code null} root stays {@code null}, and {@code dataForget} returns a scalar root as it is.
 *
 * <p><b>Shape rule.</b> A node that Arr creates for a missing entry is a list only when its keys
 * are the indexes {@code 0} to {@code n-1} in order, with {@code n} at least 1, and a map
 * otherwise.
 *
 * <p><b>Wildcard.</b> In {@code dataGet}, {@code dataSet}, {@code dataFill} and
 * {@code dataForget}, a segment equal to {@code *} stands for every element of a map or list. A
 * read gives a list of the per-element results, with {@code null} for an element whose rest of
 * the path is missing, and a second {@code *} collapses the lists. A write reaches every
 * element; a value that is not a map or a list in the way throws {@code PATH_SET_CONFLICT}, and
 * a missing target becomes an empty map. {@code dataForget} never throws on structure and leaves
 * such an entry as it is. A bare {@code *} as the last segment does nothing in {@code dataFill}
 * and {@code dataForget}.
 *
 * <p><b>Order.</b> The source order of a {@link java.util.HashMap} is unspecified, so the order
 * of a result built from one is unspecified too.
 *
 * <p><b>Errors.</b> Every error that names a path carries the member name, positions or depths
 * and class names only, never a key or a value. {@link #dot} and {@code deepCopy} read the
 * whole tree without overflowing the stack on deep nesting. {@code dot} also throws
 * {@code PATH_KEY_NOT_SEGMENT} for a key that is null, not a String, empty or holds a dot and
 * {@code PATH_CYCLE} for a cycle.
 *
 * <p><b>Whole tree.</b> {@code deepCopy} and {@code deepUnmodifiable} work on every map and list
 * of a tree. Only a {@link Map} and a {@link List} are nodes; every other value, a
 * {@link java.util.Set} and an array included, is a leaf that stays the same object and is
 * neither copied nor guarded. Keys are the same objects too and are not guarded.
 * {@code deepCopy} only copies and its result can be changed. {@code deepUnmodifiable} only
 * guards: it copies no map or list. For a changeable tree that later changes to the data must
 * not reach, copy it; for a read-only one, pass the copy to {@code deepUnmodifiable}. A tree
 * that contains itself may overflow the stack in {@code hashCode}, {@code equals} and
 * {@code toString}, as with the JDK collections.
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
     * <p>The path is split on the dot and walked by the walk rule. A stored {@code null} is
     * returned as {@code null}; the fallback is returned only for a missing path.
     *
     * @param root the map to read
     * @param path the dot path
     * @param fallback the value for a missing path, may be {@code null}
     * @return the stored value, which may be {@code null}, or {@code fallback} for a missing path
     * @throws NullPointerException if {@code root} or {@code path} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if {@code path} is empty or
     *     has an empty segment, its position being that of the first empty segment
     */
    public static Object get(Map<String, ?> root, String path, Object fallback) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(path, "path");
        Object found = PathWalk.find(root, path, PathGrammar.MEMBER_GET);
        return found == PathWalk.MISSING ? fallback : found;
    }

    /**
     * Reads the value at a dot path as a value of the requested type.
     *
     * <p>The path is walked as in {@link #get}. A missing path and a stored {@code null} both give
     * an empty {@link Optional}. A value that is an instance of {@code type}, a subclass
     * included, is returned as it is, with no conversion, so an {@link Integer} is not a
     * {@link Long}. A primitive class such as {@code int.class} is boxed first, so a Kotlin
     * {@code Int::class.java} works. Any other value throws {@code PATH_VALUE_TYPE_MISMATCH},
     * kind {@code DATA}, with the context {@code member}, {@code expected} and {@code actual},
     * which hold the operation name and class names only, never the value.
     *
     * @param <T> the requested type
     * @param root the map to read
     * @param path the dot path
     * @param type the requested class, which may be a primitive class
     * @return the value, or an empty {@link Optional} for a missing path or a stored {@code null}
     * @throws NullPointerException if {@code root}, {@code path} or {@code type} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if {@code path} is empty or
     *     has an empty segment
     * @throws DiwanCollectionsPathValueTypeMismatchException if the value is not an instance of
     *     the requested type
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
     * <p>The path is split on the dot and walked as in {@link #get}. A stored {@code null} counts
     * as present.
     *
     * @param root the map to read
     * @param path the dot path
     * @return {@code true} when the path exists, {@code false} when it is missing
     * @throws NullPointerException if {@code root} or {@code path} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if {@code path} is empty or
     *     has an empty segment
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
     * @throws DiwanCollectionsPathMalformedException if a checked path is empty or
     *     has an empty segment
     */
    public static boolean has(Map<String, ?> root, Iterable<String> paths) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(paths, "paths");
        return PathWalk.hasAll(root, paths);
    }

    /**
     * Writes a value at a dot path and returns the result as a new map.
     *
     * <p>The path is split on the dot. Missing nodes are created by the shape rule. A caller
     * {@link Map} stays a map and a caller {@link List} stays a list. On a list, an index equal to
     * the size appends. The value is stored as it is and may be {@code null}.
     *
     * <p>The result is a new read-only {@link EnumerableMap}. Only the nodes on the path are
     * copied; every other branch is the same object as in the input, so the input must not be
     * changed afterwards. The root is always a map.
     *
     * @param root the map to read, left unchanged
     * @param path the dot path
     * @param value the value to store, may be {@code null}
     * @return a new read-only map with the value written
     * @throws NullPointerException if {@code root} or {@code path} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if {@code path} is empty or
     *     has an empty segment, and DiwanCollectionsPathSetConflictException if a scalar or a
     *     stored
     *     {@code null} is in the way, a list index is larger than the size or a segment on a list
     *     is not an index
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
     * <p>The path is split on the dot and walked by the walk rule. A missing path changes nothing:
     * the result has the same content and no error is thrown. Removing an element of a list
     * removes it and shifts the later elements down, so the list stays a list.
     *
     * <p>The result is a new read-only {@link EnumerableMap}. Only the nodes on the path are
     * copied; every other branch is the same object as in the input, so the input must not be
     * changed afterwards. The root is always a map.
     *
     * @param root the map to read, left unchanged
     * @param path the dot path
     * @return a new read-only map without the entry
     * @throws NullPointerException if {@code root} or {@code path} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if {@code path} is empty or
     *     has an empty segment
     */
    public static EnumerableMap<String, Object> forget(Map<String, ?> root, String path) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(path, "path");
        return PathWriting.forget(root, path);
    }

    /**
     * Flattens a nested map into one level of dot keys.
     *
     * <p>A nested map or list with entries is flattened, and a list item takes its index as the
     * key segment, so a list of lists gives double-index keys. An empty nested map or list and
     * every other value is a leaf and is stored as the same object. The walk uses an explicit
     * stack, so deep nesting does not overflow the call stack, and a node reached by two branches
     * without a cycle is flattened under both.
     *
     * <p>A nested {@link EnumerableMap} or {@link EnumerableList} is flattened like any
     * {@link Map} or {@link List}.
     *
     * <p>The order follows the source, so the order of a result built from a {@link
     * java.util.HashMap} is unspecified. The result is a new read-only {@link EnumerableMap}.
     *
     * @param root the map to flatten, left unchanged
     * @return a new read-only map from each dot key to its leaf value
     * @throws NullPointerException if {@code root} is {@code null}
     * @throws DiwanCollectionsPathKeyNotSegmentException if a key is {@code null}, is not a {@link
     *     String},
     *     is empty or holds a dot
     * @throws DiwanCollectionsPathCycleException if a map or list holds itself
     */
    public static EnumerableMap<String, Object> dot(Map<String, ?> root) {
        Objects.requireNonNull(root, "root");
        return PathFlattening.dot(root);
    }

    /**
     * Expands a map of dot keys into nested maps and lists.
     *
     * <p>Every key is split on the dot. Entries are applied in order, and a later key replaces a
     * value an earlier key wrote at the same path. A key that goes through a scalar or a stored
     * {@code null} an earlier key wrote throws. A {@link Map} or {@link List} an earlier key
     * stored is copied, and the later key writes into the copy, so the caller's map or list is
     * never changed. A node that Arr creates is a list by the shape rule and a map otherwise. The
     * root is always a map, even when its keys are {@code 0} and {@code 1}. A value that is a
     * {@link Map} or a {@link List} is stored as the same object, and the values are not walked.
     *
     * <p>The result is a new read-only {@link EnumerableMap}.
     *
     * @param root the map of dot keys to expand, left unchanged
     * @return a new read-only map of the expanded nodes
     * @throws NullPointerException if {@code root} is {@code null}
     * @throws DiwanCollectionsPathKeyNotSegmentException if a key of {@code root} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if a key is empty or has an
     *     empty segment, and DiwanCollectionsPathSetConflictException if a key goes through a
     *     scalar or a
     *     stored {@code null} an earlier key wrote
     */
    public static EnumerableMap<String, Object> undot(Map<String, ?> root) {
        Objects.requireNonNull(root, "root");
        return PathFlattening.undot(root);
    }

    /**
     * Reads the value at a dot path of a node, with the {@code *} wildcard.
     *
     * <p>The path is split on the dot and walked by the walk rule. A segment equal to {@code *}
     * reads every element of a {@link Map}, its values, or of a {@link List}, in iteration order,
     * and gives a new read-only {@link EnumerableList} that holds {@code null} for an element
     * whose rest of the path is missing. A second {@code *} collapses the lists: the per-element
     * lists are concatenated and every other result is dropped. A {@code *} over something that
     * is not a map or a list gives the fallback. A {@code null}, a scalar or any other non-node
     * root is missing. A stored {@code null} is returned as {@code null}. There is no way to name
     * a key {@code *}.
     *
     * @param root the node to read, may be {@code null}
     * @param path the dot path
     * @param fallback the value for a missing path, may be {@code null}
     * @return the stored value, which may be {@code null}, a new read-only list for a wildcard
     *     path, or {@code fallback} for a missing path
     * @throws NullPointerException if {@code path} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if {@code path} is empty or
     *     has an empty segment
     */
    public static Object dataGet(Object root, String path, Object fallback) {
        Objects.requireNonNull(path, "path");
        return PathWalk.dataGet(
                root, PathGrammar.split(path, PathGrammar.MEMBER_DATA_GET), fallback);
    }

    /**
     * Reads the value at a path of segments of a node, with the {@code *} wildcard.
     *
     * <p>The segments are taken as given, so a segment may be empty or hold a dot. A segment
     * equal to {@code *} reads every element of a {@link Map}, its values, or of a {@link List},
     * in iteration order, and gives a new read-only {@link EnumerableList} that holds
     * {@code null} for an element whose rest of the path is missing. A second {@code *} collapses
     * the lists: the per-element lists are concatenated and every other result is dropped. A
     * {@code *} over something that is not a map or a list gives the fallback. A {@code null}, a
     * scalar or any other non-node root is missing. A stored {@code null} is returned as
     * {@code null}. There is no way to name a key {@code *}.
     *
     * @param root the node to read, may be {@code null}
     * @param segments the path segments, at least one
     * @param fallback the value for a missing path, may be {@code null}
     * @return the stored value, which may be {@code null}, a new read-only list for a wildcard
     *     path, or {@code fallback} for a missing path
     * @throws NullPointerException if {@code segments} or one of its elements is {@code null}
     * @throws DiwanCollectionsEmptyPathException if {@code segments} is empty
     */
    public static Object dataGet(Object root, List<String> segments, Object fallback) {
        return PathWalk.dataGet(
                root, PathWalk.checked(segments, PathGrammar.MEMBER_DATA_GET), fallback);
    }

    /**
     * Writes a value at a dot path of a copy of a node, with the {@code *} wildcard.
     *
     * <p>The path is split on the dot. A {@code null} root starts as an empty map, and a scalar
     * root throws. A segment equal to {@code *} is the wildcard: it writes every element of a
     * {@link Map} or {@link List}, the value when it is the last segment and otherwise the rest of
     * the path, and the keys stay. A value that is not a map or a list in the way of a {@code *}
     * throws, and a missing target becomes an empty map. A caller map stays a map and a caller
     * list stays a list.
     *
     * <p>The result is read-only. The input is left unchanged and every untouched branch is the
     * same object as in the input, so the input must not be changed afterwards.
     *
     * @param root the node to copy, may be {@code null}, left unchanged
     * @param path the dot path
     * @param value the value to store, may be {@code null}
     * @return a new read-only map or list with the value written
     * @throws NullPointerException if {@code path} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if {@code path} is empty or
     *     has an empty segment, and DiwanCollectionsPathSetConflictException if the root is a
     *     scalar, a
     *     scalar or a stored {@code null} is in the way, a list index is larger than the size or
     *     a segment on a list is not an index
     */
    public static Object dataSet(Object root, String path, Object value) {
        Objects.requireNonNull(path, "path");
        return PathWriting.dataSet(
                root, PathGrammar.split(path, PathGrammar.MEMBER_DATA_SET), value);
    }

    /**
     * Writes a value at a path of segments of a copy of a node, with the {@code *} wildcard.
     *
     * <p>The segments are taken as given, so a segment may be empty or hold a dot. A {@code null}
     * root starts as an empty map, and a scalar root throws. A segment equal to {@code *} writes
     * every element of a {@link Map} or {@link List}, the value when it is the last segment and
     * otherwise the rest of the path, and the keys stay. A value that is not a map or a list in
     * the way of a {@code *} throws, and a missing target becomes an empty map. A caller map stays
     * a map and a caller list stays a list.
     *
     * <p>The result is read-only. The input is left unchanged and every untouched branch is the
     * same object as in the input, so the input must not be changed afterwards.
     *
     * @param root the node to copy, may be {@code null}, left unchanged
     * @param segments the path segments, at least one
     * @param value the value to store, may be {@code null}
     * @return a new read-only map or list with the value written
     * @throws NullPointerException if {@code segments} or one of its elements is {@code null}
     * @throws DiwanCollectionsEmptyPathException if {@code segments} is empty
     * @throws DiwanCollectionsPathSetConflictException if the root is a scalar, if a
     *     scalar or a stored {@code null} is in the way, if a list index is larger than the size,
     *     or if a segment on a list is not an index
     */
    public static Object dataSet(Object root, List<String> segments, Object value) {
        return PathWriting.dataSet(
                root, PathWalk.checked(segments, PathGrammar.MEMBER_DATA_SET), value);
    }

    /**
     * Writes a value at a dot path of a copy of a node, only where the last segment is missing.
     *
     * <p>The path is split on the dot. The {@code *} segment stands for every entry of a map or
     * list, so {@code rows.*.k} fills {@code k} only in the rows that lack it. A {@code *} at the
     * end writes nothing. An entry that is present is kept: a stored {@code null} and every falsy
     * value such as {@code 0}, an empty string, {@code false}, an empty list and an empty map
     * count as present. A missing parent is created as an empty map. A {@code null} root starts
     * as an empty map, except that a {@code null} root whose first segment is {@code *} gives
     * {@code null}. A scalar root throws. A caller map stays a map and a caller list stays a
     * list. On a list, a segment that is a canonical index below the size names an element, the
     * size itself appends, and any other segment throws. A {@code *} on a list stands only for
     * the elements that exist and never appends.
     *
     * <p>The path is read once before anything is written, to find out whether anything is
     * missing. A missing parent counts as a write: a fill creates a missing parent before a
     * {@code *}, so {@code dataFill} on an empty map with {@code foo.*.bar} gives
     * {@code {foo={}}}, as {@code dataSet} does. Only a path that meets nothing missing returns
     * the no-op result: the call writes nothing and opens no copy, a node the library copied
     * comes back as itself, and an adopt view or a plain JDK map or list comes back as a new
     * read-only copy. A branch that needs no write is never copied.
     *
     * <p>The result is a new read-only map or list. The input is left unchanged, also when the
     * call throws, and every untouched branch is the same object as in the input, so the input
     * must not be changed afterwards. The value is stored as given, so under a {@code *} the one
     * instance lands in every entry that lacks the leaf; pass an immutable value when the rows
     * must not share it.
     *
     * @param root the node to copy, may be {@code null}, left unchanged
     * @param path the dot path
     * @param value the value to store where the last segment is missing, may be {@code null}
     * @return a new read-only map or list with the value written, the root itself or a read-only
     *     copy of it when nothing is missing, or {@code null} for a {@code null} root whose
     *     first segment is {@code *}
     * @throws NullPointerException if {@code path} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if {@code path} is empty or has an empty
     *     segment
     * @throws DiwanCollectionsPathSetConflictException if the root is a scalar, if a
     *     scalar or a stored {@code null} is in the way, if a list index is larger than the size,
     *     or if a segment on a list is not an index
     */
    public static Object dataFill(Object root, String path, Object value) {
        Objects.requireNonNull(path, "path");
        return PathWriting.dataFill(
                root, PathGrammar.split(path, PathGrammar.MEMBER_DATA_FILL), value);
    }

    /**
     * Writes a value at a path of segments of a copy of a node, only where the last segment is
     * missing.
     *
     * <p>The segments are taken as given and never split again, so a segment may be empty or hold
     * a dot: {@code ["a.b"]} names the one flat key {@code a.b}, where the string path
     * {@code "a.b"} names {@code b} inside {@code a}. A segment equal to {@code *} stands for
     * every entry of a map or list, and a {@code *} at the end writes nothing. An entry that is
     * present is kept, a stored {@code null} and every falsy value included. A missing parent is
     * created as an empty map. A {@code null} root starts as an empty map, except that a
     * {@code null} root whose first segment is {@code *} gives {@code null}. A scalar root
     * throws. A caller map stays a map and a caller list stays a list.
     *
     * <p>The path is read once before anything is written, as in the string form. Only a path
     * that meets nothing missing returns the no-op result: a node the library copied comes back
     * as itself, and an adopt view or a plain JDK map or list comes back as a new read-only
     * copy.
     *
     * <p>The result is a new read-only map or list. The input is left unchanged, also when the
     * call throws, and every untouched branch is the same object as in the input, so the input
     * must not be changed afterwards. The value is stored as given, so under a {@code *} the one
     * instance lands in every entry that lacks the leaf; pass an immutable value when the rows
     * must not share it. A {@code *} on a list stands only for the elements that exist and never
     * appends.
     *
     * @param root the node to copy, may be {@code null}, left unchanged
     * @param segments the path segments, at least one
     * @param value the value to store where the last segment is missing, may be {@code null}
     * @return a new read-only map or list with the value written, the root itself or a read-only
     *     copy of it when nothing is missing, or {@code null} for a {@code null} root whose
     *     first segment is {@code *}
     * @throws NullPointerException if {@code segments} or one of its elements is {@code null}
     * @throws DiwanCollectionsEmptyPathException if {@code segments} is empty
     * @throws DiwanCollectionsPathSetConflictException if the root is a scalar, if a
     *     scalar or a stored {@code null} is in the way, if a list index is larger than the size,
     *     or if a segment on a list is not an index
     */
    public static Object dataFill(Object root, List<String> segments, Object value) {
        return PathWriting.dataFill(
                root, PathWalk.checked(segments, PathGrammar.MEMBER_DATA_FILL), value);
    }

    /**
     * Removes the value at a dot path of a copy of a node.
     *
     * <p>The path is split on the dot. The last segment names a map key or a list index, and a
     * stored {@code null} is removed like any other value. Removing a list element shifts the
     * later elements down by one, so the list stays a list with no hole. The {@code *} segment
     * stands for every entry of a map or list: with more segments after it the rest of the path
     * is applied to every entry, and a {@code *} at the end removes nothing. An entry that is
     * not a map or list, or where the rest of the path finds nothing, stays as it is.
     *
     * <p>Nothing to remove is a silent no-op and never throws on structure: a {@code null} or
     * scalar root, a scalar or a stored {@code null} in the middle of the path, a missing key, a
     * list index that is not canonical or lies past the end, and an empty node under a
     * {@code *}. The no-op result is the root itself when it is a node the library copied, a
     * new read-only copy when it is an adopt view or a plain JDK map or list, {@code null} for a
     * {@code null} root and the scalar itself for a scalar root.
     *
     * <p>The result is a new read-only map or list. The input is left unchanged and every
     * untouched branch is the same object as in the input, so the input must not be changed
     * afterwards.
     *
     * @param root the node to copy, may be {@code null}, left unchanged
     * @param path the dot path
     * @return a new read-only map or list without the value, the root itself or a read-only copy
     *     of it when nothing was removed, {@code null} for a {@code null} root, or a scalar root
     *     as it is
     * @throws NullPointerException if {@code path} is {@code null}
     * @throws DiwanCollectionsPathMalformedException if {@code path} is empty or has an empty
     *     segment
     */
    public static Object dataForget(Object root, String path) {
        Objects.requireNonNull(path, "path");
        return PathRemoval.dataForget(
                root, PathGrammar.split(path, PathGrammar.MEMBER_DATA_FORGET));
    }

    /**
     * Removes the value at a path of segments of a copy of a node.
     *
     * <p>The segments are taken as given and never split again, so a segment may be empty or hold
     * a dot: {@code ["a.b"]} names the one flat key {@code a.b}, where the string path
     * {@code "a.b"} names {@code b} inside {@code a}. A segment equal to {@code *} stands for
     * every entry of a map or list, and a {@code *} at the end removes nothing. The last segment
     * names a map key or a list index, a stored {@code null} is removed like any other value,
     * and removing a list element shifts the later elements down by one.
     *
     * <p>Nothing to remove is a silent no-op and never throws on structure, as in the string
     * form. The no-op result is the root itself when it is a node the library copied, a new
     * read-only copy when it is an adopt view or a plain JDK map or list, {@code null} for a
     * {@code null} root and the scalar itself for a scalar root.
     *
     * <p>The result is a new read-only map or list. The input is left unchanged, also when the
     * call throws, and every untouched branch is the same object as in the input, so the input
     * must not be changed afterwards.
     *
     * @param root the node to copy, may be {@code null}, left unchanged
     * @param segments the path segments, at least one
     * @return a new read-only map or list without the value, the root itself or a read-only copy
     *     of it when nothing was removed, {@code null} for a {@code null} root, or a scalar root
     *     as it is
     * @throws NullPointerException if {@code segments} or one of its elements is {@code null}
     * @throws DiwanCollectionsEmptyPathException if {@code segments} is empty
     */
    public static Object dataForget(Object root, List<String> segments) {
        return PathRemoval.dataForget(
                root, PathWalk.checked(segments, PathGrammar.MEMBER_DATA_FORGET));
    }

    /**
     * Copies a map and every map and list below it.
     *
     * <p>Every map becomes a new {@link java.util.LinkedHashMap} and every list a new
     * {@link java.util.ArrayList}, also a read-only one, so the result can be changed at every
     * level. Keys are the same objects, and the iteration order, {@code null} values and empty
     * maps and lists are kept. A map or list reached twice is one map or list in the copy, and
     * one that contains itself gives a copy that contains itself. Each map and list is read once,
     * with no recursion.
     *
     * <p>The copy compares keys by {@code equals}. A map keyed by identity, or by a comparator
     * inconsistent with {@code equals}, is not supported: keys that are equal become one entry.
     *
     * @param <K> the key type
     * @param root the map to copy, left unchanged
     * @return a new changeable copy
     * @throws NullPointerException if {@code root} is {@code null}
     */
    @SuppressWarnings("unchecked")
    public static <K> Map<K, Object> deepCopy(Map<K, ?> root) {
        Objects.requireNonNull(root, "root");
        return (Map<K, Object>) TreeCopying.copy(root);
    }

    /**
     * Copies a list and every map and list below it, by the rules of {@link #deepCopy(Map)}.
     *
     * @param root the list to copy, left unchanged
     * @return a new changeable copy
     * @throws NullPointerException if {@code root} is {@code null}
     */
    @SuppressWarnings("unchecked")
    public static List<Object> deepCopy(List<?> root) {
        Objects.requireNonNull(root, "root");
        return (List<Object>) TreeCopying.copy(root);
    }

    /**
     * Puts a read-only cover over a map that also guards every map and list value below it.
     *
     * <p>No map or list is copied and nothing is read by this call. A nested map or list is
     * covered when it is read, so two reads of one key give equal covers that need not be the
     * same instance. A later change to the source shows through, so do not change it afterwards.
     * A result of this method, given again or met as a nested value, comes back as the same
     * instance. A read-only map or list made by {@code of} or {@code adopt} is still covered,
     * because it may hold changeable values.
     *
     * <p>A nested cover is a nested {@link EnumerableMap} or {@link EnumerableList}, so
     * {@code toPrettyJson} writes it compact.
     *
     * @param <K> the key type
     * @param root the map to guard, left unchanged
     * @return a read-only map over {@code root}
     * @throws NullPointerException if {@code root} is {@code null}
     */
    @SuppressWarnings("unchecked")
    public static <K> EnumerableMap<K, Object> deepUnmodifiable(Map<K, ?> root) {
        Objects.requireNonNull(root, "root");
        return (EnumerableMap<K, Object>) Covers.cover(root);
    }

    /**
     * Puts a read-only cover over a list that also guards every map and list value below it, by
     * the rules of {@link #deepUnmodifiable(Map)}.
     *
     * @param root the list to guard, left unchanged
     * @return a read-only list over {@code root}
     * @throws NullPointerException if {@code root} is {@code null}
     */
    @SuppressWarnings("unchecked")
    public static EnumerableList<Object> deepUnmodifiable(List<?> root) {
        Objects.requireNonNull(root, "root");
        return (EnumerableList<Object>) Covers.cover(root);
    }
}
