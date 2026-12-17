// --- about start ---
// desc: Writes one quoted JSON string, used for both values and map keys: escapes the quote, the
//     backslash and every char below 0x20, and rejects a lone or reversed surrogate.
// outline: write
// --- about end ---
package org.aristonis.diwan.collection.json;

import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonInvalidTextException;

/**
 * Writes one JSON string.
 *
 * <p>The quote, the backslash and every char below 0x20 are escaped. Slash, DEL, non-ASCII text
 * and the separators U+2028 and U+2029 are written raw, so the output is not HTML safe. Escapes
 * use lowercase hex digits from a fixed table, so the output never depends on the default locale.
 */
final class JsonStrings {

    private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();
    private static final char QUOTE = '"';
    private static final char BACKSLASH = '\\';
    private static final char FIRST_PRINTABLE = 0x20;
    private static final int NIBBLE_BITS = 4;
    private static final int NIBBLE_MASK = 0xf;

    private JsonStrings() {
    }

    /**
     * Appends {@code s} as a quoted JSON string.
     *
     * <p>A high surrogate must be followed by a low one; a lone high, a lone low or a reversed
     * pair fails. The error carries no part of the text, and {@code out} may hold a partial
     * string when it is thrown.
     *
     * @param out the builder the quoted string is appended to
     * @param s the text to write, a value or a map key
     * @throws DiwanContractsJsonInvalidTextException when {@code s} holds a lone or reversed
     *     surrogate
     */
    static void write(StringBuilder out, String s) {
        out.append(QUOTE);
        int length = s.length();
        int runStart = 0;
        for (int i = 0; i < length; i++) {
            char c = s.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (i + 1 >= length || !Character.isLowSurrogate(s.charAt(i + 1))) {
                    throw new DiwanContractsJsonInvalidTextException();
                }
                i++;
            } else if (Character.isLowSurrogate(c)) {
                throw new DiwanContractsJsonInvalidTextException();
            } else if (c < FIRST_PRINTABLE || c == QUOTE || c == BACKSLASH) {
                out.append(s, runStart, i);
                appendEscape(out, c);
                runStart = i + 1;
            }
        }
        out.append(s, runStart, length).append(QUOTE);
    }

    private static void appendEscape(StringBuilder out, char c) {
        out.append(BACKSLASH);
        switch (c) {
            case QUOTE:
            case BACKSLASH:
                out.append(c);
                break;
            case '\b':
                out.append('b');
                break;
            case '\t':
                out.append('t');
                break;
            case '\n':
                out.append('n');
                break;
            case '\f':
                out.append('f');
                break;
            case '\r':
                out.append('r');
                break;
            default:
                out.append("u00")
                        .append(HEX_DIGITS[(c >> NIBBLE_BITS) & NIBBLE_MASK])
                        .append(HEX_DIGITS[c & NIBBLE_MASK]);
        }
    }
}
