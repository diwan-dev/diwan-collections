// --- about start ---
// desc: Tests the list usage exception classes: code, context, message and the public
//   call that throws each one.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import static org.aristonis.diwan.collection.exception.ExceptionFixtures.context;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.junit.jupiter.api.Test;

class ListErrorExceptionsTest {

    private static void check(DiwanCollectionsException error, DiwanCollectionsErrorCode code,
            String text, Map<String, Object> context) {
        assertEquals(code, error.errorCode());
        assertEquals("diwan.collections." + code.name() + ": " + text, error.getMessage());
        assertEquals(context, error.context());
        assertEquals(Arrays.asList(context.keySet().toArray()),
                Arrays.asList(error.context().keySet().toArray()));
    }

    @Test
    void rangeTooLargeCarriesCodeMessageAndContext() {
        DiwanCollectionsRangeTooLargeException error =
                new DiwanCollectionsRangeTooLargeException(-5, 7);

        check(error, DiwanCollectionsErrorCode.RANGE_TOO_LARGE,
                "Range from -5 to 7 has more than " + Integer.MAX_VALUE + " values.",
                context("from", -5, "to", 7));
    }

    @Test
    void padSizeTooLargeCarriesCodeMessageAndContext() {
        DiwanCollectionsPadSizeTooLargeException error =
                new DiwanCollectionsPadSizeTooLargeException(9);

        check(error, DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, "pad size 9 is too large",
                context("size", 9));
    }

    @Test
    void sizeMismatchCarriesCodeMessageAndContext() {
        DiwanCollectionsSizeMismatchException error =
                new DiwanCollectionsSizeMismatchException(3, 2);

        check(error, DiwanCollectionsErrorCode.SIZE_MISMATCH, "3 keys but 2 values",
                context("keyCount", 3, "valueCount", 2));
    }

    @Test
    void productTooLargeShortensTheMessageButKeepsEverySizeInContext() {
        List<Integer> sizes = Collections.nCopies(40, 2);

        DiwanCollectionsProductTooLargeException error =
                new DiwanCollectionsProductTooLargeException(sizes);

        check(error, DiwanCollectionsErrorCode.PRODUCT_TOO_LARGE,
                "cross join of sizes [" + "2, ".repeat(15) + "2, ... (40 lists)] is too large",
                context("sizes", sizes));
    }

    @Test
    void productTooLargeCarriesCodeMessageAndContext() {
        DiwanCollectionsProductTooLargeException error =
                new DiwanCollectionsProductTooLargeException(Arrays.asList(50000, 50000));

        check(error, DiwanCollectionsErrorCode.PRODUCT_TOO_LARGE,
                "cross join of sizes [50000, 50000] is too large",
                context("sizes", List.of(50000, 50000)));
    }

    @Test
    void productTooLargeRejectsNullSizes() {
        assertThrows(NullPointerException.class,
                () -> new DiwanCollectionsProductTooLargeException(null));
    }

    @Test
    void nullSortKeyCarriesCodeMessageAndContext() {
        DiwanCollectionsNullSortKeyException error =
                new DiwanCollectionsNullSortKeyException("sortedBy", 2);

        check(error, DiwanCollectionsErrorCode.NULL_SORT_KEY, "sortedBy key is null at index 2",
                context("index", 2));
    }

    @Test
    void nullFlatMapResultCarriesCodeMessageAndContext() {
        DiwanCollectionsNullFlatMapResultException error =
                new DiwanCollectionsNullFlatMapResultException(1);

        check(error, DiwanCollectionsErrorCode.NULL_FLAT_MAP_RESULT,
                "flatMap result is null at index 1", context("index", 1));
    }

    @Test
    void nullCallbackResultCarriesCodeMessageAndContext() {
        DiwanCollectionsNullCallbackResultException error =
                new DiwanCollectionsNullCallbackResultException("when", "callback");

        check(error, DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT,
                "when callback returned null", context("member", "when", "argument", "callback"));
    }

    @Test
    void groupCountTooSmallCarriesCodeMessageAndContext() {
        DiwanCollectionsGroupCountTooSmallException error =
                new DiwanCollectionsGroupCountTooSmallException("split", 0);

        check(error, DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL,
                "split groups must be at least 1: 0", context("groups", 0));
    }

