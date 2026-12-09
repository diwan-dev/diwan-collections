// --- about start ---
// desc: Tests that error messages start with their code and never show element values.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.aristonis.diwan.contracts.error.DiwanException;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class DiwanCollectionsErrorMessageTest {

    private static final String SECRET = "SECRET-1";

    private static EnumerableList<String> secrets() {
        return EnumerableList.of(Arrays.asList(SECRET, "SECRET-2"));
    }

    private static DiwanCollectionsException thrownBy(Supplier<?> call) {
        return assertThrows(DiwanCollectionsException.class, call::get);
    }

    private static void assertPrefixed(DiwanCollectionsException error, String code) {
        assertTrue(error.getMessage().startsWith("diwan.collections." + code + ": "),
                error.getMessage());
    }

    private static void assertNoSecret(DiwanCollectionsException error) {
        assertFalse(error.getMessage().contains("SECRET"), error.getMessage());
        for (Object value : error.context().values()) {
            assertFalse(String.valueOf(value).contains("SECRET"), String.valueOf(value));
        }
    }

    private static void assertTooSmall(DiwanCollectionsException error,
            DiwanCollectionsErrorCode code, String key, int value, String message) {
        assertEquals(message, error.getMessage());
        assertEquals(code, error.errorCode());
        assertEquals(ErrorKind.USAGE, code.kind());
        assertEquals(1, error.context().size());
        assertEquals(value, error.context().get(key));
        assertNoSecret(error);
    }

    @Test
    void itemNotFoundMessageStartsWithCode() {
        EnumerableList<String> list = EnumerableList.empty();

        DiwanCollectionsException error = thrownBy(list::firstOrFail);

        assertPrefixed(error, "ITEM_NOT_FOUND");
    }

    @Test
    void multipleItemsFoundMessageStartsWithCodeAndHidesElements() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(list::sole);

        assertPrefixed(error, "MULTIPLE_ITEMS_FOUND");
        assertNoSecret(error);
    }

    @Test
    void soleWithTestMessageHidesElements() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.sole(item -> true));

        assertPrefixed(error, "MULTIPLE_ITEMS_FOUND");
        assertNoSecret(error);
    }

    @Test
    void rangeTooLargeMessageStartsWithCode() {
        DiwanCollectionsException error =
                thrownBy(() -> EnumerableList.range(Integer.MIN_VALUE, Integer.MAX_VALUE));

        assertPrefixed(error, "RANGE_TOO_LARGE");
        assertEquals(Integer.MIN_VALUE, error.context().get("from"));
        assertEquals(Integer.MAX_VALUE, error.context().get("to"));
    }

    @Test
    void padSizeTooLargeMessageStartsWithCode() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.pad(Integer.MAX_VALUE, "x"));

        assertPrefixed(error, "PAD_SIZE_TOO_LARGE");
        assertNoSecret(error);
        assertEquals(Integer.MAX_VALUE, error.context().get("size"));
    }

    @Test
    void nullSortKeyMessageStartsWithCodeAndHidesElements() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.sortBy(item -> (String) null));

        assertPrefixed(error, "NULL_SORT_KEY");
        assertNoSecret(error);
        assertEquals(0, error.context().get("index"));
    }

    @Test
    void nullFlatMapResultMessageStartsWithCodeAndHidesElements() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error =
                thrownBy(() -> list.flatMap(item -> (List<String>) null));

        assertPrefixed(error, "NULL_FLAT_MAP_RESULT");
        assertNoSecret(error);
        assertEquals(0, error.context().get("index"));
    }

    @Test
    void nullCallbackResultMessageStartsWithCodeAndHidesElements() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.applyWhen(true, items -> null));

        assertPrefixed(error, "NULL_CALLBACK_RESULT");
        assertNoSecret(error);
        Map<String, Object> context = error.context();
        assertEquals("applyWhen", context.get("member"));
    }

    @Test
    void collectionsErrorsAreDiwanExceptions() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(list::sole);

        assertTrue(error instanceof DiwanException);
    }

    @Test
    void readOnlyMutatorsThrowUnsupportedOperation() {
        EnumerableList<String> list = secrets();

        assertThrows(UnsupportedOperationException.class, () -> list.add("x"));
        assertThrows(UnsupportedOperationException.class, () -> list.remove(0));
        assertThrows(UnsupportedOperationException.class, list::clear);
        assertThrows(UnsupportedOperationException.class, () -> list.set(0, "x"));
        assertThrows(UnsupportedOperationException.class, () -> list.sort(null));
    }

    @Test
    void readOnlyErrorIsNotADiwanException() {
        EnumerableList<String> list = secrets();

        RuntimeException error =
                assertThrows(UnsupportedOperationException.class, () -> list.add("x"));

        assertFalse(error instanceof DiwanException);
    }

    @Test
    void getOutOfRangeThrowsIndexOutOfBounds() {
        EnumerableList<String> list = secrets();

        RuntimeException error = assertThrows(IndexOutOfBoundsException.class, () -> list.get(5));

        assertFalse(error instanceof DiwanException);
    }

    @Test
    void subListOutOfRangeThrowsIndexOutOfBounds() {
        EnumerableList<String> list = secrets();

        RuntimeException error =
                assertThrows(IndexOutOfBoundsException.class, () -> list.subList(0, 9));

        assertFalse(error instanceof DiwanException);
    }

    @Test
    void nullFilterThrowsNullPointerWithParameterName() {
        EnumerableList<String> list = secrets();

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> list.filter(null));

        assertEquals("test", error.getMessage());
        assertFalse(DiwanException.class.isInstance(error));
    }

    @Test
    void splitZeroGroupsReportsGroupCountTooSmall() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.split(0));

        assertTooSmall(error, DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL, "groups", 0,
                "diwan.collections.GROUP_COUNT_TOO_SMALL: split groups must be at least 1: 0");
    }

    @Test
    void splitInNegativeGroupsReportsGroupCountTooSmall() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.splitIn(-1));

        assertTooSmall(error, DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL, "groups", -1,
                "diwan.collections.GROUP_COUNT_TOO_SMALL: "
                        + "splitIn groups must be at least 1: -1");
    }

    @Test
    void nthZeroStepReportsStepTooSmall() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.nth(0));

        assertTooSmall(error, DiwanCollectionsErrorCode.STEP_TOO_SMALL, "step", 0,
                "diwan.collections.STEP_TOO_SMALL: nth step must be at least 1: 0");
    }

    @Test
    void slidingZeroStepReportsStepTooSmall() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.sliding(2, 0));

        assertTooSmall(error, DiwanCollectionsErrorCode.STEP_TOO_SMALL, "step", 0,
                "diwan.collections.STEP_TOO_SMALL: sliding step must be at least 1: 0");
    }

    @Test
    void chunkZeroSizeReportsSizeTooSmall() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.chunk(0));

        assertTooSmall(error, DiwanCollectionsErrorCode.SIZE_TOO_SMALL, "size", 0,
                "diwan.collections.SIZE_TOO_SMALL: chunk size must be at least 1: 0");
    }

    @Test
    void slidingZeroSizeReportsSizeTooSmall() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.sliding(0));

        assertTooSmall(error, DiwanCollectionsErrorCode.SIZE_TOO_SMALL, "size", 0,
                "diwan.collections.SIZE_TOO_SMALL: sliding size must be at least 1: 0");
    }

    @Test
    void forPageZeroPerPageReportsSizeTooSmall() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.forPage(1, 0));

        assertTooSmall(error, DiwanCollectionsErrorCode.SIZE_TOO_SMALL, "size", 0,
                "diwan.collections.SIZE_TOO_SMALL: forPage perPage must be at least 1: 0");
    }

    @Test
    void tooSmallArgumentsThrowOnEmptyList() {
        List<Supplier<?>> calls = Arrays.asList(
                () -> EnumerableList.empty().split(0),
                () -> EnumerableList.empty().splitIn(-1),
                () -> EnumerableList.empty().nth(0),
                () -> EnumerableList.empty().sliding(2, 0),
                () -> EnumerableList.empty().chunk(0),
                () -> EnumerableList.empty().sliding(0),
                () -> EnumerableList.empty().forPage(1, 0));

        for (Supplier<?> call : calls) {
            assertTrue(thrownBy(call).getMessage().startsWith("diwan.collections."));
        }
    }

    @Test
    void tooSmallArgumentsThrowBeforeTheListIsRead() {
        EnumerableList<Integer> unreadable = new HookedListFixtures.Unreadable<>();
        List<Supplier<?>> calls = Arrays.asList(
                () -> unreadable.split(0),
                () -> unreadable.splitIn(-1),
                () -> unreadable.nth(0),
                () -> unreadable.sliding(2, 0),
                () -> unreadable.chunk(0),
                () -> unreadable.sliding(0),
                () -> unreadable.forPage(1, 0));

        for (Supplier<?> call : calls) {
            assertTrue(thrownBy(call).getMessage().startsWith("diwan.collections."));
        }
    }
}
