// --- about start ---
// desc: Tests DiwanCollectionsItemNotFoundException and
// DiwanCollectionsMultipleItemsFoundException.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.junit.jupiter.api.Test;

class ItemExceptionsTest {

    @Test
    void itemNotFoundMessageIsFixedText() {
        DiwanCollectionsItemNotFoundException error = new DiwanCollectionsItemNotFoundException();

        assertEquals("diwan.collections.ITEM_NOT_FOUND: No item was found.", error.getMessage());
    }

    @Test
    void itemNotFoundIsRuntimeException() {
        DiwanCollectionsItemNotFoundException error = new DiwanCollectionsItemNotFoundException();

        assertTrue(error instanceof RuntimeException);
    }

    @Test
    void itemNotFoundIsCollectionsException() {
        DiwanCollectionsItemNotFoundException error = new DiwanCollectionsItemNotFoundException();

        assertTrue(error instanceof DiwanCollectionsException);
    }

    @Test
    void itemNotFoundCarriesItsErrorCode() {
        DiwanCollectionsItemNotFoundException error = new DiwanCollectionsItemNotFoundException();

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, error.errorCode());
    }

    @Test
    void itemNotFoundHasEmptyContext() {
        DiwanCollectionsItemNotFoundException error = new DiwanCollectionsItemNotFoundException();

        assertTrue(error.context().isEmpty());
    }

    @Test
    void multipleItemsFoundReportsCountInMessageForThree() {
        DiwanCollectionsMultipleItemsFoundException error =
                new DiwanCollectionsMultipleItemsFoundException(3);

        assertEquals(
                "diwan.collections.MULTIPLE_ITEMS_FOUND: 3 items were found.",
                error.getMessage());
    }

    @Test
    void multipleItemsFoundReturnsGivenCountForThree() {
        DiwanCollectionsMultipleItemsFoundException error =
                new DiwanCollectionsMultipleItemsFoundException(3);

        assertEquals(3, error.getCount());
    }

    @Test
    void multipleItemsFoundIsRuntimeException() {
        DiwanCollectionsMultipleItemsFoundException error =
                new DiwanCollectionsMultipleItemsFoundException(3);

        assertTrue(error instanceof RuntimeException);
    }

    @Test
    void multipleItemsFoundIsCollectionsException() {
        DiwanCollectionsMultipleItemsFoundException error =
                new DiwanCollectionsMultipleItemsFoundException(3);

        assertTrue(error instanceof DiwanCollectionsException);
    }

    @Test
    void multipleItemsFoundReportsCountInMessageForTwo() {
        DiwanCollectionsMultipleItemsFoundException error =
                new DiwanCollectionsMultipleItemsFoundException(2);

        assertEquals(
                "diwan.collections.MULTIPLE_ITEMS_FOUND: 2 items were found.",
                error.getMessage());
    }

    @Test
    void multipleItemsFoundCarriesItsErrorCode() {
        DiwanCollectionsMultipleItemsFoundException error =
                new DiwanCollectionsMultipleItemsFoundException(3);

        assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, error.errorCode());
    }

    @Test
    void multipleItemsFoundContextHoldsTheCount() {
        DiwanCollectionsMultipleItemsFoundException error =
                new DiwanCollectionsMultipleItemsFoundException(3);

        assertEquals(Map.of("count", 3), error.context());
    }

    @Test
    void multipleItemsFoundContextHoldsTheCountForTwo() {
        DiwanCollectionsMultipleItemsFoundException error =
                new DiwanCollectionsMultipleItemsFoundException(2);

        assertEquals(Map.of("count", 2), error.context());
    }
}
