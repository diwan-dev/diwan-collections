// --- about start ---
// desc: Tests the root exception: its parents, codes, context and serialization.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.aristonis.diwan.contracts.error.DiwanException;
import org.aristonis.diwan.contracts.error.ErrorCode;
import org.junit.jupiter.api.Test;

class DiwanCollectionsExceptionTest {

    /** Test-local subclass that reaches the protected constructor. */
    private static final class TestError extends DiwanCollectionsException {
        private static final long serialVersionUID = 1L;

        TestError(DiwanCollectionsErrorCode code, String message, Map<String, Object> context) {
            super(code, message, context);
        }
    }

    /** Builds an exception through the protected constructor. */
    private static DiwanCollectionsException padError() {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("size", 7);
        return new TestError(
                DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, "pad size 7 is too large", context);
    }

    @SuppressWarnings("unchecked")
    private static <E> E roundTrip(E value) throws IOException, ClassNotFoundException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(value);
        }
        try (ObjectInputStream in =
                new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (E) in.readObject();
        }
    }

    @Test
    void rootIsDiwanException() {
        assertTrue(padError() instanceof DiwanException);
    }

    @Test
    void rootIsRuntimeException() {
        assertTrue(padError() instanceof RuntimeException);
    }

    @Test
    void itemNotFoundIsInstanceOfRoot() {
        assertTrue(
                new DiwanCollectionsItemNotFoundException() instanceof DiwanCollectionsException);
    }

    @Test
    void multipleItemsFoundIsInstanceOfRoot() {
        assertTrue(
                new DiwanCollectionsMultipleItemsFoundException(2)
                        instanceof DiwanCollectionsException);
    }

    @Test
    void catchingDiwanExceptionCatchesFailedSoleOnEmptyList() {
        EnumerableList<String> empty = EnumerableList.empty();

        DiwanException caught = assertThrows(DiwanException.class, empty::sole);

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, caught.errorCode());
    }

    @Test
    void catchingDiwanExceptionCatchesRangeOverflow() {
        DiwanException caught =
                assertThrows(
                        DiwanException.class,
                        () -> EnumerableList.range(Integer.MIN_VALUE, Integer.MAX_VALUE));

        assertEquals(DiwanCollectionsErrorCode.RANGE_TOO_LARGE, caught.errorCode());
    }

    @Test
    void constructorIsNotPublic() {
        assertEquals(0, DiwanCollectionsException.class.getConstructors().length);
        Constructor<?>[] declared = DiwanCollectionsException.class.getDeclaredConstructors();
        for (Constructor<?> constructor : declared) {
            assertTrue(Modifier.isProtected(constructor.getModifiers()));
        }
    }

    @Test
    void constructorKeepsCodeMessageAndContext() {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("size", 7);

        DiwanCollectionsException error =
                new TestError(
                        DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, "pad size 7", context);

        assertEquals(DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, error.errorCode());
        assertEquals(Map.of("size", 7), error.context());
        assertTrue(error.getMessage().endsWith("pad size 7"), error.getMessage());
    }

    @Test
    void constructorRejectsNullArguments() {
        Map<String, Object> context = Map.of("size", 7);

        assertThrows(
                NullPointerException.class,
                () -> new TestError(null, "text", context));
        assertThrows(
                NullPointerException.class,
                () ->
                        new TestError(
                                DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, null, context));
        assertThrows(
                NullPointerException.class,
                () ->
                        new TestError(
                                DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, "text", null));
    }

    @Test
    void constructorRejectsWrongContextKeySet() {
        Map<String, Object> context = Map.of("wrong", 7);

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new TestError(
                                DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, "text", context));
    }

    @Test
    void baseIsAbstract() {
        assertTrue(Modifier.isAbstract(DiwanCollectionsException.class.getModifiers()));
    }

    @Test
    void noPublicStaticFactory() {
        long count =
                Arrays.stream(DiwanCollectionsException.class.getDeclaredMethods())
                        .filter(method -> Modifier.isPublic(method.getModifiers()))
                        .filter(method -> Modifier.isStatic(method.getModifiers()))
                        .filter(
                                method ->
                                        DiwanCollectionsException.class.isAssignableFrom(
                                                method.getReturnType()))
                        .count();

        assertEquals(0, count);
    }

    @Test
    void rootIsNotFinal() {
        assertFalse(Modifier.isFinal(DiwanCollectionsException.class.getModifiers()));
    }

    @Test
    void rootReportsCodeContextAndPrefixedMessage() {
        DiwanCollectionsException error = padError();

        assertEquals(DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, error.errorCode());
        assertEquals(Map.of("size", 7), error.context());
        assertTrue(
                error.getMessage().startsWith("diwan.collections.PAD_SIZE_TOO_LARGE: "),
                error.getMessage());
    }

    @Test
    void rootSurvivesSerializationRoundTrip() throws Exception {
        DiwanCollectionsException original = padError();

        DiwanCollectionsException copy = roundTrip(original);

        assertEquals(original.errorCode(), copy.errorCode());
        assertEquals(original.context(), copy.context());
        assertEquals(original.getMessage(), copy.getMessage());
    }

    @Test
    void itemNotFoundSurvivesSerializationRoundTrip() throws Exception {
        DiwanCollectionsItemNotFoundException original =
                new DiwanCollectionsItemNotFoundException();

        DiwanCollectionsItemNotFoundException copy = roundTrip(original);

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, copy.errorCode());
        assertEquals(original.context(), copy.context());
        assertEquals(original.getMessage(), copy.getMessage());
    }

    @Test
    void multipleItemsFoundSurvivesSerializationRoundTrip() throws Exception {
        DiwanCollectionsMultipleItemsFoundException original =
                new DiwanCollectionsMultipleItemsFoundException(3);

        DiwanCollectionsMultipleItemsFoundException copy = roundTrip(original);

        assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, copy.errorCode());
        assertEquals(original.context(), copy.context());
        assertEquals(original.getMessage(), copy.getMessage());
        assertEquals(3, copy.getCount());
    }

    @Test
    void contractTypesResolveForConsumer() {
        ErrorCode code = DiwanCollectionsErrorCode.ITEM_NOT_FOUND;

        DiwanException error = new DiwanCollectionsItemNotFoundException();

        assertInstanceOf(DiwanCollectionsErrorCode.class, code);
        assertEquals(code, error.errorCode());
    }
}
