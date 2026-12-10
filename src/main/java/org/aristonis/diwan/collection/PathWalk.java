// --- about start ---
// desc: Reads a nested map or list by path: the split, the step rule and the wildcard read.
// outline: split, index, step, indexKeyed, entriesOf, find, has, hasAll, readAs, boxed, walk,
//     checked, copyNonNull, dataGet
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Reads a nested map or list by a dot path, one step per segment. */
final class PathWalk {

    /** Tells a missing path from a stored {@code null}; never handed to a caller. */
    static final Object MISSING = new Object();

    static final char SEPARATOR = '.';
    private static final int MAX_INDEX_DIGITS = 10;
    private static final int RADIX = 10;
    static final String WILDCARD = "*";

    private PathWalk() {
    }

    /**
     * Splits a path on every dot and keeps the empty segments.
     *
     * @param path the dot path
     * @return a new list of the segments, at least one
     */
    static List<String> split(String path) {
        List<String> segments = new ArrayList<>();
        int start = 0;
        int dot = path.indexOf(SEPARATOR);
        while (dot >= 0) {
            segments.add(path.substring(start, dot));
            start = dot + 1;
            dot = path.indexOf(SEPARATOR, start);
        }
        segments.add(path.substring(start));
        return segments;
    }

    /**
     * Reads a segment as a canonical list index.
     *
     * @param segment the path segment
     * @return the index, or {@code -1} when the segment is not a canonical non-negative int
     */
    static int index(String segment) {
        int length = segment.length();
        if (length == 0 || length > MAX_INDEX_DIGITS) {
            return -1;
        }
        if (length > 1 && segment.charAt(0) == '0') {
            return -1;
        }
        long value = 0;
        for (int i = 0; i < length; i++) {
            char c = segment.charAt(i);
            if (c < '0' || c > '9') {
                return -1;
            }
            value = value * RADIX + (c - '0');
        }
        return value <= Integer.MAX_VALUE ? (int) value : -1;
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
            int i = index(segment);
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
     * Reads a path, taking the whole path as one literal key first.
     *
     * @param root the map to read
     * @param path the dot path, or a key that contains dots
     * @return the value, which may be {@code null}, or {@link #MISSING}
     */
    static Object find(Map<String, ?> root, String path) {
        Object whole = step(root, path);
        if (whole != MISSING || path.indexOf(SEPARATOR) < 0) {
            return whole;
        }
        return walk(root, split(path));
    }

    /**
     * Tells whether a path exists, a stored {@code null} counting as present.
     *
     * @param root the map to read
     * @param path the dot path, or a key that contains dots
     * @return {@code true} when the path exists, {@code false} when it is missing
     */
    static boolean has(Map<String, ?> root, String path) {
        return find(root, path) != MISSING;
    }

    /**
     * Tells whether every path exists, reading the Iterable once and checking each element first.
     *
     * @param root the map to read
     * @param paths the paths to check, read once into a copy before any path is checked
     * @return {@code true} when every path exists, {@code false} when the Iterable is empty or a
     *     path is missing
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
     * @param path the dot path, or a key that contains dots
     * @param type the requested class, which may be a primitive class
     * @return the value, or empty when the path is missing or holds {@code null}
     * @throws DiwanCollectionsException when the value is not an instance of the requested type
     */
    static <T> Optional<T> readAs(Map<String, ?> root, String path, Class<T> type) {
        Object found = find(root, path);
        if (found == MISSING || found == null) {
            return Optional.empty();
        }
        Class<T> wanted = boxed(type);
        if (wanted.isInstance(found)) {
            return Optional.of(wanted.cast(found));
        }
        throw CollectionErrors.pathValueTypeMismatch(path, wanted, found.getClass());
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
     * @throws DiwanCollectionsException when the list is empty
     */
    static List<String> checked(List<String> segments, String member) {
        Objects.requireNonNull(segments, "segments");
        List<String> copy = copyNonNull(segments, "segments");
        if (copy.isEmpty()) {
            throw CollectionErrors.emptyPath(member);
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
     * Reads a path from any root, never taking the whole path as one literal key.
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
        while (position < segments.size() && !WILDCARD.equals(segments.get(position))) {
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
     * was the last segment; a missing read, or an element that is not a node, gives {@code
     * null}. When the rest of the path holds another wildcard, the results that are lists are
     * joined in order and every other result is dropped.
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
        if (segments.subList(from, segments.size()).contains(WILDCARD)) {
            return CopiedEnumerableList.keeping(joinLists(results));
        }
        return CopiedEnumerableList.keeping(results);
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
