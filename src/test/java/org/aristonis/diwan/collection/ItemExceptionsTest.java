package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ItemExceptionsTest {

    @Test
    void itemNotFoundMessageIsFixedText() {
        ItemNotFoundException error = new ItemNotFoundException();

        assertEquals("No item was found.", error.getMessage());
    }

    @Test
    void itemNotFoundIsRuntimeException() {
        ItemNotFoundException error = new ItemNotFoundException();

        assertTrue(error instanceof RuntimeException);
    }

    @Test
    void multipleItemsFoundReportsCountInMessageForThree() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(3);

        assertEquals("3 items were found.", error.getMessage());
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
    void multipleItemsFoundReportsCountInMessageForTwo() {
        MultipleItemsFoundException error = new MultipleItemsFoundException(2);

        assertEquals("2 items were found.", error.getMessage());
    }
}
