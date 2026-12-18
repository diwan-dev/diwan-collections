// --- about start ---
// desc: Tests the Jsonable members of EnumerableList: text, encoder views, null encoder,
//     source changes and nesting.
// outline: text, encoder view, read-only view, null encoder, source change, nesting
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.json.StrictJsonEncoder;
import org.aristonis.diwan.contracts.error.DiwanContractsErrorCode;
import org.aristonis.diwan.contracts.support.Arrayable;
import org.aristonis.diwan.contracts.support.JsonEncoder;
import org.aristonis.diwan.contracts.support.Jsonable;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonTooDeepException;
import org.aristonis.diwan.contracts.testing.support.JsonableContract;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class EnumerableListJsonTest {

    private static final String ENCODER = "encoder";
    private static final String ENCODED = "encoded";

    private static final class RecordingEncoder implements JsonEncoder {

        private final List<Object> compact = new ArrayList<>();
        private final List<Object> pretty = new ArrayList<>();

        @Override
        public String encode(Object value) {
            compact.add(value);
            return ENCODED;
        }

        @Override
        public String encodePretty(Object value) {
            pretty.add(value);
            return ENCODED;
        }

        @Override
        public int maxDepth() {
            return DEFAULT_MAX_DEPTH;
        }
    }

    private static final class UnreadableList extends AbstractList<Object> {

        @Override
        public Object get(int index) {
            throw new AssertionError("get");
        }

        @Override
        public int size() {
            throw new AssertionError("size");
        }

        @Override
        public Iterator<Object> iterator() {
            throw new AssertionError("iterator");
        }
    }

    private static final class RecordingSource extends ArrayList<Object> {

        private static final long serialVersionUID = 1L;

        private ConcurrentModificationException thrown;

        @Override
        public Iterator<Object> iterator() {
            Iterator<Object> inner = super.iterator();
            return new Iterator<Object>() {
                @Override
                public boolean hasNext() {
                    return inner.hasNext();
                }

                @Override
                public Object next() {
                    try {
                        return inner.next();
                    } catch (ConcurrentModificationException e) {
                        thrown = e;
                        throw e;
                    }
                }
            };
        }
    }

    @Test
    void toJsonWritesElementsInOrder() {
        EnumerableList<Object> list = EnumerableList.make(1, "a", null);

        assertEquals("[1,\"a\",null]", list.toJson());
    }

    @Test
    void toPrettyJsonWritesOneElementPerLine() {
        EnumerableList<Object> list = EnumerableList.make(1, "a", null);

        assertEquals("[\n  1,\n  \"a\",\n  null\n]", list.toPrettyJson());
    }

    @Test
    void emptyListWritesEmptyArray() {
        EnumerableList<Object> list = EnumerableList.empty();

        assertEquals("[]", list.toJson());
        assertEquals("[]", list.toPrettyJson());
    }

    @Test
    void listIsJsonableNotArrayableAndKeepsToString() {
        Object list = EnumerableList.make(1, "a", null);

        assertTrue(list instanceof Jsonable);
        assertFalse(list instanceof Arrayable);
        assertEquals("[1, a, null]", list.toString());
    }

    @Test
    void toJsonWithEncoderPassesReadOnlyViewToEncode() {
        EnumerableList<Object> list = EnumerableList.make(1, 2);
        RecordingEncoder encoder = new RecordingEncoder();

        String text = list.toJson(encoder);

        assertEquals(ENCODED, text);
        assertEquals(1, encoder.compact.size());
        assertEquals(0, encoder.pretty.size());
        @SuppressWarnings("unchecked")
        List<Object> view = (List<Object>) encoder.compact.get(0);
        assertEquals(Arrays.asList(1, 2), view);
        assertNotSame(list, view);
        assertThrows(UnsupportedOperationException.class, () -> view.add(3));
    }

    @Test
    void toPrettyJsonWithEncoderPassesReadOnlyViewToEncodePretty() {
        EnumerableList<Object> list = EnumerableList.make(1, 2);
        RecordingEncoder encoder = new RecordingEncoder();

        String text = list.toPrettyJson(encoder);

        assertEquals(ENCODED, text);
        assertEquals(0, encoder.compact.size());
        assertEquals(1, encoder.pretty.size());
        @SuppressWarnings("unchecked")
        List<Object> view = (List<Object>) encoder.pretty.get(0);
        assertEquals(Arrays.asList(1, 2), view);
        assertNotSame(list, view);
        assertThrows(UnsupportedOperationException.class, () -> view.add(3));
    }

    @Test
    void listHoldingItselfEndsInTooDeep() {
        List<Object> source = new ArrayList<>();
        EnumerableList<Object> list = EnumerableList.adopt(source);
        source.add(list);

        DiwanContractsJsonTooDeepException error =
                assertThrows(DiwanContractsJsonTooDeepException.class, list::toJson);

        assertEquals(DiwanContractsErrorCode.JSON_TOO_DEEP, error.errorCode());
    }

    @Test
    void listHoldingItselfEndsInTooDeepInPretty() {
        List<Object> source = new ArrayList<>();
        EnumerableList<Object> list = EnumerableList.adopt(source);
        source.add(list);

        DiwanContractsJsonTooDeepException pretty =
                assertThrows(DiwanContractsJsonTooDeepException.class, list::toPrettyJson);
        DiwanContractsJsonTooDeepException strict =
                assertThrows(DiwanContractsJsonTooDeepException.class,
                        () -> list.toJson(new StrictJsonEncoder()));

        assertEquals(DiwanContractsErrorCode.JSON_TOO_DEEP, pretty.errorCode());
        assertEquals(DiwanContractsErrorCode.JSON_TOO_DEEP, strict.errorCode());
        assertEquals("[1]", EnumerableList.make(1).toJson());
    }

    @Test
    void viewRefusesEveryWrite() {
        List<Object> source = new ArrayList<>(Arrays.asList(1, 2));
        EnumerableList<Object> list = EnumerableList.adopt(source);
        RecordingEncoder encoder = new RecordingEncoder();
        list.toJson(encoder);
        @SuppressWarnings("unchecked")
        List<Object> view = (List<Object>) encoder.compact.get(0);
        assertFalse(view.isEmpty());

        assertThrows(UnsupportedOperationException.class, () -> view.set(0, 9));
        assertThrows(UnsupportedOperationException.class, () -> view.remove(0));
        assertThrows(UnsupportedOperationException.class, view::clear);
        assertThrows(UnsupportedOperationException.class, () -> view.add(9));
        assertThrows(UnsupportedOperationException.class, () -> view.sort(null));
        Iterator<Object> iterator = view.iterator();
        iterator.next();
        assertThrows(UnsupportedOperationException.class, iterator::remove);
        assertEquals(Arrays.asList(1, 2), source);
    }

    @Test
    void nullEncoderThrowsNullPointerWithMessage() {
        EnumerableList<Object> list = EnumerableList.make(1);
        EnumerableList<Object> empty = EnumerableList.empty();

        assertNullEncoder(() -> list.toJson((JsonEncoder) null));
        assertNullEncoder(() -> list.toPrettyJson(null));
        assertNullEncoder(() -> empty.toJson((JsonEncoder) null));
        assertNullEncoder(() -> empty.toPrettyJson(null));
    }

    @Test
    void nullEncoderIsCheckedBeforeAnyElementIsRead() {
        EnumerableList<Object> list = EnumerableList.adopt(new UnreadableList());

        assertNullEncoder(() -> list.toJson((JsonEncoder) null));
        assertNullEncoder(() -> list.toPrettyJson(null));
    }

    @Test
    void concurrentModificationFromSourcePassesThrough() {
        RecordingSource source = new RecordingSource();
        EnumerableList<Object> list = EnumerableList.adopt(source);
        source.add(new Jsonable() {
            @Override
            public String toJson() {
                source.add(3);
                return "1";
            }

            @Override
            public String toJson(JsonEncoder encoder) {
                return toJson();
            }
        });
        source.add(2);

        ConcurrentModificationException thrown =
                assertThrows(ConcurrentModificationException.class, list::toJson);

        assertSame(source.thrown, thrown);
    }

    @Test
    void jsonableContractKitPassesForList() {
        List<Object> expected = Arrays.asList(1, "a", null, Arrays.asList(true));

        List<Object> inner = new ArrayList<>(Arrays.asList(true));

        new JsonableContract(() -> EnumerableList.make(1, "a", null, inner), expected)
                .verifyAll();
    }

    @Test
    void nestedListStaysCompactInPrettyMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("k", EnumerableList.make(1, 2));

        String text = EnumerableList.make(map).toPrettyJson();

        assertEquals("[\n  {\n    \"k\": [1,2]\n  }\n]", text);
    }

    private static void assertNullEncoder(Executable call) {
        NullPointerException thrown = assertThrows(NullPointerException.class, call);

        assertEquals(ENCODER, thrown.getMessage());
    }
}
