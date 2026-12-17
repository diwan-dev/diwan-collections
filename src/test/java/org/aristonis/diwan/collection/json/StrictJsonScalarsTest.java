// --- about start ---
// desc: Tests the scalar spelling of StrictJsonEncoder: null, string, boolean, numbers (extreme
//   BigDecimal scales included), and the refusal of non-finite and unsupported numbers.
// --- about end ---
package org.aristonis.diwan.collection.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.contracts.error.DiwanContractsErrorCode;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonNotFiniteException;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonUnsupportedTypeException;
import org.junit.jupiter.api.Test;

class StrictJsonScalarsTest {

    private static final int MAX_TEXT_LENGTH = 20;

    private final StrictJsonEncoder encoder = new StrictJsonEncoder();

    @Test
    void simpleScalarsKeepTheirPlainText() {
        assertEquals("null", encoder.encode(null));
        assertEquals("\"a\"", encoder.encode("a"));
        assertEquals("true", encoder.encode(true));
        assertEquals("1", encoder.encode((byte) 1));
        assertEquals("2", encoder.encode((short) 2));
        assertEquals("3", encoder.encode(3));
        assertEquals("9223372036854775807", encoder.encode(Long.MAX_VALUE));
        BigInteger big = BigInteger.valueOf(2).pow(53).add(BigInteger.ONE);
        assertEquals("9007199254740993", encoder.encode(big));
    }

    @Test
    void bigDecimalUsesToString() {
        assertEquals("1E+3", encoder.encode(new BigDecimal("1E+3")));
    }

    @Test
    void bigDecimalWithHugeExponentReturnsAtOnce() {
        assertEquals("1E+999999999", encoder.encode(new BigDecimal("1E+999999999")));
    }

    @Test
    void bigDecimalExtremeScalesWriteShortTextThatParsesBack() {
        for (String literal : new String[] {"1E+999999999", "1E-999999999"}) {
            BigDecimal original = new BigDecimal(literal);

            assertShortAndExact(encoder.encode(original), original);
            assertShortAndExact(encoder.encodePretty(original), original);
            String inList = encoder.encode(Collections.singletonList(original));
            assertShortAndExact(inList.substring(1, inList.length() - 1), original);
            String pretty = encoder.encodePretty(Collections.singletonList(original));
            assertShortAndExact(pretty.replaceAll("[\\[\\]\\s]", ""), original);
        }
    }

    @Test
    void floatIsNotWidenedToDouble() {
        assertEquals("0.1", encoder.encode(0.1f));
        assertEquals(Float.toString(1.1f), encoder.encode(1.1f));
        assertEquals(Float.toString(3.4028235E38f), encoder.encode(Float.MAX_VALUE));
    }

    @Test
    void doubleUsesTheJdkSpelling() {
        assertEquals("-0.0", encoder.encode(-0.0));
        assertEquals("1.5", encoder.encode(1.5d));
        assertEquals(Double.toString(0.1 + 0.2), encoder.encode(0.1 + 0.2));
        assertEquals(Double.toString(1.0E-10), encoder.encode(1.0E-10));
        assertEquals(Double.toString(Double.MAX_VALUE), encoder.encode(Double.MAX_VALUE));
    }

    @Test
    void nonFiniteDoublesFailAsTopValue() {
        assertNotFinite(Double.NaN);
        assertNotFinite(Double.POSITIVE_INFINITY);
        assertNotFinite(Double.NEGATIVE_INFINITY);
    }

    @Test
    void nonFiniteFloatsFailAsTopValue() {
        assertNotFinite(Float.NaN);
        assertNotFinite(Float.POSITIVE_INFINITY);
        assertNotFinite(Float.NEGATIVE_INFINITY);
    }

    @Test
    void nonFiniteNumbersFailAsListElement() {
        assertNotFinite(Collections.singletonList(Double.NaN));
        assertNotFinite(Collections.singletonList(Double.POSITIVE_INFINITY));
        assertNotFinite(Collections.singletonList(Double.NEGATIVE_INFINITY));
        assertNotFinite(Collections.singletonList(Float.NaN));
        assertNotFinite(Collections.singletonList(Float.POSITIVE_INFINITY));
    }

    @Test
    void unsupportedNumberClassFailsWithItsName() {
        Object value = new AtomicInteger(1);
        DiwanContractsJsonUnsupportedTypeException e =
                assertThrows(DiwanContractsJsonUnsupportedTypeException.class,
                        () -> encoder.encode(value));

        assertEquals(DiwanContractsErrorCode.JSON_UNSUPPORTED_TYPE, e.errorCode());
        assertTrue(e.getMessage().contains(AtomicInteger.class.getName()));
    }

    private static void assertShortAndExact(String text, BigDecimal original) {
        assertTrue(text.length() < MAX_TEXT_LENGTH, "text too long: " + text.length());
        assertEquals(0, new BigDecimal(text).compareTo(original));
    }

    private void assertNotFinite(Object value) {
        DiwanContractsJsonNotFiniteException e =
                assertThrows(DiwanContractsJsonNotFiniteException.class,
                        () -> encoder.encode(value));

        assertEquals(DiwanContractsErrorCode.JSON_NOT_FINITE, e.errorCode());
        assertFalse(e.getMessage().contains("Infinity"));
    }
}
