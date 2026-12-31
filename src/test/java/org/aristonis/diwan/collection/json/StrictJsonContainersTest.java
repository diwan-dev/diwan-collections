// --- about start ---
// desc: Tests StrictJsonEncoder containers: dispatch order, map order, empties, raw Jsonable
//     text, unsupported types, key errors and exceptions that pass through.
// --- about end ---
package org.aristonis.diwan.collection.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.contracts.error.DiwanContractsErrorCode;
import org.aristonis.diwan.contracts.support.Arrayable;
import org.aristonis.diwan.contracts.support.DiwanContractsJsonEncodingException;
import org.aristonis.diwan.contracts.support.Jsonable;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonKeyNotStringException;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonUnsupportedTypeException;
import org.junit.jupiter.api.Test;

class StrictJsonContainersTest {

    private enum Color { RED }

    private final StrictJsonEncoder encoder = new StrictJsonEncoder();

    /** A map that also says how it is written as JSON. */
    private static final class JsonableMap extends LinkedHashMap<String, Object>
            implements Jsonable {
        private static final long serialVersionUID = 1L;

        @Override
        public String toJson() {
            return "\"J\"";
        }
    }

    /** A map that also turns itself into another map. */
    private static final class ArrayableMap extends LinkedHashMap<String, Object>
            implements Arrayable<String, Object> {
        private static final long serialVersionUID = 1L;

        @Override
        public Map<String, Object> toMap() {
            Map<String, Object> other = new LinkedHashMap<>();
            other.put("from", "toMap");
            return other;
        }
    }

    private <T extends DiwanContractsJsonEncodingException> T failure(Class<T> type, Object value) {
        return assertThrows(type, () -> encoder.encode(value));
    }

    @Test
    void jsonableBeatsMapAndList() {
        JsonableMap map = new JsonableMap();
        map.put("a", 1);
        List<Object> list = new ArrayList<>();
        list.add(map);

        assertEquals("[\"J\"]", encoder.encode(list));
        assertEquals("\"J\"", encoder.encode(map));
    }

    @Test
    void arrayableBeatsMap() {
        ArrayableMap map = new ArrayableMap();
        map.put("a", 1);

        assertEquals("{\"from\":\"toMap\"}", encoder.encode(map));
    }

    @Test
    void mapKeepsIterationOrderAndStaysAnObject() {
        Map<String, Object> text = new LinkedHashMap<>();
        text.put("10", 1);
        text.put("2", 2);
        text.put("1", 3);
        Map<String, Object> indexes = new LinkedHashMap<>();
        indexes.put("0", "a");
        indexes.put("1", "b");
        indexes.put("2", "c");

        assertEquals("{\"10\":1,\"2\":2,\"1\":3}", encoder.encode(text));
        assertEquals("{\"0\":\"a\",\"1\":\"b\",\"2\":\"c\"}", encoder.encode(indexes));
    }

    @Test
    void emptyContainersAndNullMembers() {
        Map<String, Object> withNull = new LinkedHashMap<>();
        withNull.put("a", null);
        List<Object> falsy = Arrays.asList(null, "", 0, false, new ArrayList<Object>(),
                new LinkedHashMap<String, Object>());

        assertEquals("{}", encoder.encode(new LinkedHashMap<String, Object>()));
        assertEquals("[]", encoder.encode(new ArrayList<Object>()));
        assertEquals("{\"a\":null}", encoder.encode(withNull));
        assertEquals("[null,\"\",0,false,[],{}]", encoder.encode(falsy));
        assertEquals("[null]", encoder.encode(Collections.singletonList(null)));
    }

    @Test
    void nestedJsonableTextIsPlacedUnchangedInCompactAndPretty() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("x", JsonFixtures.jsonableWithText("{\"raw\": 1}"));

        assertEquals("{\"x\":{\"raw\": 1}}", encoder.encode(map));
        assertEquals("{\n  \"x\": {\"raw\": 1}\n}", encoder.encodePretty(map));
    }

    @Test
    void nestedJsonableReceivesTheSameEncoderInstance() {
        JsonFixtures.RecordingJsonable recording = JsonFixtures.recordingJsonable("1");

        encoder.encode(Collections.singletonList(recording));

        assertSame(encoder, recording.receivedEncoder());
    }

    @Test
    void unsupportedTypesNameTheClassAndNeverTheValue() {
        Object[] values = {Color.RED, new HashSet<Object>(), new int[0], 'c', new Date(0),
            Instant.EPOCH, new AtomicInteger(7)};

        for (Object value : values) {
            DiwanContractsJsonUnsupportedTypeException e =
                    failure(DiwanContractsJsonUnsupportedTypeException.class, value);

            assertEquals(DiwanContractsErrorCode.JSON_UNSUPPORTED_TYPE, e.errorCode());
            assertTrue(e.getMessage().contains(value.getClass().getName()));
        }
        DiwanContractsJsonUnsupportedTypeException forChar =
                failure(DiwanContractsJsonUnsupportedTypeException.class, 'c');

        assertFalse(forChar.getMessage().contains("\"c\""));
    }

    @Test
    void nullTextAndNullMapAreUnsupported() {
        DiwanContractsJsonUnsupportedTypeException text =
                failure(DiwanContractsJsonUnsupportedTypeException.class,
                        JsonFixtures.nullTextJsonable());
        DiwanContractsJsonUnsupportedTypeException map =
                failure(DiwanContractsJsonUnsupportedTypeException.class,
                        JsonFixtures.<String, Object>nullMapArrayable());

        assertEquals(DiwanContractsErrorCode.JSON_UNSUPPORTED_TYPE, text.errorCode());
        assertEquals(DiwanContractsErrorCode.JSON_UNSUPPORTED_TYPE, map.errorCode());
    }

    @Test
    void nullKeyAndNonStringKeyAreRefused() {
        Map<Object, Object> nullKey = new LinkedHashMap<>();
        nullKey.put(null, "v");
        Map<Object, Object> intKey = new LinkedHashMap<>();
        intKey.put(1, "v");

        DiwanContractsJsonKeyNotStringException forNull =
                failure(DiwanContractsJsonKeyNotStringException.class, nullKey);
        DiwanContractsJsonKeyNotStringException forInt =
                failure(DiwanContractsJsonKeyNotStringException.class, intKey);

        assertEquals(DiwanContractsErrorCode.JSON_KEY_NOT_STRING, forNull.errorCode());
        assertEquals(DiwanContractsErrorCode.JSON_KEY_NOT_STRING, forInt.errorCode());
        assertTrue(forInt.getMessage().contains("Integer"));
        assertFalse(forInt.getMessage().contains("1"));
    }

    @Test
    void throwingJsonableAndArrayablePassThroughAndLeaveNoDepth() {
        IllegalStateException fromJson = new IllegalStateException("json");
        IllegalStateException fromMap = new IllegalStateException("map");
        List<Object> nested = Collections.singletonList(
                Collections.singletonList(JsonFixtures.throwingJsonable(fromJson)));

        assertSame(fromJson, assertThrows(IllegalStateException.class,
                () -> encoder.encode(nested)));
        assertSame(fromMap, assertThrows(IllegalStateException.class, () -> encoder.encode(
                JsonFixtures.<String, Object>throwingArrayable(fromMap))));

        assertTrue(JsonDepth.isIdle());
        assertEquals("[1]", encoder.encode(JsonFixtures.deepList(1)));
        assertTrue(JsonDepth.isIdle());
    }
}
