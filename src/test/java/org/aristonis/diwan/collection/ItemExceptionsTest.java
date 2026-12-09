// --- about start ---
// desc: Tests ItemNotFoundException and MultipleItemsFoundException.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ItemExceptionsTest {

    @Test
    void itemNotFoundMessageIsFixedText() {
        ItemNotFoundException error = new ItemNotFoundException();

        assertEquals("diwan.collections.ITEM_NOT_FOUND: No item was found.", error.getMessage());
    }

    @Test
    void itemNotFoundIsRuntimeException() {
        ItemNotFoundException error = new ItemNotFoundException();

        assertTrue(error instanceof RuntimeException);
    }

    @Test
    void itemNotFoundIsCollectionsException() {
        ItemNotFoundException error = new ItemNotFoundException();

        assertTrue(error instanceof DiwanCollectionsException);
    }

    @Test
    void itemNotFoundCarriesItsErrorCode() {
        ItemNotFoundException error = new ItemNotFoundException();

        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, error.errorCode());
    }

    @Test
    void itemNotFoundHasEmptyContext() {
        ItemNotFoundException error = new ItemNotFoundException();

        assertTrue(error.context().isEmpty());
    }

    @Test
    void multipleItemsFoundReportsCountInMessageForThree() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(3);

        assertEquals(
                "diwan.collections.MULTIPLE_ITEMS_FOUND: 3 items were found.",
                error.getMessage());
    }

    @Test
    void multipleItemsFoundReturnsGivenCountForThree() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(3);

        assertEquals(3, error.getCount());
    }

    @Test
    void multipleItemsFoundIsRuntimeException() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(3);

        assertTrue(error instanceof RuntimeException);
    }

    @Test
    void multipleItemsFoundIsCollectionsException() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(3);

        assertTrue(error instanceof DiwanCollectionsException);
    }

    @Test
    void multipleItemsFoundReportsCountInMessageForTwo() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(2);

        assertEquals(
                "diwan.collections.MULTIPLE_ITEMS_FOUND: 2 items were found.",
                error.getMessage());
    }

    @Test
    void multipleItemsFoundCarriesItsErrorCode() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(3);

        assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, error.errorCode());
    }

    @Test
    void multipleItemsFoundContextHoldsTheCount() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(3);

        assertEquals(Map.of("count", 3), error.context());
    }

    @Test
    void multipleItemsFoundContextHoldsTheCountForTwo() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(2);

        assertEquals(Map.of("count", 2), error.context());
    }
}
