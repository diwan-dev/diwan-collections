// --- about start ---
// desc: Tests the SortDirection values.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SortDirectionTest {

    // values()

    @Test
    void valuesListsAscendingThenDescending() {
        SortDirection[] values = SortDirection.values();

        assertArrayEquals(new SortDirection[] {SortDirection.ASC, SortDirection.DESC}, values);
    }

    // valueOf(String)

    @Test
    void valueOfReturnsDescendingForItsName() {
        SortDirection direction = SortDirection.valueOf("DESC");

        assertEquals(SortDirection.DESC, direction);
    }
}
