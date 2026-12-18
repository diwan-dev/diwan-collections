// --- about start ---
// desc: Reads a nested map or list by dot path: the step rule, the typed read and the wildcard
//     read. PathGrammar splits the path; this class only walks it.
// outline: step, indexKeyed, entriesOf, find, has, hasAll, readAs, boxed, walk, checked,
//     copyNonNull, dataGet, isFilled, isContainer
// --- about end ---
package org.aristonis.diwan.collection.path;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.aristonis.diwan.collection.exception.DiwanCollectionsEmptyPathException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathMalformedException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathValueTypeMismatchException;
import org.aristonis.diwan.collection.list.ListBridge;

/**
 * Walks a nested map or list by the segments of a dot path, one step per segment.
 *
 * <p>The walk and the typed and wildcard reads live here; the split of a path into segments and
 * the index rule are in {@link PathGrammar}. The segment-list forms take segments as given.
 */
final class PathWalk {

    /** Tells a missing path from a stored {@code null}; never handed to a caller. */
    static final Object MISSING = new Object();

    private PathWalk() {
    }

    /**
     * Takes one step into a node by one segment.
     *
     * @param node the node to read: a map, a list, or anything else
     * @param segment the key, or the canonical index for a list
     * @return the child, which may be {@code null}, or {@link #MISSING}
     */
    static Object step(Object node, String segment) {
        if (node instanceof Map<?, ?> map) {
            Object value = map.get(segment);
            if (value != null || map.containsKey(segment)) {
                return value;
            }
            return MISSING;
        }
        if (node instanceof List<?> list) {
            int i = PathGrammar.index(segment);
            if (i >= 0 && i < list.size()) {
                return list.get(i);
            }
        }
        return MISSING;
    }

    /**
     * Views a list as entries keyed by its indexes.
     *
     * @param list the list to view
     * @return a new map with the keys {@code "0"}, {@code "1"} and so on, in order
     */
    static LinkedHashMap<Object, Object> indexKeyed(List<?> list) {
        LinkedHashMap<Object, Object> entries = new LinkedHashMap<>();
        int i = 0;
        for (Object element : list) {
            entries.put(Integer.toString(i), element);
            i++;
        }
        return entries;
    }

    /**
     * Views a node as entries.
     *
     * @param node a map, a list, or anything else
     * @return the map itself, the index-keyed entries of a list, or an empty map
     */
    static Map<?, ?> entriesOf(Object node) {
        if (node instanceof Map<?, ?> map) {
            return map;
        }
        if (node instanceof List<?> list) {
            return indexKeyed(list);
        }
        return new LinkedHashMap<>();
    }

    /**
     * Tells whether a fill of a path would write nothing into a node, reading it only. A plain
     * segment is filled when the entry exists, a stored {@code null} counting as present, and
     * the rest of the path is filled in it. A wildcard before the last segment is filled when
     * every entry of the node is filled for the rest of the path; a wildcard at the last
     * segment is filled when the node is a map or a list. A node that is neither, such as a
     * scalar or a stored {@code null}, is never filled, so the write that follows reports the
     * conflict.
     *
     * @param node the node to read, may be anything
     * @param segments the path segments, at least one
     * @param position the index of the segment to apply to the node
     * @return {@code true} when a fill writes nothing, {@code false} otherwise; never throws
     */
    static boolean isFilled(Object node, List<String> segments, int position) {
        String segment = segments.get(position);
        boolean isLast = position == segments.size() - 1;
        if (PathGrammar.WILDCARD.equals(segment)) {
            return isLast ? isContainer(node) : areEntriesFilled(node, segments, position + 1);
        }
        Object child = step(node, segment);
        if (child == MISSING) {
            return false;
        }
        return isLast || isFilled(child, segments, position + 1);
    }

    private static boolean areEntriesFilled(Object node, List<String> segments, int position) {
        Collection<?> entries;
        if (node instanceof Map<?, ?> map) {
            entries = map.values();
        } else if (node instanceof List<?> list) {
            entries = list;
        } else {
            return false;
        }
        for (Object entry : entries) {
            if (!isFilled(entry, segments, position)) {
                return false;
            }
        }
        return true;
    }