    @Test
    void stepTooSmallCarriesCodeMessageAndContext() {
        DiwanCollectionsStepTooSmallException error =
                new DiwanCollectionsStepTooSmallException("nth", 0);

        check(error, DiwanCollectionsErrorCode.STEP_TOO_SMALL, "nth step must be at least 1: 0",
                context("step", 0));
    }

    @Test
    void countTooSmallCarriesCodeMessageAndContext() {
        DiwanCollectionsCountTooSmallException error =
                new DiwanCollectionsCountTooSmallException("take", -1);

        check(error, DiwanCollectionsErrorCode.COUNT_TOO_SMALL,
                "take count must be at least 0: -1", context("count", -1));
    }

    @Test
    void sizeTooSmallCarriesCodeMessageAndContext() {
        DiwanCollectionsSizeTooSmallException error =
                new DiwanCollectionsSizeTooSmallException("chunk", "size", -1);

        check(error, DiwanCollectionsErrorCode.SIZE_TOO_SMALL,
                "chunk size must be at least 1: -1", context("size", -1));
    }

    @Test
    void sumOverflowCarriesCodeMessageAndEmptyContext() {
        DiwanCollectionsSumOverflowException error = new DiwanCollectionsSumOverflowException();

        check(error, DiwanCollectionsErrorCode.SUM_OVERFLOW, "sum overflows a long",
                Collections.<String, Object>emptyMap());
    }

    @Test
    void scaleTooSmallCarriesCodeMessageAndContext() {
        DiwanCollectionsScaleTooSmallException error =
                new DiwanCollectionsScaleTooSmallException("percentage", -2);

        check(error, DiwanCollectionsErrorCode.SCALE_TOO_SMALL,
                "percentage scale must be at least 0: -2", context("scale", -2));
    }

    @Test
    void rangeThrowsRangeTooLarge() {
        assertThrows(DiwanCollectionsRangeTooLargeException.class,
                () -> EnumerableList.range(Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    @Test
    void padThrowsPadSizeTooLarge() {
        EnumerableList<Integer> list = EnumerableList.of(Arrays.asList(1, 2));

        assertThrows(
                DiwanCollectionsPadSizeTooLargeException.class,
                () -> list.pad(Integer.MAX_VALUE, 0));
    }

    @Test
    void sortedByThrowsNullSortKey() {
        EnumerableList<Integer> list = EnumerableList.of(Arrays.asList(1, 2));

        assertThrows(
                DiwanCollectionsNullSortKeyException.class,
                () -> list.sortedBy(n -> (String) null));
    }

    @Test
    void flatMapThrowsNullFlatMapResult() {
        EnumerableList<Integer> list = EnumerableList.of(Arrays.asList(1, 2));

        assertThrows(DiwanCollectionsNullFlatMapResultException.class,
                () -> list.flatMap(n -> (List<Integer>) null));
    }

    @Test
    void splitThrowsGroupCountTooSmall() {
        EnumerableList<Integer> list = EnumerableList.of(Arrays.asList(1, 2));

        assertThrows(DiwanCollectionsGroupCountTooSmallException.class, () -> list.split(0));
    }

    @Test
    void nthThrowsStepTooSmall() {
        EnumerableList<Integer> list = EnumerableList.of(Arrays.asList(1, 2));

        assertThrows(DiwanCollectionsStepTooSmallException.class, () -> list.nth(0));
    }

    @Test
    void chunkThrowsSizeTooSmall() {
        EnumerableList<Integer> list = EnumerableList.of(Arrays.asList(1, 2));

        assertThrows(DiwanCollectionsSizeTooSmallException.class, () -> list.chunk(0));
    }

    @Test
    void sumThrowsSumOverflow() {
        EnumerableList<Long> list = EnumerableList.of(Arrays.asList(Long.MAX_VALUE, 1L));

        assertThrows(DiwanCollectionsSumOverflowException.class, () -> list.sum(Long::longValue));
    }

    @Test
    void sumDecimalThrowsScaleTooSmall() {
        EnumerableList<BigDecimal> list = EnumerableList.of(Arrays.asList(BigDecimal.ONE));

        assertThrows(
                DiwanCollectionsScaleTooSmallException.class, () -> list.sumDecimal(d -> d, -1));
    }
}
