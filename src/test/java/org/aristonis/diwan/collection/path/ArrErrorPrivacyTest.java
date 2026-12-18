// --- about start ---
// desc: Tests that no Arr error carries the text of a path, a key or a stored value in its
//   message, its context or its string form.
// outline: one test per path error code, dataFill and dataForget errors, assertNoLeak
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class ArrErrorPrivacyTest {

    private static final String SECRET = "secret";
    private static final String SECRET_VALUE = "secret-value";

    @Test
    void malformedPathErrorHoldsNoPathText() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.get(map(SECRET, SECRET_VALUE), "secret..x", null));

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void setConflictErrorHoldsNoKeyAndNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.set(map(SECRET, SECRET_VALUE), "secret.x", 1));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void keyNotSegmentErrorHoldsNoKeyAndNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.dot(map("secret.key", SECRET_VALUE)));

        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void cycleErrorHoldsNoKey() {
        Map<String, Object> cyclic = new LinkedHashMap<>();
        cyclic.put(SECRET, cyclic);

        DiwanCollectionsException error = thrownBy(() -> Arr.dot(cyclic));

        assertEquals(DiwanCollectionsErrorCode.PATH_CYCLE, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void valueTypeMismatchErrorHoldsNoPathAndNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.getAs(map(SECRET, SECRET_VALUE), SECRET, Integer.class));

        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void dataSetConflictErrorHoldsNoKeyAndNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.dataSet(map(SECRET, SECRET_VALUE), "secret.x", 1));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void undotConflictErrorHoldsNoKeyAndNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.undot(map(SECRET, SECRET_VALUE, "secret.x", 1)));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void emptyPathErrorHoldsNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.dataGet(map(SECRET, SECRET_VALUE), List.of(), null));

        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void listGapConflictErrorHoldsNoKeyAndNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.set(map(SECRET, list(SECRET_VALUE)), "secret.5", 1));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void dataFillConflictErrorHoldsNoKeyAndNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.dataFill(map(SECRET, SECRET_VALUE), "secret.x", 1));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void dataFillMalformedPathErrorHoldsNoPathText() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.dataFill(map(SECRET, SECRET_VALUE), "secret..x", 1));

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void dataFillEmptyPathErrorHoldsNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.dataFill(map(SECRET, SECRET_VALUE), List.of(), 1));

        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void dataForgetMalformedPathErrorHoldsNoPathText() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.dataForget(map(SECRET, SECRET_VALUE), "secret..x"));

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertNoLeak(error);
    }

    @Test
    void dataForgetEmptyPathErrorHoldsNoStoredValue() {
        DiwanCollectionsException error = thrownBy(
                () -> Arr.dataForget(map(SECRET, SECRET_VALUE), List.of()));

        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, error.errorCode());
        assertNoLeak(error);
    }

    private static DiwanCollectionsException thrownBy(Executable call) {
        return assertThrows(DiwanCollectionsException.class, call);
    }

    private static void assertNoLeak(DiwanCollectionsException error) {
        assertClean(error.getMessage());
        assertClean(error.toString());
        for (Object value : error.context().values()) {
            assertClean(String.valueOf(value));
        }
        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        assertClean(trace.toString());
        assertNull(error.getCause());
        assertTrue(error.getSuppressed().length == 0);
    }

    private static void assertClean(String text) {
        assertFalse(text.contains(SECRET), "text leaks the path, key or value");
    }
}
