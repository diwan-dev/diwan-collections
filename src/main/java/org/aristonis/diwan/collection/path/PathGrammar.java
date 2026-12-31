// --- about start ---
// desc: The dot-path grammar: the separator, the wildcard segment, the split into segments and
//     the canonical list index, with the member names that path errors report.
// outline: MEMBER_GET, MEMBER_GET_AS, MEMBER_HAS, MEMBER_FORGET, MEMBER_SET, MEMBER_DATA_GET,
//     MEMBER_DATA_SET, MEMBER_DATA_FILL, MEMBER_DATA_FORGET, MEMBER_DOT, MEMBER_UNDOT, SEPARATOR,
//     MAX_INDEX_DIGITS, RADIX, WILDCARD, split, index
// --- about end ---
package org.aristonis.diwan.collection.path;

import java.util.ArrayList;
import java.util.List;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathMalformedException;

/**
 * The grammar of a dot path.
 *
 * <p>A path is segments joined by dots. No segment may be empty, and a segment that reads a list
 * is a canonical non-negative index with no sign and no leading zero. The member names are the
 * ones a path error reports as the member that was called.
 */
final class PathGrammar {

    /** Member name {@code get}, reported in path errors. */
    static final String MEMBER_GET = "get";
    /** Member name {@code getAs}, reported in path errors. */
    static final String MEMBER_GET_AS = "getAs";
    /** Member name {@code has}, reported in path errors. */
    static final String MEMBER_HAS = "has";
    /** Member name {@code forget}, reported in path errors. */
    static final String MEMBER_FORGET = "forget";
    /** Member name {@code set}, reported in path errors. */
    static final String MEMBER_SET = "set";
    /** Member name {@code dataGet}, reported in path errors. */
    static final String MEMBER_DATA_GET = "dataGet";
    /** Member name {@code dataSet}, reported in path errors. */
    static final String MEMBER_DATA_SET = "dataSet";
    /** Member name {@code dataFill}, reported in path errors. */
    static final String MEMBER_DATA_FILL = "dataFill";
    /** Member name {@code dataForget}, reported in path errors. */
    static final String MEMBER_DATA_FORGET = "dataForget";
    /** Member name {@code dot}, reported in path errors. */
    static final String MEMBER_DOT = "dot";
    /** Member name {@code undot}, reported in path errors. */
    static final String MEMBER_UNDOT = "undot";

    static final char SEPARATOR = '.';
    private static final int MAX_INDEX_DIGITS = 10;
    private static final int RADIX = 10;
    static final String WILDCARD = "*";

    private PathGrammar() {
    }

    /**
     * Splits a path on every dot, with no trimming and no regular expression.
     *
     * @param path the dot path
     * @param member the name of the calling member, used in the error
     * @return a new list of the segments, at least one, none empty
     * @throws DiwanCollectionsPathMalformedException when the path is empty
     *     or has an empty segment, the position being the index of the first empty segment
     */
    static List<String> split(String path, String member) {
        List<String> segments = new ArrayList<>();
        int start = 0;
        int dot = path.indexOf(SEPARATOR);
        while (dot >= 0) {
            segments.add(path.substring(start, dot));
            start = dot + 1;
            dot = path.indexOf(SEPARATOR, start);
        }
        segments.add(path.substring(start));
        for (int i = 0; i < segments.size(); i++) {
            if (segments.get(i).isEmpty()) {
                throw new DiwanCollectionsPathMalformedException(member, i);
            }
        }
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
}
