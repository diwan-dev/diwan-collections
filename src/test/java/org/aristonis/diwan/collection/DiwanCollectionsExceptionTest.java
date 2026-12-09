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
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;
import org.aristonis.diwan.contracts.error.DiwanException;
import org.aristonis.diwan.contracts.error.ErrorCode;
import org.junit.jupiter.api.Test;

class DiwanCollectionsExceptionTest {

    /** Builds a root exception through the package-private constructor. */
    private static DiwanCollectionsException padError() {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("size", 7);
        return new DiwanCollectionsException(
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
        assertTrue(new ItemNotFoundException() instanceof DiwanCollectionsException);
    }

    @Test
    void multipleItemsFoundIsInstanceOfRoot() {
        assertTrue(new MultipleItemsFoundException(2) instanceof DiwanCollectionsException);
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
    void rootHasNoPublicConstructor() {
        assertEquals(0, DiwanCollectionsException.class.getConstructors().length);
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
    void wrongContextKeySetIsRejected() {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("wrong", 7);

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new DiwanCollectionsException(
                                DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, "text", context));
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
        ItemNotFoundException original = new ItemNotFoundException();

        ItemNotFoundException copy = roundTrip(original);

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, copy.errorCode());
        assertEquals(original.context(), copy.context());
        assertEquals(original.getMessage(), copy.getMessage());
    }

    @Test
    void multipleItemsFoundSurvivesSerializationRoundTrip() throws Exception {
        MultipleItemsFoundException original = new MultipleItemsFoundException(3);

        MultipleItemsFoundException copy = roundTrip(original);

        assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, copy.errorCode());
        assertEquals(original.context(), copy.context());
        assertEquals(original.getMessage(), copy.getMessage());
        assertEquals(3, copy.getCount());
    }

    @Test
    void contractTypesResolveForConsumer() {
        ErrorCode code = DiwanCollectionsErrorCode.ITEM_NOT_FOUND;

        DiwanException error = new ItemNotFoundException();

        assertInstanceOf(DiwanCollectionsErrorCode.class, code);
        assertEquals(code, error.errorCode());
    }
}
