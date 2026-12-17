// --- about start ---
// desc: Test fixture for the exception tests: builds an ordered context map from key and value
//   pairs.
// outline:
//   - ExceptionFixtures.context(Object...): ordered expected context map
// --- about end ---
package org.aristonis.diwan.collection.exception;

import java.util.LinkedHashMap;
import java.util.Map;

final class ExceptionFixtures {

    private ExceptionFixtures() {
    }

    static Map<String, Object> context(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], pairs[i + 1]);
        }
        return map;
    }
}
