// --- about start ---
// desc: Tests that the collections error codes match the shipped code file through the pin kit.
// --- about end ---
package org.aristonis.diwan.collection;

import org.aristonis.diwan.contracts.testing.error.ErrorCodePin;
import org.junit.jupiter.api.Test;

class ShippedCodesPinTest {

    @Test
    void enumMatchesTheShippedFile() {
        new ErrorCodePin(
                () -> ShippedCodesPinTest.class.getResourceAsStream("shipped-codes.txt"),
                "shipped-codes.txt",
                DiwanCollectionsErrorCode.class)
                .verifyAll();
    }
}
