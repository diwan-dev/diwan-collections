// --- about start ---
// desc: Error codes of the collections package (namespace diwan.collections), each with its
//   kind and context keys.
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import org.aristonis.diwan.contracts.error.ErrorCode;
import org.aristonis.diwan.contracts.error.ErrorKind;

/**
 * The error codes of the collections package, in the {@code diwan.collections} namespace.
 *
 * <p>A full code reads {@code diwan.collections.RANGE_TOO_LARGE} and so on. A shipped code never
 * changes its name, kind or context keys.
 */
public enum DiwanCollectionsErrorCode implements ErrorCode {

    /**
     * A lookup that expects one item found none.
     *
     * <p>Kind {@link ErrorKind#DATA}; no context keys.
     */
    ITEM_NOT_FOUND(ErrorKind.DATA),

    /**
     * A lookup that expects exactly one item found more than one.
     *
     * <p>Kind {@link ErrorKind#DATA}; context key {@code count} holds the number of items found.
     */
    MULTIPLE_ITEMS_FOUND(ErrorKind.DATA, "count"),

    /**
     * A range whose size is too large to build.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context keys {@code from} and {@code to} hold the bounds.
     */
    RANGE_TOO_LARGE(ErrorKind.USAGE, "from", "to"),

    /**
     * A pad whose target size is too large to build.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code size} holds the requested size.
     */
    PAD_SIZE_TOO_LARGE(ErrorKind.USAGE, "size"),

    /**
     * A sort key callback in {@code sortedBy} that returned null for an item, or a null key met by
     * {@code sortKeys()} or {@code sortKeys(direction)}.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code index} holds the position of the item.
     * {@code sortKeys(Comparator)} leaves a null key to the comparator and never throws this
     * code.
     */
    NULL_SORT_KEY(ErrorKind.USAGE, "index"),

    /**
     * A flat-map callback that returned null for an item.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code index} holds the position of the item.
     */
    NULL_FLAT_MAP_RESULT(ErrorKind.USAGE, "index"),

    /**
     * A callback or hook that returned null where a value is required, such as the function of
     * {@code mapWithKeys} or the {@code newList} hook of {@code groupBy}.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context keys {@code member} and {@code argument} name the
     * method and the argument involved.
     */
    NULL_CALLBACK_RESULT(ErrorKind.USAGE, "member", "argument"),

    /**
     * A group count below one where at least one group is required.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code groups} holds the requested count.
     */
    GROUP_COUNT_TOO_SMALL(ErrorKind.USAGE, "groups"),

    /**
     * A step below one where at least one is required.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code step} holds the requested step.
     */
    STEP_TOO_SMALL(ErrorKind.USAGE, "step"),

    /**
     * A size or page size below one where at least one is required.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code size} holds the requested size.
     */
    SIZE_TOO_SMALL(ErrorKind.USAGE, "size"),

    /**
     * A total of long values whose exact sum does not fit a long.
     *
     * <p>Kind {@link ErrorKind#DATA}; no context keys.
     */
    SUM_OVERFLOW(ErrorKind.DATA),

    /**
     * A scale below zero where at least zero is required.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code scale} holds the requested scale.
     */
    SCALE_TOO_SMALL(ErrorKind.USAGE, "scale"),

    /**
     * A value at a path that is not an instance of the requested type.
     *
     * <p>Kind {@link ErrorKind#DATA}; context key {@code member} names the operation, {@code
     * expected} the name of the requested class and {@code actual} the name of the class found.
     */
    PATH_VALUE_TYPE_MISMATCH(ErrorKind.DATA, "member", "expected", "actual"),

    /**
     * An empty list of path segments where at least one is required.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code member} holds the name of the operation
     * that rejected the list.
     */
    EMPTY_PATH(ErrorKind.USAGE, "member"),

    /**
     * A string path that is empty or has an empty segment.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code member} names the operation and {@code
     * position} the index of the empty segment.
     */
    PATH_MALFORMED(ErrorKind.USAGE, "member", "position"),

    /**
     * A write that meets a value it cannot write into: a scalar, a stored null, a list index past
     * the end or a non-index segment on a list.
     *
     * <p>Kind {@link ErrorKind#DATA}; context key {@code member} names the operation, {@code
     * position} the index of the segment and {@code actual} the class name of the value met.
     */
    PATH_SET_CONFLICT(ErrorKind.DATA, "member", "position", "actual"),

    /**
     * A flattening or expansion that meets a map key that is null, not a String, empty or holds
     * a dot.
     *
     * <p>Kind {@link ErrorKind#DATA}; context key {@code member} names the operation and {@code
     * depth} the nesting depth of the key.
     */
    PATH_KEY_NOT_SEGMENT(ErrorKind.DATA, "member", "depth"),

    /**
     * A flattening that meets a map or list already on the branch it is flattening.
     *
     * <p>Kind {@link ErrorKind#DATA}; context key {@code member} names the operation and {@code
     * depth} the nesting depth where the cycle closed.
     */
    PATH_CYCLE(ErrorKind.DATA, "member", "depth"),

    /**
     * A source the chain owns that fails with a checked exception when it is closed.
     *
     * <p>Kind {@link ErrorKind#ENVIRONMENT}; no context keys. The checked exception is the cause.
     */
    SOURCE_CLOSE_FAILED(ErrorKind.ENVIRONMENT),

    /**
     * A {@code combine} call whose values list has a different size than the key list.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context keys {@code keyCount} and {@code valueCount} hold
     * the two sizes.
     */
    SIZE_MISMATCH(ErrorKind.USAGE, "keyCount", "valueCount"),

    /**
     * A {@code crossJoin} whose result would have more rows than a list can hold.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code sizes} holds the size of every input
     * list, this list first.
     */
    PRODUCT_TOO_LARGE(ErrorKind.USAGE, "sizes"),

    /**
     * A count below zero where at least zero is required.
     *
     * <p>Kind {@link ErrorKind#USAGE}; context key {@code count} holds the requested count.
     */
    COUNT_TOO_SMALL(ErrorKind.USAGE, "count");

    private static final String NAMESPACE = "diwan.collections";

    private final ErrorKind kind;
    private final Set<String> contextKeys;

    DiwanCollectionsErrorCode(ErrorKind kind, String... contextKeys) {
        this.kind = kind;
        this.contextKeys =
                Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(contextKeys)));
    }

    @Override
    public String namespace() {
        return NAMESPACE;
    }

    /**
     * Returns the constant name of this code.
     *
     * @return the constant name; never null
     */
    @Override
    public String caseName() {
        return name();
    }

    @Override
    public ErrorKind kind() {
        return kind;
    }

    @Override
    public Set<String> contextKeys() {
        return contextKeys;
    }
}
