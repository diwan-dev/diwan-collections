// --- about start ---
// desc: Tests that error messages start with their code and never show element values.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.AbstractList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.aristonis.diwan.collection.path.Arr;
import org.aristonis.diwan.collection.path.PathFixtures;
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

        DiwanCollectionsException error = thrownBy(() -> list.sortedBy(item -> (String) null));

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
    void applyWhenEmptyNullResultNamesApplyWhenEmptyAndHidesElements() {
        EnumerableList<String> empty = EnumerableList.of(Arrays.<String>asList());
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> empty.applyWhenEmpty(items -> null));
        DiwanCollectionsException other =
                thrownBy(() -> list.applyWhenEmpty(items -> items, items -> null));

        assertPrefixed(error, "NULL_CALLBACK_RESULT");
        assertEquals("applyWhenEmpty", error.context().get("member"));
        assertEquals("callback", error.context().get("argument"));
        assertPrefixed(other, "NULL_CALLBACK_RESULT");
        assertNoSecret(other);
        assertEquals("applyWhenEmpty", other.context().get("member"));
        assertEquals("otherwise", other.context().get("argument"));
    }

    @Test
    void shuffledAndChunkByNullNewListResultNameTheirMemberAndHideElements() {
        HookedListFixtures.NullNewList<String> shuffling =
                new HookedListFixtures.NullNewList<>(Arrays.asList(SECRET, "SECRET-2"));
        HookedListFixtures.NullNewList<String> chunking =
                new HookedListFixtures.NullNewList<>(Arrays.asList(SECRET, "SECRET-2"));

        DiwanCollectionsException shuffled = thrownBy(() -> shuffling.shuffled());
        DiwanCollectionsException chunked = thrownBy(() -> chunking.chunkBy(text -> text));

        assertPrefixed(shuffled, "NULL_CALLBACK_RESULT");
        assertNoSecret(shuffled);
        assertEquals("shuffled", shuffled.context().get("member"));
        assertEquals("newList", shuffled.context().get("argument"));
        assertPrefixed(chunked, "NULL_CALLBACK_RESULT");
        assertNoSecret(chunked);
        assertEquals("chunkBy", chunked.context().get("member"));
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
    void sumOverflowMessageNamesTheOverflow() {
        EnumerableList<Long> list = EnumerableList.of(Arrays.asList(Long.MAX_VALUE, 1L));

        DiwanCollectionsException error = thrownBy(() -> list.sum(item -> item));

        assertEquals("diwan.collections.SUM_OVERFLOW: sum overflows a long", error.getMessage());
    }

    @Test
    void sumOverflowIsADataErrorWithNoContext() {
        EnumerableList<Long> list = EnumerableList.of(Arrays.asList(Long.MAX_VALUE, 1L));

        DiwanCollectionsException error = thrownBy(() -> list.sum(item -> item));

        assertEquals(DiwanCollectionsErrorCode.SUM_OVERFLOW, error.errorCode());
        assertEquals(ErrorKind.DATA, error.errorCode().kind());
        assertTrue(error.context().isEmpty());
    }

    @Test
    void percentageScaleTooSmallReportsScale() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(() -> list.percentage(item -> true, -1));

        assertTooSmall(error, DiwanCollectionsErrorCode.SCALE_TOO_SMALL, "scale", -1,
                "diwan.collections.SCALE_TOO_SMALL: percentage scale must be at least 0: -1");
    }

    @Test
    void percentageDecimalScaleTooSmallReportsScale() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error =
                thrownBy(() -> list.percentageDecimal(item -> true, -1));

        assertTooSmall(error, DiwanCollectionsErrorCode.SCALE_TOO_SMALL, "scale", -1,
                "diwan.collections.SCALE_TOO_SMALL: "
                        + "percentageDecimal scale must be at least 0: -1");
    }

    @Test
    void sumDecimalScaleTooSmallReportsScale() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error =
                thrownBy(() -> list.sumDecimal(item -> BigDecimal.ONE, -3));

        assertTooSmall(error, DiwanCollectionsErrorCode.SCALE_TOO_SMALL, "scale", -3,
                "diwan.collections.SCALE_TOO_SMALL: sumDecimal scale must be at least 0: -3");
    }

    @Test
    void sumDecimalWithRoundingScaleTooSmallReportsScale() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error = thrownBy(
                () -> list.sumDecimal(item -> BigDecimal.ONE, -3, RoundingMode.HALF_UP));

        assertTooSmall(error, DiwanCollectionsErrorCode.SCALE_TOO_SMALL, "scale", -3,
                "diwan.collections.SCALE_TOO_SMALL: sumDecimal scale must be at least 0: -3");
    }

    @Test
    void scaleTooSmallReportsIntegerMinValueUnchanged() {
        EnumerableList<String> list = secrets();

        DiwanCollectionsException error =
                thrownBy(() -> list.percentage(item -> true, Integer.MIN_VALUE));

        assertTooSmall(error, DiwanCollectionsErrorCode.SCALE_TOO_SMALL, "scale",
                Integer.MIN_VALUE,
                "diwan.collections.SCALE_TOO_SMALL: percentage scale must be at least 0: "
                        + Integer.MIN_VALUE);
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
                () -> EnumerableList.empty().forPage(1, 0),
                () -> EnumerableList.empty().percentage(item -> true, -1),
                () -> EnumerableList.empty().percentageDecimal(item -> true, -1),
                () -> EnumerableList.empty().sumDecimal(item -> BigDecimal.ONE, -3),
                () -> EnumerableList.empty().sumDecimal(item -> BigDecimal.ONE, -3,
                        RoundingMode.HALF_UP));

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
                () -> unreadable.forPage(1, 0),
                () -> unreadable.percentage(item -> true, -1),
                () -> unreadable.percentageDecimal(item -> true, -1),
                () -> unreadable.sumDecimal(item -> BigDecimal.ONE, -3),
                () -> unreadable.sumDecimal(item -> BigDecimal.ONE, -3, RoundingMode.HALF_UP));

        for (Supplier<?> call : calls) {
            assertTrue(thrownBy(call).getMessage().startsWith("diwan.collections."));
        }
    }

    @Test
    void getAsWrongTypeMessageNamesClassesAndHidesPathAndSiblingValues() {
        Map<String, Object> root = PathFixtures.map(
                "a", PathFixtures.map("i", 1),
                SECRET, "hidden");

        DiwanCollectionsException error =
                thrownBy(() -> Arr.getAs(root, "a.i", String.class));

        assertEquals("diwan.collections.PATH_VALUE_TYPE_MISMATCH: "
                + "getAs value is java.lang.Integer, expected java.lang.String",
                error.getMessage());
        assertEquals(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH, error.errorCode());
        assertEquals(ErrorKind.DATA, error.errorCode().kind());
        assertFalse(error.getMessage().contains("a.i"), error.getMessage());
        assertFalse(error.context().containsKey("path"), error.context().toString());
        assertEquals("getAs", error.context().get("member"));
        assertEquals("java.lang.String", error.context().get("expected"));
        assertEquals("java.lang.Integer", error.context().get("actual"));
        assertNoSecret(error);
    }

    @Test
    void dataGetEmptySegmentsMessageNamesMemberAsDataGet() {
        Map<String, Object> root = PathFixtures.map("a", 1);
        List<String> noSegments = Collections.emptyList();

        DiwanCollectionsException error =
                thrownBy(() -> Arr.dataGet(root, noSegments, null));

        assertEquals("diwan.collections.EMPTY_PATH: dataGet segments must not be empty",
                error.getMessage());
        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, error.errorCode());
        assertEquals(ErrorKind.USAGE, error.errorCode().kind());
        assertEquals("dataGet", error.context().get("member"));
    }

    @Test
    void dataSetEmptySegmentsMessageNamesMemberAsDataSet() {
        Map<String, Object> root = PathFixtures.map("a", 1);
        List<String> noSegments = Collections.emptyList();

        DiwanCollectionsException error =
                thrownBy(() -> Arr.dataSet(root, noSegments, "x"));

        assertEquals("diwan.collections.EMPTY_PATH: dataSet segments must not be empty",
                error.getMessage());
        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, error.errorCode());
        assertEquals(ErrorKind.USAGE, error.errorCode().kind());
        assertEquals("dataSet", error.context().get("member"));
    }

    @Test
    void sourceCloseFailedMessageStartsWithCodeAndHidesCause() {
        DiwanCollectionsException error =
                new DiwanCollectionsSourceCloseFailedException(new IOException(SECRET));

        assertPrefixed(error, "SOURCE_CLOSE_FAILED");
        assertNoSecret(error);
    }

    @Test
    void combineSizeMismatchShowsOnlyTheSizesInMessageContextAndTrace() {
        EnumerableList<String> keys = secrets();
        List<String> values = Arrays.asList("SECRET-3", "SECRET-4", "SECRET-5");

        DiwanCollectionsException error = thrownBy(() -> keys.combine(values));

        assertEquals("diwan.collections.SIZE_MISMATCH: 2 keys but 3 values", error.getMessage());
        assertEquals(DiwanCollectionsErrorCode.SIZE_MISMATCH, error.errorCode());
        assertEquals(ErrorKind.USAGE, error.errorCode().kind());
        assertEquals(2, error.context().size());
        assertEquals(2, error.context().get("keyCount"));
        assertEquals(3, error.context().get("valueCount"));
        assertNoSecret(error);
        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        assertFalse(trace.toString().contains("SECRET"), trace.toString());
        assertNull(error.getCause());
        assertEquals(0, error.getSuppressed().length);
    }

    /** A list of secret items that reports a size larger than it holds. */
    private static final class SecretHugeList extends AbstractList<String> {

        private final int declaredSize;

        SecretHugeList(int declaredSize) {
            this.declaredSize = declaredSize;
        }

        @Override
        public String get(int index) {
            return "SECRET-" + index;
        }

        @Override
        public int size() {
            return declaredSize;
        }
    }

    @Test
    void crossJoinTooLargeShowsOnlyTheSizesInMessageContextAndTrace() {
        EnumerableList<String> source = secrets();
        List<String> huge = new SecretHugeList(Integer.MAX_VALUE / 2 + 1);

        DiwanCollectionsException error = thrownBy(() -> source.crossJoin(List.of(huge)));

        assertEquals("diwan.collections.PRODUCT_TOO_LARGE: cross join of sizes [2, 1073741824]"
                + " is too large", error.getMessage());
        assertEquals(DiwanCollectionsErrorCode.PRODUCT_TOO_LARGE, error.errorCode());
        assertEquals(ErrorKind.USAGE, error.errorCode().kind());
        assertEquals(1, error.context().size());
        assertEquals(Arrays.asList(2, 1073741824), error.context().get("sizes"));
        assertNoSecret(error);
        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        assertFalse(trace.toString().contains("SECRET"), trace.toString());
        assertNull(error.getCause());
        assertEquals(0, error.getSuppressed().length);
    }
}
