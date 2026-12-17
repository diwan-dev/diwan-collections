// --- about start ---
// desc: Tests Arr.getAs: the typed Optional, the type-mismatch error, subclass matches,
//   the always-walk path rule, the primitive classes and that a stored value is never touched.
// outline: ArrGetAsTest
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class ArrGetAsTest {

    private static final String ERROR_PREFIX = "diwan.collections.PATH_VALUE_TYPE_MISMATCH: ";
    private static final String INTEGER_NAME = "java.lang.Integer";
    private static final String STRING_NAME = "java.lang.String";

    @Test
    void stringValueIsReturnedAsPresentOptional() {
        Map<String, Object> root = map("a", map("s", "text"));

        Optional<String> result = Arr.getAs(root, "a.s", String.class);

        assertEquals(Optional.of("text"), result);
    }

    @Test
    void integerValueIsReturnedAsPresentOptional() {
        Map<String, Object> root = map("a", map("i", 5));

        Optional<Integer> result = Arr.getAs(root, "a.i", Integer.class);

        assertEquals(Optional.of(5), result);
    }

    @Test
    void storedNullGivesEmptyOptional() {
        Map<String, Object> root = map("a", map("n", null));

        Optional<String> result = Arr.getAs(root, "a.n", String.class);

        assertFalse(result.isPresent());
    }

    @Test
    void missingPathGivesEmptyOptional() {
        Map<String, Object> root = map("a", map("s", "text"));

        Optional<String> result = Arr.getAs(root, "a.missing", String.class);

        assertFalse(result.isPresent());
    }

    @Test
    void pathThroughScalarGivesEmptyOptional() {
        Map<String, Object> root = map("a", map("i", 5));

        Optional<String> result = Arr.getAs(root, "a.i.deeper", String.class);

        assertFalse(result.isPresent());
    }

    @Test
    void wrongTypeThrowsMismatchWithCodeContextAndMessage() {
        Map<String, Object> root = map("a", map("i", 5));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.getAs(root, "a.i", String.class));

        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, error.errorCode());
        assertEquals(ERROR_PREFIX + "getAs value is " + INTEGER_NAME
                + ", expected " + STRING_NAME, error.getMessage());
        assertEquals(expectedContext(STRING_NAME, INTEGER_NAME), error.context());
    }

    @Test
    void integerReadAsLongFailsWithoutConversion() {
        Map<String, Object> root = map("a", map("i", 5));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.getAs(root, "a.i", Long.class));

        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, error.errorCode());
        assertEquals(expectedContext("java.lang.Long", INTEGER_NAME), error.context());
    }

    @Test
    void intClassOnIntegerGivesPresentOptional() {
        Map<String, Object> root = map("n", 5);

        Optional<Integer> result = Arr.getAs(root, "n", int.class);

        assertEquals(Optional.of(5), result);
    }

    @Test
    void longClassOnIntegerFails() {
        Map<String, Object> root = map("n", 5);

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.getAs(root, "n", long.class));

        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, error.errorCode());
        assertEquals(expectedContext("java.lang.Long", INTEGER_NAME), error.context());
    }

    @Test
    void longBoxClassOnIntegerFails() {
        Map<String, Object> root = map("n", 5);

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.getAs(root, "n", Long.class));

        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, error.errorCode());
    }

    @Test
    void nullTypeIsRejectedWithParameterNameType() {
        Map<String, Object> root = map("n", 5);

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> Arr.getAs(root, "n", null));

        assertEquals("type", error.getMessage());
    }

    @Test
    void booleanClassAcceptsBooleanAndRejectsString() {
        assertAcceptsAndRejects(boolean.class, Boolean.TRUE, "true", "java.lang.Boolean");
    }

    @Test
    void byteClassAcceptsByteAndRejectsInteger() {
        assertAcceptsAndRejects(byte.class, (byte) 1, 1, "java.lang.Byte");
    }

    @Test
    void shortClassAcceptsShortAndRejectsInteger() {
        assertAcceptsAndRejects(short.class, (short) 2, 2, "java.lang.Short");
    }

    @Test
    void intClassAcceptsIntegerAndRejectsLong() {
        assertAcceptsAndRejects(int.class, 3, 3L, INTEGER_NAME);
    }

    @Test
    void longClassAcceptsLongAndRejectsInteger() {
        assertAcceptsAndRejects(long.class, 4L, 4, "java.lang.Long");
    }

    @Test
    void floatClassAcceptsFloatAndRejectsDouble() {
        assertAcceptsAndRejects(float.class, 5f, 5d, "java.lang.Float");
    }

    @Test
    void doubleClassAcceptsDoubleAndRejectsFloat() {
        assertAcceptsAndRejects(double.class, 6d, 6f, "java.lang.Double");
    }

    @Test
    void charClassAcceptsCharacterAndRejectsString() {
        assertAcceptsAndRejects(char.class, 'c', "c", "java.lang.Character");
    }

    @Test
    void subclassValueIsAcceptedForItsSupertype() {
        Map<String, Object> root = map("n", 5, "l", new ArrayList<Object>(list("x")));

        Optional<Number> number = Arr.getAs(root, "n", Number.class);
        Optional<?> items = Arr.getAs(root, "l", List.class);

        assertEquals(Optional.of(5), number);
        assertEquals(Optional.of(list("x")), items);
    }

    @Test
    void objectClassMatchesAnyValue() {
        Map<String, Object> root = map("s", "text", "i", 5);

        Optional<Object> text = Arr.getAs(root, "s", Object.class);
        Optional<Object> number = Arr.getAs(root, "i", Object.class);

        assertEquals(Optional.of("text"), text);
        assertEquals(Optional.of(5), number);
    }

    @Test
    void dottedPathAlwaysWalksTheNestedBranch() {
        Map<String, Object> root = map("a.b", 1, "a", map("b", 2));

        Optional<Integer> result = Arr.getAs(root, "a.b", Integer.class);

        assertEquals(Optional.of(2), result);
    }

    @Test
    void dottedKeyAloneIsNotReachedByAPath() {
        Map<String, Object> root = map("a.b", 1);

        assertEquals(Optional.empty(), Arr.getAs(root, "a.b", Integer.class));
    }

    @Test
    void emptySegmentThrowsPathMalformedWithTheGetAsMember() {
        Map<String, Object> root = map("a", map("b", 1));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.getAs(root, "a.", Integer.class));

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertEquals(ErrorKind.USAGE, error.errorCode().kind());
        assertEquals("getAs", error.context().get("member"));
        assertEquals(1, error.context().get("position"));
        assertFalse(error.getMessage().contains("a."));
    }

    @Test
    void mismatchOnExplodingValueNeverCallsItsObjectMethods() {
        Map<String, Object> root = map("a", map("x", new PathFixtures.Exploding()));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.getAs(root, "a.x", String.class));

        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, error.errorCode());
        assertEquals(ERROR_PREFIX + "getAs value is "
                + PathFixtures.Exploding.class.getName() + ", expected " + STRING_NAME,
                error.getMessage());
    }

    @Test
    void mismatchErrorHoldsOnlyMemberAndClassNamesNeverTheValueOrPath() {
        String secret = "secret-value-123";
        Map<String, Object> root = map("a", map("v", secret));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.getAs(root, "a.v", Integer.class));

        assertFalse(error.getMessage().contains(secret));
        assertFalse(error.getMessage().contains("a.v"));
        assertEquals(3, error.context().size());
        for (Object contextValue : error.context().values()) {
            assertNotNull(contextValue);
            assertEquals(String.class, contextValue.getClass());
            assertFalse(((String) contextValue).contains(secret));
        }
        assertEquals(List.of("member", "expected", "actual"),
                List.copyOf(error.context().keySet()));
        assertEquals("getAs", error.context().get("member"));
    }

    private static Map<String, Object> expectedContext(String expected, String actual) {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("member", "getAs");
        context.put("expected", expected);
        context.put("actual", actual);
        return context;
    }

    /** Reads the matching box through the primitive class, then a rejected value through it. */
    private static <T> void assertAcceptsAndRejects(Class<T> primitive, Object accepted,
            Object rejected, String boxName) {
        Map<String, Object> accepts = map("v", accepted);
        Map<String, Object> rejects = map("v", rejected);

        Optional<T> result = Arr.getAs(accepts, "v", primitive);
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.getAs(rejects, "v", primitive));

        assertEquals(Optional.of(accepted), result);
        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, error.errorCode());
        assertEquals(boxName, error.context().get("expected"));
        assertEquals(rejected.getClass().getName(), error.context().get("actual"));
    }
}
