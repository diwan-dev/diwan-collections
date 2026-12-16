// --- about start ---
// desc: Builds the usage and data errors the list and path helpers throw, so each code,
//   message text and context key set lives in one place.
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds the usage errors that the list helpers throw, so each code, message text and context
 * key set lives in one place.
 *
 * <p>Context values are numbers or names, never an element of a list.
 */
final class CollectionErrors {

    private CollectionErrors() {
    }

    /**
     * Builds the error for a range that holds more values than a list can contain.
     *
     * @param from the first value of the range
     * @param to the last value of the range
     * @return the error carrying {@code RANGE_TOO_LARGE}
     */
    static DiwanCollectionsException rangeTooLarge(int from, int to) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.RANGE_TOO_LARGE,
                "Range from " + from + " to " + to + " has more than " + Integer.MAX_VALUE
                        + " values.",
                context("from", from, "to", to));
    }

    /**
     * Builds the error for a pad size that no list can reach.
     *
     * @param size the requested size
     * @return the error carrying {@code PAD_SIZE_TOO_LARGE}
     */
    static DiwanCollectionsException padSizeTooLarge(int size) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE,
                "pad size " + size + " is too large",
                context("size", size));
    }

    /**
     * Builds the error for a sort key function that returned null.
     *
     * @param member the operation that read the key, for example {@code sortBy}
     * @param index the position of the element whose key was null
     * @return the error carrying {@code NULL_SORT_KEY}
     */
    static DiwanCollectionsException nullSortKey(String member, int index) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.NULL_SORT_KEY,
                member + " key is null at index " + index,
                context("index", index));
    }

    /**
     * Builds the error for a flatMap function that returned null.
     *
     * @param index the position of the element whose result was null
     * @return the error carrying {@code NULL_FLAT_MAP_RESULT}
     */
    static DiwanCollectionsException nullFlatMapResult(int index) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.NULL_FLAT_MAP_RESULT,
                "flatMap result is null at index " + index,
                context("index", index));
    }

    /**
     * Builds the error for a callback or hook that returned null.
     *
     * @param member the name of the operation that called it
     * @param argument the name of the callback argument
     * @return the error carrying {@code NULL_CALLBACK_RESULT}
     */
    static DiwanCollectionsException nullCallbackResult(String member, String argument) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT,
                member + " " + argument + " returned null",
                context("member", member, "argument", argument));
    }

    /**
     * Builds the error for a group count below one.
     *
     * @param member the name of the operation that rejected the count
     * @param groups the requested group count
     * @return the error carrying {@code GROUP_COUNT_TOO_SMALL}
     */
    static DiwanCollectionsException groupCountTooSmall(String member, int groups) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL,
                member + " groups must be at least 1: " + groups,
                context("groups", groups));
    }

    /**
     * Builds the error for a step below one.
     *
     * @param member the name of the operation that rejected the step
     * @param step the requested step
     * @return the error carrying {@code STEP_TOO_SMALL}
     */
    static DiwanCollectionsException stepTooSmall(String member, int step) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.STEP_TOO_SMALL,
                member + " step must be at least 1: " + step,
                context("step", step));
    }

    /**
     * Builds the error for a size below one.
     *
     * @param member the name of the operation that rejected the size
     * @param argument the name of the size argument
     * @param size the requested size
     * @return the error carrying {@code SIZE_TOO_SMALL}
     */
    static DiwanCollectionsException sizeTooSmall(String member, String argument, int size) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.SIZE_TOO_SMALL,
                member + " " + argument + " must be at least 1: " + size,
                context("size", size));
    }

    /**
     * Builds the error for a sum that overflows a long.
     *
     * @return the error carrying {@code SUM_OVERFLOW}
     */
    static DiwanCollectionsException sumOverflow() {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.SUM_OVERFLOW,
                "sum overflows a long",
                context());
    }

    /**
     * Builds the error for a scale below zero.
     *
     * @param member the name of the operation that rejected the scale
     * @param scale the requested scale
     * @return the error carrying {@code SCALE_TOO_SMALL}
     */
    static DiwanCollectionsException scaleTooSmall(String member, int scale) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.SCALE_TOO_SMALL,
                member + " scale must be at least 0: " + scale,
                context("scale", scale));
    }

    /**
     * Builds the error for a value at a path whose type does not match the requested type.
     *
     * @param expected the requested type
     * @param actual the type of the value found at the path
     * @return the error carrying {@code PATH_VALUE_TYPE_MISMATCH}
     */
    static DiwanCollectionsException pathValueTypeMismatch(Class<?> expected, Class<?> actual) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH,
                PathGrammar.MEMBER_GET_AS + " value is " + actual.getName()
                        + ", expected " + expected.getName(),
                context("member", PathGrammar.MEMBER_GET_AS, "expected", expected.getName(),
                        "actual", actual.getName()));
    }

    /**
     * Builds the error for a path with an empty segment.
     *
     * @param member the name of the operation that rejected the path
     * @return the error carrying {@code EMPTY_PATH}
     */
    static DiwanCollectionsException emptyPath(String member) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.EMPTY_PATH,
                member + " segments must not be empty",
                context("member", member));
    }

    /**
     * Builds the error for a string path that is empty or has an empty segment.
     *
     * @param member the name of the operation that rejected the path
     * @param position the index of the empty segment
     * @return the error carrying {@code PATH_MALFORMED}
     */
    static DiwanCollectionsException pathMalformed(String member, int position) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.PATH_MALFORMED,
                member + " path has an empty segment at position " + position,
                context("member", member, "position", position));
    }

    /**
     * Builds the error for a write that meets a value it cannot write into.
     *
     * @param member the name of the operation that wrote
     * @param position the index of the segment being written
     * @param value the value met, or null for a stored null; only its class name is kept
     * @return the error carrying {@code PATH_SET_CONFLICT}
     */
    static DiwanCollectionsException pathSetConflict(String member, int position, Object value) {
        String actual = value == null ? "null" : value.getClass().getName();
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.PATH_SET_CONFLICT,
                member + " cannot write segment " + position + " into a value of type " + actual,
                context("member", member, "position", position, "actual", actual));
    }

    /**
     * Builds the error for a map key that is empty or holds a dot.
     *
     * @param member the name of the operation that flattened
     * @param depth the nesting depth of the key
     * @return the error carrying {@code PATH_KEY_NOT_SEGMENT}
     */
    static DiwanCollectionsException pathKeyNotSegment(String member, int depth) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT,
                member + " met a key that is empty or holds a dot at depth " + depth,
                context("member", member, "depth", depth));
    }

    /**
     * Builds the error for a map or list that is already on the branch being flattened.
     *
     * @param member the name of the operation that flattened
     * @param depth the nesting depth where the cycle closed
     * @return the error carrying {@code PATH_CYCLE}
     */
    static DiwanCollectionsException pathCycle(String member, int depth) {
        return new DiwanCollectionsException(
                DiwanCollectionsErrorCode.PATH_CYCLE,
                member + " met a cycle at depth " + depth,
                context("member", member, "depth", depth));
    }

    /**
     * Builds an insertion-ordered context map from alternating keys and values.
     *
     * @param pairs the keys and values in turn, each key a {@code String}
     * @return the context map
     */
    private static Map<String, Object> context(Object... pairs) {
        Map<String, Object> context = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            context.put((String) pairs[i], pairs[i + 1]);
        }
        return context;
    }
}
