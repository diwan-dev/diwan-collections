// --- about start ---
// desc: Appends the JSON text of one Number; the JDK spells the digits, a non-finite value or an
//   unknown Number subclass is refused.
// outline: write
// --- about end ---
package org.aristonis.diwan.collection.json;

import java.math.BigDecimal;
import java.math.BigInteger;
import org.aristonis.diwan.contracts.support.DiwanContractsJsonEncodingException;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonNotFiniteException;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonUnsupportedTypeException;

/** Writes the text of a {@link Number} for {@link StrictJsonEncoder}. */
final class JsonNumberText {

    private JsonNumberText() {
    }

    /**
     * Appends the JSON text of a number.
     *
     * <p>Whole numbers and {@link BigDecimal} use {@code toString()}, so a huge exponent stays
     * short. A {@link Float} is spelled by {@link Float#toString(float)} and never widened.
     *
     * @param out the buffer to append to
     * @param n the number to write
     * @throws DiwanContractsJsonEncodingException if the number is NaN or infinite, or its class is
     *     not one of the supported number types
     */
    static void write(StringBuilder out, Number n) {
        if (n instanceof Byte || n instanceof Short || n instanceof Integer
                || n instanceof Long || n instanceof BigInteger || n instanceof BigDecimal) {
            out.append(n.toString());
        } else if (n instanceof Float) {
            float f = n.floatValue();
            if (Float.isNaN(f) || Float.isInfinite(f)) {
                throw new DiwanContractsJsonNotFiniteException();
            }
            out.append(Float.toString(f));
        } else if (n instanceof Double) {
            double d = n.doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                throw new DiwanContractsJsonNotFiniteException();
            }
            out.append(Double.toString(d));
        } else {
            throw new DiwanContractsJsonUnsupportedTypeException(n.getClass());
        }
    }
}