    static boolean isContainer(Object node) {
        return node instanceof Map || node instanceof List;
    }

    /**
     * Reads a path by splitting it and walking the segments.
     *
     * @param root the map to read
     * @param path the dot path
     * @param member the name of the calling member, used in the error
     * @return the value, which may be {@code null}, or {@link #MISSING}
     * @throws DiwanCollectionsPathMalformedException when the path is empty
     *     or has an empty segment
     */
    static Object find(Map<String, ?> root, String path, String member) {
        return walk(root, PathGrammar.split(path, member));
    }

    /**
     * Tells whether a path exists, a stored {@code null} counting as present.
     *
     * @param root the map to read
     * @param path the dot path
     * @return {@code true} when the path exists, {@code false} when it is missing
     * @throws DiwanCollectionsPathMalformedException when the path is empty
     *     or has an empty segment
     */
    static boolean has(Map<String, ?> root, String path) {
        return find(root, path, PathGrammar.MEMBER_HAS) != MISSING;
    }

    /**
     * Tells whether every path exists, reading the Iterable once and checking each element first.
     *
     * @param root the map to read
     * @param paths the paths to check, read once into a copy before any path is checked
     * @return {@code true} when every path exists, {@code false} when the Iterable is empty or a
     *     path is missing
     * @throws DiwanCollectionsPathMalformedException when a checked path is
     *     empty or has an empty segment
     */
    static boolean hasAll(Map<String, ?> root, Iterable<String> paths) {
        List<String> copy = copyNonNull(paths, "paths");
        if (copy.isEmpty()) {
            return false;
        }
        for (String path : copy) {
            if (!has(root, path)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Reads a path as a value of the requested type; a primitive class is read as its wrapper.
     *
     * @param <T> the requested type
     * @param root the map to read
     * @param path the dot path
     * @param type the requested class, which may be a primitive class
     * @return the value, or empty when the path is missing or holds {@code null}
     * @throws DiwanCollectionsPathValueTypeMismatchException when the value is not an instance of
     *     the requested
     *     type, or DiwanCollectionsPathMalformedException when the path is empty or has an empty
     *     segment
     */
    static <T> Optional<T> readAs(Map<String, ?> root, String path, Class<T> type) {
        Object found = find(root, path, PathGrammar.MEMBER_GET_AS);
        if (found == MISSING || found == null) {
            return Optional.empty();
        }
        Class<T> wanted = boxed(type);
        if (wanted.isInstance(found)) {
            return Optional.of(wanted.cast(found));
        }
        throw new DiwanCollectionsPathValueTypeMismatchException(
                PathGrammar.MEMBER_GET_AS, wanted, found.getClass());
    }

    /**
     * Maps a primitive class to its wrapper class.
     *
     * @param <T> the class type
     * @param type the class to map
     * @return the wrapper of a primitive class, or the class itself
     */
    @SuppressWarnings("unchecked")
    private static <T> Class<T> boxed(Class<T> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        Class<?> wrapper;
        if (type == boolean.class) {
            wrapper = Boolean.class;
        } else if (type == byte.class) {
            wrapper = Byte.class;
        } else if (type == char.class) {
            wrapper = Character.class;
        } else if (type == short.class) {
            wrapper = Short.class;
        } else if (type == int.class) {
            wrapper = Integer.class;
        } else if (type == long.class) {
            wrapper = Long.class;
        } else if (type == float.class) {
            wrapper = Float.class;
        } else if (type == double.class) {
            wrapper = Double.class;
        } else {
            return type;
        }
        return (Class<T>) wrapper;
    }

    /**
     * Steps through a range of segments, stopping at the first missing one.
     *
     * @param node the node to start from
     * @param segments the path segments
     * @param from the first segment to use, inclusive
     * @param to the end of the range, exclusive
     * @return the value, which may be {@code null}, or {@link #MISSING}
     */
    static Object walk(Object node, List<String> segments, int from, int to) {
        Object current = node;
        for (int i = from; i < to; i++) {
            current = step(current, segments.get(i));
            if (current == MISSING) {
                return MISSING;
            }
        }
        return current;
    }

    /**
     * Steps through every segment, stopping at the first missing one.
     *
     * @param root the node to start from
     * @param segments the path segments
     * @return the value, which may be {@code null}, or {@link #MISSING}
     */
    static Object walk(Object root, List<String> segments) {
        return walk(root, segments, 0, segments.size());
    }

    /**
     * Copies caller-supplied segments after checking them.
     *
     * @param segments the path segments to check
     * @param member the name of the calling member, used in the error
     * @return a new list holding the same segments
     * @throws NullPointerException when the list or one of its elements is {@code null}
     * @throws DiwanCollectionsEmptyPathException when the list is empty
     */
    static List<String> checked(List<String> segments, String member) {
        Objects.requireNonNull(segments, "segments");
        List<String> copy = copyNonNull(segments, "segments");
        if (copy.isEmpty()) {
            throw new DiwanCollectionsEmptyPathException(member);
        }
        return copy;
    }

    /**
     * Copies an Iterable into a new list, checking each element.
     *
     * @param items the elements to copy
     * @param name the name used in the error for a {@code null} element
     * @return a new list holding the same elements
     * @throws NullPointerException when one of the elements is {@code null}
     */
    private static List<String> copyNonNull(Iterable<String> items, String name) {
        List<String> copy = new ArrayList<>();
        for (String item : items) {
            copy.add(Objects.requireNonNull(item, name));
        }
        return copy;
    }

    /**
     * Reads a path from any root by its segments, which are taken as given.
     *
     * @param root the node to read: a map, a list, or anything else, which may be {@code null}
     * @param segments the checked path segments, at least one
     * @param fallback the value to return when the path is missing
     * @return the value, which may be {@code null}, or the fallback when the path is missing
     */
    static Object dataGet(Object root, List<String> segments, Object fallback) {
        Object found = collect(root, segments, 0);
        return found == MISSING ? fallback : found;
    }

    /**
     * Reads the path from a position: plain steps up to the next wildcard, then the fan-out.
     *
     * @param node the node to start from
     * @param segments the path segments
     * @param from the first segment to use, inclusive
     * @return the value, which may be {@code null}, or {@link #MISSING}
     */
    private static Object collect(Object node, List<String> segments, int from) {
        int position = from;
        while (position < segments.size()
                && !PathGrammar.WILDCARD.equals(segments.get(position))) {
            position++;
        }
        Object reached = walk(node, segments, from, position);
        if (reached == MISSING || position == segments.size()) {
            return reached;
        }
        return fanOut(reached, segments, position + 1);
    }

    /**
     * Reads the rest of the path from every entry of a node after a wildcard.
     *
     * <p>A node that is not a map or a list is {@link #MISSING}. Otherwise each element, in
     * order, gives the rest of the path read from it, or the element itself when the wildcard
     * was the last segment; a missing read, or an element that is not a node, gives {@code null}.
     * When the rest of the path holds another wildcard, the results that are lists are joined in
     * order and every other result is dropped.
     *
     * @param node the node the wildcard stands on
     * @param segments the path segments
     * @param from the first segment after the wildcard
     * @return a new read-only list of the collected values, or {@link #MISSING}
     */
    private static Object fanOut(Object node, List<String> segments, int from) {
        Collection<?> elements;
        if (node instanceof Map<?, ?> map) {
            elements = map.values();
        } else if (node instanceof List<?> list) {
            elements = list;
        } else {
            return MISSING;
        }
        List<Object> results = new ArrayList<>(elements.size());
        for (Object element : elements) {
            Object read = from == segments.size() ? element : collect(element, segments, from);
            results.add(read == MISSING ? null : read);
        }
        if (segments.subList(from, segments.size()).contains(PathGrammar.WILDCARD)) {
            return ListBridge.keeping(joinLists(results));
        }
        return ListBridge.keeping(results);
    }

    /**
     * Joins the results that are lists, in order, and drops every other result.
     *
     * @param results the per-element results
     * @return a new list of the elements of the list results
     */
    private static List<Object> joinLists(List<Object> results) {
        List<Object> joined = new ArrayList<>();
        for (Object result : results) {
            if (result instanceof List<?> list) {
                joined.addAll(list);
            }
        }
        return joined;
    }
}
