// --- about start ---
// desc: The per-thread count of nested levels the strict JSON encoder has open, shared by every
//     encoder instance, checked against a limit on each entry.
// outline: enter, leave, isIdle
// --- about end ---
package org.aristonis.diwan.collection.json;

import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonTooDeepException;

/**
 * Counts the nested map, list and {@code Arrayable} levels one thread has open while encoding.
 *
 * <p>The count is static and per thread, so one encoder instance can serve many threads and a
 * collection that holds itself ends in {@code JSON_TOO_DEEP} instead of a stack overflow. The
 * thread-local entry is removed when the outermost level ends, so an idle thread holds nothing.
 */
final class JsonDepth {

    /** The count of open levels of the current thread, held as the only cell of the array. */
    private static final ThreadLocal<int[]> LEVELS = new ThreadLocal<>();

    /** The cell of the array that holds the count. */
    private static final int COUNT = 0;

    /** The size of the array a thread holds. */
    private static final int CELLS = 1;

    private JsonDepth() {
    }

    /**
     * Opens one more level on the current thread.
     *
     * <p>When the new depth would pass the limit the count stays as it was and the error is
     * thrown, so the caller does not call {@link #leave()} for that level.
     *
     * @param limit the deepest level allowed; {@code limit} levels pass, one more fails
     * @throws DiwanContractsJsonTooDeepException if the new depth exceeds {@code limit}
     */
    static void enter(int limit) {
        int[] levels = LEVELS.get();
        int depth = (levels == null ? 0 : levels[COUNT]) + 1;
        if (depth > limit) {
            if (levels == null) {
                LEVELS.remove();
            }
            throw new DiwanContractsJsonTooDeepException(limit, depth);
        }
        if (levels == null) {
            levels = new int[CELLS];
            LEVELS.set(levels);
        }
        levels[COUNT] = depth;
    }

    /**
     * Closes the level the last successful {@link #enter(int)} opened on the current thread.
     *
     * <p>When the count returns to zero the thread-local entry is removed. A call on a thread that
     * holds no count does nothing, so callers pair each successful {@link #enter(int)} with one
     * call to this method in a finally block.
     */
    static void leave() {
        int[] levels = LEVELS.get();
        if (levels == null) {
            return;
        }
        levels[COUNT]--;
        if (levels[COUNT] <= 0) {
            LEVELS.remove();
        }
    }

    /**
     * Tells whether the current thread holds no count.
     *
     * @return {@code true} if no level is open on this thread
     */
    static boolean isIdle() {
        return LEVELS.get() == null;
    }
}
