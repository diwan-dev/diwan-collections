// --- about start ---
// desc: Tests EnumerableMap equals, hashCode and toString against java.util maps.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class EnumerableMapEqualityTest {

    private static Map<String, Integer> linked() {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("a", 1);
        m.put("b", 2);
        return m;
    }

    private static Map<String, Integer> hashed() {
        return new HashMap<>(linked());
    }

    private static Map<String, Integer> tree() {
        return new TreeMap<>(linked());
    }

    private static Map<String, Integer> nullable() {
        Map<String, Integer> m = new HashMap<>();
        m.put(null, null);
        m.put("a", 1);
        return m;
    }

    @Test
    void ofEqualsLinkedHashMapBothWays() {
        Map<String, Integer> source = linked();
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        assertTrue(map.equals(source));
        assertTrue(source.equals(map));
    }

    @Test
    void ofEqualsHashMapBothWays() {
        Map<String, Integer> source = hashed();
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        assertTrue(map.equals(source));
        assertTrue(source.equals(map));
    }

    @Test
    void ofEqualsTreeMapBothWays() {
        Map<String, Integer> source = tree();
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        assertTrue(map.equals(source));
        assertTrue(source.equals(map));
    }

    @Test
    void ofEqualsEmptyMapBothWays() {
        Map<String, Integer> source = Collections.emptyMap();
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        assertTrue(map.equals(source));
        assertTrue(source.equals(map));
    }

    @Test
    void adoptEqualsLinkedHashMapBothWays() {
        Map<String, Integer> source = linked();
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(source);

        assertTrue(map.equals(source));
        assertTrue(source.equals(map));
    }

    @Test
    void adoptEqualsHashMapBothWays() {
        Map<String, Integer> source = hashed();
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(source);

        assertTrue(map.equals(source));
        assertTrue(source.equals(map));
    }

    @Test
    void adoptEqualsTreeMapBothWays() {
        Map<String, Integer> source = tree();
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(source);

        assertTrue(map.equals(source));
        assertTrue(source.equals(map));
    }

    @Test
    void adoptEqualsEmptyMapBothWays() {
        Map<String, Integer> source = Collections.emptyMap();
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(source);

        assertTrue(map.equals(source));
        assertTrue(source.equals(map));
    }

    @Test
    void ofAndAdoptOfSameMapAreEqualBothWays() {
        Map<String, Integer> source = linked();
        EnumerableMap<String, Integer> copied = EnumerableMap.of(source);
        EnumerableMap<String, Integer> adopted = EnumerableMap.adopt(source);

        assertTrue(copied.equals(adopted));
        assertTrue(adopted.equals(copied));
    }

    @Test
    void hashCodeMatchesLinkedHashMap() {
        Map<String, Integer> source = linked();

        assertEquals(source.hashCode(), EnumerableMap.of(source).hashCode());
        assertEquals(source.hashCode(), EnumerableMap.adopt(source).hashCode());
    }

    @Test
    void hashCodeMatchesHashMap() {
        Map<String, Integer> source = hashed();

        assertEquals(source.hashCode(), EnumerableMap.of(source).hashCode());
        assertEquals(source.hashCode(), EnumerableMap.adopt(source).hashCode());
    }

    @Test
    void hashCodeMatchesTreeMap() {
        Map<String, Integer> source = tree();

        assertEquals(source.hashCode(), EnumerableMap.of(source).hashCode());
        assertEquals(source.hashCode(), EnumerableMap.adopt(source).hashCode());
    }

    @Test
    void hashCodeMatchesEmptyMap() {
        Map<String, Integer> source = Collections.emptyMap();

        assertEquals(source.hashCode(), EnumerableMap.of(source).hashCode());
        assertEquals(source.hashCode(), EnumerableMap.adopt(source).hashCode());
    }

    @Test
    void toStringMatchesEqualLinkedHashMap() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(linked());

        assertEquals("{a=1, b=2}", map.toString());
        assertEquals(linked().toString(), map.toString());
    }

    @Test
    void toStringOfAdoptedMatchesEqualLinkedHashMap() {
        EnumerableMap<String, Integer> map = EnumerableMap.adopt(linked());

        assertEquals(linked().toString(), map.toString());
    }

    @Test
    void toStringMatchesSourceHashMap() {
        Map<String, Integer> source = hashed();

        assertEquals(source.toString(), EnumerableMap.of(source).toString());
        assertEquals(source.toString(), EnumerableMap.adopt(source).toString());
    }

    @Test
    void toStringMatchesSourceTreeMap() {
        Map<String, Integer> source = tree();

        assertEquals(source.toString(), EnumerableMap.of(source).toString());
    }

    @Test
    void toStringOfEmptyMapIsBraces() {
        assertEquals("{}", EnumerableMap.empty().toString());
        assertEquals("{}", EnumerableMap.of(Collections.emptyMap()).toString());
        assertEquals("{}", EnumerableMap.adopt(Collections.emptyMap()).toString());
    }

    @Test
    void nullKeyAndNullValueAppearInToString() {
        Map<String, Integer> source = nullable();

        String text = EnumerableMap.of(source).toString();

        assertTrue(text.contains("null=null"));
        assertEquals(source.toString(), text);
    }

    @Test
    void nullKeyAndNullValueHashCodeMatchesHashMap() {
        Map<String, Integer> source = nullable();

        assertEquals(source.hashCode(), EnumerableMap.of(source).hashCode());
        assertEquals(source.hashCode(), EnumerableMap.adopt(source).hashCode());
    }

    @Test
    void nullKeyAndNullValueMapsAreEqualBothWays() {
        Map<String, Integer> source = nullable();
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);

        assertTrue(map.equals(source));
        assertTrue(source.equals(map));
    }

    @Test
    void sameEntriesInDifferentOrderAreEqual() {
        Map<String, Integer> reversed = new LinkedHashMap<>();
        reversed.put("b", 2);
        reversed.put("a", 1);

        EnumerableMap<String, Integer> map = EnumerableMap.of(linked());

        assertTrue(map.equals(reversed));
        assertTrue(EnumerableMap.of(reversed).equals(map));
        assertEquals(map.hashCode(), EnumerableMap.of(reversed).hashCode());
    }

    @Test
    void differentValueIsNotEqual() {
        Map<String, Integer> other = linked();
        other.put("b", 3);

        assertFalse(EnumerableMap.of(linked()).equals(other));
        assertFalse(EnumerableMap.of(other).equals(linked()));
    }

    @Test
    void differentSizeIsNotEqual() {
        Map<String, Integer> bigger = linked();
        bigger.put("c", 3);

        assertFalse(EnumerableMap.of(linked()).equals(bigger));
        assertFalse(EnumerableMap.of(bigger).equals(linked()));
    }

    @Test
    void emptyIsNotEqualToNonEmpty() {
        assertFalse(EnumerableMap.empty().equals(linked()));
        assertFalse(EnumerableMap.of(linked()).equals(Collections.emptyMap()));
    }

    @Test
    void equalsNullIsFalse() {
        assertFalse(EnumerableMap.of(linked()).equals(null));
    }

    @Test
    void equalsNonMapObjectIsFalse() {
        Object list = Arrays.asList("a", "b");

        assertFalse(EnumerableMap.of(linked()).equals(list));
    }

    @Test
    void equalsItselfIsTrue() {
        EnumerableMap<String, Integer> map = EnumerableMap.of(linked());

        assertTrue(map.equals(map));
    }

    @Test
    void equalMapsCollapseInHashSet() {
        Set<Object> set = new HashSet<>();

        set.add(EnumerableMap.of(linked()));
        set.add(EnumerableMap.adopt(hashed()));

        assertEquals(1, set.size());
    }

    @Test
    void mapIsFoundInHashSetHoldingEqualJdkMap() {
        Set<Object> set = new HashSet<>();
        set.add(linked());

        assertTrue(set.contains(EnumerableMap.of(linked())));
    }
}
