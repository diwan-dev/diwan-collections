// --- about start ---
// desc: Tests the JSON writer from a class in another package: script-closing text is written raw,
//   a nested collection stays compact inside a pretty map, a user subclass's toJson is used, and
//   the encoder passed to toJson gives the same text as the default.
// --- about end ---
package org.aristonis.diwan.collection.external;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import org.aristonis.diwan.collection.AbstractEnumerableList;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.json.StrictJsonEncoder;
import org.aristonis.diwan.contracts.support.JsonEncoder;
import org.junit.jupiter.api.Test;

class ExternalJsonTest {

    private static final class NineList extends AbstractEnumerableList<Integer> {

        @Override
        public Integer get(int index) {
            return 9;
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public String toJson(JsonEncoder encoder) {
            return "[9]";
        }
    }

    @Test
    void toJsonWritesScriptClosingTextRawBecauseTheTextIsDataNotHtml() {
        EnumerableList<String> list = EnumerableList.make("</script><!--");

        String json = list.toJson();

        assertEquals("[\"</script><!--\"]", json);
    }

    @Test
    void encodePrettyKeepsNestedListCompact() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("inner", EnumerableList.make(1, 2));

        String pretty = new StrictJsonEncoder().encodePretty(map);

        assertEquals("{\n  \"inner\": [1,2]\n}", pretty);
    }

    @Test
    void encodePrettyWritesUserSubclassThroughItsToJsonOverride() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nine", new NineList());

        String pretty = new StrictJsonEncoder().encodePretty(map);

        assertEquals("{\n  \"nine\": [9]\n}", pretty);
    }

    @Test
    void toJsonWithNewStrictJsonEncoderMatchesDefaultToJson() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3);
        JsonEncoder encoder = new StrictJsonEncoder();

        assertEquals(list.toJson(), list.toJson(encoder));
    }
}
