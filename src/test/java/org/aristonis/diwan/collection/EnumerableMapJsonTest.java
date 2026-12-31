// --- about start ---
// desc: Tests the Jsonable members of EnumerableMap: text, key rule, encoder views, null encoder,
//     source changes and nesting.
// outline: text, key rule, encoder view, read-only view, null encoder, source change,
//     nesting, contract kit
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.aristonis.diwan.collection.json.StrictJsonEncoder;
import org.aristonis.diwan.contracts.error.DiwanContractsErrorCode;
import org.aristonis.diwan.contracts.support.Arrayable;
import org.aristonis.diwan.contracts.support.JsonEncoder;
import org.aristonis.diwan.contracts.support.Jsonable;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonKeyNotStringException;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonTooDeepException;
import org.aristonis.diwan.contracts.testing.support.JsonableContract;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class EnumerableMapJsonTest {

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

    private static final class UnreadableMap extends AbstractMap<String, Object> {

        @Override
        public Set<Map.Entry<String, Object>> entrySet() {
            throw new AssertionError("entrySet");
        }

        @Override
        public int size() {
            throw new AssertionError("size");
        }
    }

    private static final class RecordingSource extends HashMap<String, Object> {

        private static final long serialVersionUID = 1L;

        private ConcurrentModificationException thrown;

        @Override
        public Set<Map.Entry<String, Object>> entrySet() {
            Set<Map.Entry<String, Object>> inner = super.entrySet();
            return new AbstractSet<Map.Entry<String, Object>>() {
                @Override
                public int size() {
                    return inner.size();
                }

                @Override
                public Iterator<Map.Entry<String, Object>> iterator() {
                    return recording(inner.iterator());
                }
            };
        }

        private Iterator<Map.Entry<String, Object>> recording(
                Iterator<Map.Entry<String, Object>> inner) {
            return new Iterator<Map.Entry<String, Object>>() {
                @Override
                public boolean hasNext() {
                    return inner.hasNext();
                }

                @Override
                public Map.Entry<String, Object> next() {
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

    private static final class FirstVisitedChanges implements Jsonable {

        private final boolean[] changed;
        private final Map<String, Object> source;

        private FirstVisitedChanges(boolean[] changed, Map<String, Object> source) {
            this.changed = changed;
            this.source = source;
        }

        @Override
        public String toJson() {
            if (!changed[0]) {
                changed[0] = true;
                source.put("added", 3);
            }
            return "1";
        }

        @Override
        public String toJson(JsonEncoder encoder) {
            return toJson();
        }
    }

    private static Map<String, Object> orderedMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("k", 1);
        map.put("z", Arrays.asList(2));
        return map;
    }

    @Test
    void toJsonWritesEntriesInOrder() {
        EnumerableMap<String, Object> map = EnumerableMap.of(orderedMap());

        assertEquals("{\"k\":1,\"z\":[2]}", map.toJson());
    }

    @Test
    void toPrettyJsonWritesOneEntryPerLine() {
        EnumerableMap<String, Object> map = EnumerableMap.of(orderedMap());

        assertEquals("{\n  \"k\": 1,\n  \"z\": [\n    2\n  ]\n}", map.toPrettyJson());
    }

    @Test
    void emptyMapWritesEmptyObject() {
        EnumerableMap<String, Object> map = EnumerableMap.empty();

        assertEquals("{}", map.toJson());
        assertEquals("{}", map.toPrettyJson());
    }

    @Test
    void integerKeyThrowsKeyNotString() {
        Map<Object, Object> entries = new LinkedHashMap<>();
        entries.put(1, "a");
        EnumerableMap<Object, Object> map = EnumerableMap.of(entries);

        DiwanContractsJsonKeyNotStringException error =
                assertThrows(DiwanContractsJsonKeyNotStringException.class, map::toJson);

        assertEquals(DiwanContractsErrorCode.JSON_KEY_NOT_STRING, error.errorCode());
    }

    @Test
    void nullKeyThrowsKeyNotString() {
        Map<String, Object> entries = new LinkedHashMap<>();
        entries.put(null, "a");
        EnumerableMap<String, Object> map = EnumerableMap.of(entries);

        DiwanContractsJsonKeyNotStringException error =
                assertThrows(DiwanContractsJsonKeyNotStringException.class, map::toJson);

        assertEquals(DiwanContractsErrorCode.JSON_KEY_NOT_STRING, error.errorCode());
    }

    @Test
    void mapIsJsonableNotArrayableAndKeepsToString() {
        Object map = EnumerableMap.of(orderedMap());

        assertTrue(map instanceof Jsonable);
        assertFalse(map instanceof Arrayable);
        assertEquals("{k=1, z=[2]}", map.toString());
    }

    @Test
    void toJsonWithEncoderPassesReadOnlyViewToEncode() {
        EnumerableMap<String, Object> map = EnumerableMap.of(orderedMap());
        RecordingEncoder encoder = new RecordingEncoder();

        String text = map.toJson(encoder);

        assertEquals(ENCODED, text);
        assertEquals(1, encoder.compact.size());
        assertEquals(0, encoder.pretty.size());
        @SuppressWarnings("unchecked")
        Map<String, Object> view = (Map<String, Object>) encoder.compact.get(0);
        assertEquals(orderedMap(), view);
        assertNotSame(map, view);
        assertThrows(UnsupportedOperationException.class, () -> view.put("n", 3));
    }

    @Test
    void toPrettyJsonWithEncoderPassesReadOnlyViewToEncodePretty() {
        EnumerableMap<String, Object> map = EnumerableMap.of(orderedMap());
        RecordingEncoder encoder = new RecordingEncoder();

        String text = map.toPrettyJson(encoder);

        assertEquals(ENCODED, text);
        assertEquals(0, encoder.compact.size());
        assertEquals(1, encoder.pretty.size());
        @SuppressWarnings("unchecked")
        Map<String, Object> view = (Map<String, Object>) encoder.pretty.get(0);
        assertEquals(orderedMap(), view);
        assertNotSame(map, view);
        assertThrows(UnsupportedOperationException.class, () -> view.put("n", 3));
    }

    @Test
    void mapHoldingItselfEndsInTooDeep() {
        Map<String, Object> source = new LinkedHashMap<>();
        EnumerableMap<String, Object> map = EnumerableMap.adopt(source);
        source.put("self", map);

        DiwanContractsJsonTooDeepException error =
                assertThrows(DiwanContractsJsonTooDeepException.class, map::toJson);

        assertEquals(DiwanContractsErrorCode.JSON_TOO_DEEP, error.errorCode());
    }

    @Test
    void mapHoldingItselfEndsInTooDeepInPretty() {
        Map<String, Object> source = new LinkedHashMap<>();
        EnumerableMap<String, Object> map = EnumerableMap.adopt(source);
        source.put("self", map);

        DiwanContractsJsonTooDeepException pretty =
                assertThrows(DiwanContractsJsonTooDeepException.class, map::toPrettyJson);
        DiwanContractsJsonTooDeepException strict =
                assertThrows(DiwanContractsJsonTooDeepException.class,
                        () -> map.toJson(new StrictJsonEncoder()));

        assertEquals(DiwanContractsErrorCode.JSON_TOO_DEEP, pretty.errorCode());
        assertEquals(DiwanContractsErrorCode.JSON_TOO_DEEP, strict.errorCode());
        assertEquals("{\"k\":1,\"z\":[2]}", EnumerableMap.of(orderedMap()).toJson());
    }

    @Test
    void viewRefusesEveryWrite() {
        Map<String, Object> source = orderedMap();
        EnumerableMap<String, Object> map = EnumerableMap.adopt(source);
        RecordingEncoder encoder = new RecordingEncoder();
        map.toJson(encoder);
        @SuppressWarnings("unchecked")
        Map<String, Object> view = (Map<String, Object>) encoder.compact.get(0);
        assertFalse(view.isEmpty());

        assertThrows(UnsupportedOperationException.class, () -> view.put("n", 3));
        assertThrows(UnsupportedOperationException.class, () -> view.remove("k"));
        assertThrows(UnsupportedOperationException.class, view::clear);
        assertThrows(UnsupportedOperationException.class,
                () -> view.entrySet().iterator().next().setValue(9));
        assertThrows(UnsupportedOperationException.class, () -> view.values().clear());
        assertThrows(UnsupportedOperationException.class, () -> view.keySet().remove("k"));
        assertEquals(orderedMap(), source);
    }

    @Test
    void nullEncoderThrowsNullPointerWithMessage() {
        EnumerableMap<String, Object> map = EnumerableMap.of(orderedMap());
        EnumerableMap<String, Object> empty = EnumerableMap.empty();

        assertNullEncoder(() -> map.toJson((JsonEncoder) null));
        assertNullEncoder(() -> map.toPrettyJson(null));
        assertNullEncoder(() -> empty.toJson((JsonEncoder) null));
        assertNullEncoder(() -> empty.toPrettyJson(null));
    }

    @Test
    void nullEncoderIsCheckedBeforeAnyEntryIsRead() {
        EnumerableMap<String, Object> map = EnumerableMap.adopt(new UnreadableMap());

        assertNullEncoder(() -> map.toJson((JsonEncoder) null));
        assertNullEncoder(() -> map.toPrettyJson(null));
    }

    @Test
    void concurrentModificationFromSourcePassesThrough() {
        RecordingSource source = new RecordingSource();
        EnumerableMap<String, Object> map = EnumerableMap.adopt(source);
        boolean[] changed = new boolean[1];
        source.put("a", new FirstVisitedChanges(changed, source));
        source.put("b", new FirstVisitedChanges(changed, source));

        ConcurrentModificationException thrown =
                assertThrows(ConcurrentModificationException.class, map::toJson);

        assertSame(source.thrown, thrown);
    }

    @Test
    void nestedMapStaysCompactInPrettyList() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("a", 1);
        inner.put("b", 2);
        Map<String, Object> outer = new LinkedHashMap<>();
        outer.put("k", EnumerableMap.of(inner));

        String text = EnumerableMap.of(outer).toPrettyJson();

        assertEquals("{\n  \"k\": {\"a\":1,\"b\":2}\n}", text);
    }

    @Test
    void mapPassesTheJsonableContractKit() {
        Map<String, Object> expected = new LinkedHashMap<>();
        expected.put("a", 1);
        expected.put("b", Arrays.asList(true, null));

        new JsonableContract(() -> EnumerableMap.of(kitEntries()), expected).verifyAll();
    }

    private static Map<String, Object> kitEntries() {
        Map<String, Object> entries = new LinkedHashMap<>();
        entries.put("a", 1);
        entries.put("b", Arrays.asList(true, null));
        return entries;
    }

    private static void assertNullEncoder(Executable call) {
        NullPointerException thrown = assertThrows(NullPointerException.class, call);

        assertEquals(ENCODER, thrown.getMessage());
    }
}
