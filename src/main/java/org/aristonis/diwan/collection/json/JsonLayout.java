// --- about start ---
// desc: The whitespace of one JSON write, compact or pretty with two spaces per level; it
//     tracks its own indent level and writes no value text.
// outline: JsonLayout, openObject, openArray, beforeItem, afterKey, close
// --- about end ---
package org.aristonis.diwan.collection.json;

/**
 * Writes the whitespace and the brackets, commas and colons around the items of one JSON write.
 *
 * <p>Compact output has no whitespace. Pretty output indents two spaces per level, puts one
 * space after each colon, starts every item on its own line and puts a closing bracket on its
 * own line at the parent's indent; an empty object or array stays {@code {}} or {@code []}.
 * One instance serves one write call and is not thread-safe.
 */
final class JsonLayout {

    /** The spaces added for each nested level in pretty output. */
    private static final int INDENT_WIDTH = 2;

    private final boolean isPretty;
    private int level;

    /**
     * Creates a layout for one write call.
     *
     * @param isPretty {@code true} for indented output, {@code false} for compact output
     */
    JsonLayout(boolean isPretty) {
        this.isPretty = isPretty;
    }

    /**
     * Writes an opening brace and enters one level.
     *
     * @param out the text being written
     */
    void openObject(StringBuilder out) {
        open(out, '{');
    }

    /**
     * Writes an opening bracket and enters one level.
     *
     * @param out the text being written
     */
    void openArray(StringBuilder out) {
        open(out, '[');
    }

    /**
     * Writes the separator and line break that come before an item of the open level.
     *
     * @param out   the text being written
     * @param first {@code true} for the first item of the level, which has no comma
     */
    void beforeItem(StringBuilder out, boolean first) {
        if (!first) {
            out.append(',');
        }
        if (isPretty) {
            newLine(out);
        }
    }

    /**
     * Writes the colon after an object key, with one space after it in pretty output.
     *
     * @param out the text being written
     */
    void afterKey(StringBuilder out) {
        out.append(':');
        if (isPretty) {
            out.append(' ');
        }
    }

    /**
     * Leaves the open level and writes its closing bracket.
     *
     * @param out     the text being written
     * @param isEmpty {@code true} if the level held no item, so no line break is written
     * @param bracket the closing character, a closing brace for an object or a closing square
     *     bracket for an array
     */
    void close(StringBuilder out, boolean isEmpty, char bracket) {
        level--;
        if (isPretty && !isEmpty) {
            newLine(out);
        }
        out.append(bracket);
    }

    private void open(StringBuilder out, char bracket) {
        out.append(bracket);
        level++;
    }

    private void newLine(StringBuilder out) {
        out.append('\n');
        int spaces = level * INDENT_WIDTH;
        for (int i = 0; i < spaces; i++) {
            out.append(' ');
        }
    }
}
