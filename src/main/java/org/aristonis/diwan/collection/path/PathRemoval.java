// --- about start ---
// desc: Removes a value at a path from a copy of a nested map or list, with the wildcard, and
//     never throws on structure: a path that leads nowhere removes nothing.
// outline: dataForget, removeIn, removeEvery
// --- about end ---
package org.aristonis.diwan.collection.path;

import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.path.PathWriting.Draft;

/**
 * Removes the value a path names from a copy of a nested map or list. The path is read first and
 * only the nodes on a path that removes something are copied; every other branch stays the
 * caller's own object.
 *
 * <p>A path that leads nowhere removes nothing and is not an error: a missing key, a scalar or a
 * stored {@code null} in the way, a list index that is not canonical or past the end. A
 * {@code *} followed by more segments applies the rest of the path to every entry; a trailing
 * {@code *} removes nothing.
 */
final class PathRemoval {

    private PathRemoval() {
    }

    /**
     * Removes the value at a path of a copy of a root node.
     *
     * @param root the map or list to copy, left unchanged, or anything else
     * @param segments the path segments, at least one
     * @return a new read-only map or list without the value, the result of
     *     {@link PathWriting#unchanged(Object)} when nothing was removed, or the root itself when
     *     it is neither a map nor a list
     */
    static Object dataForget(Object root, List<String> segments) {
        if (!PathWalk.isContainer(root)) {
            return root;
        }
        Draft removed = removeIn(root, segments, 0);
        return removed == null ? PathWriting.unchanged(root) : PathWriting.nodeOf(removed);
    }

    /**
     * Removes the path from one node.
     *
     * @param node a map or a list of the caller
     * @param segments the path segments
     * @param position the index of the segment to apply to the node
     * @return the draft of the node when something below it was removed, otherwise {@code null}
     */
    private static Draft removeIn(Object node, List<String> segments, int position) {
        String segment = segments.get(position);
        boolean isLast = position == segments.size() - 1;
        if (PathGrammar.WILDCARD.equals(segment)) {
            return isLast ? null : removeEvery(node, segments, position);
        }
        Object child = PathWalk.step(node, segment);
        if (child == PathWalk.MISSING) {
            return null;
        }
        if (isLast) {
            Draft draft = PathWriting.draftOf(node);
            PathWriting.removeEntry(draft, segment);
            return draft;
        }
        if (!PathWalk.isContainer(child)) {
            return null;
        }
        Draft childDraft = removeIn(child, segments, position + 1);
        if (childDraft == null) {
            return null;
        }
        Draft draft = PathWriting.draftOf(node);
        draft.entries.put(segment, childDraft);
        return draft;
    }

    private static Draft removeEvery(Object node, List<String> segments, int position) {
        Draft draft = null;
        for (Map.Entry<?, ?> entry : PathWalk.entriesOf(node).entrySet()) {
            if (!PathWalk.isContainer(entry.getValue())) {
                continue;
            }
            Draft childDraft = removeIn(entry.getValue(), segments, position + 1);
            if (childDraft == null) {
                continue;
            }
            if (draft == null) {
                draft = PathWriting.draftOf(node);
            }
            draft.entries.put(entry.getKey(), childDraft);
        }
        return draft;
    }
}
