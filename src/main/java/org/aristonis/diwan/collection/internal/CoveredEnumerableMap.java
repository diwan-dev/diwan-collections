// --- about start ---
// desc: Read-only cover over a map that copies nothing and covers each nested map or list when
//   it is read.
// outline: source, CoveredView
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A read-only map that reads through to a source map and hands out every nested map or list
 * behind a read-only cover.
 *
 * @param <K> the key type
 */
public final class CoveredEnumerableMap<K> extends ReadOnlyEnumerableMap<K, Object> {

    private final Map<K, ?> source;

    /**
     * Creates a cover over a map.
     *
     * @param source the map to read through to
     * @throws NullPointerException if {@code source} is {@code null}
     */
    public CoveredEnumerableMap(Map<K, ?> source) {
        this(new CoveredView<K>(Objects.requireNonNull(source, "source")));
    }

    private CoveredEnumerableMap(CoveredView<K> view) {
        super(view);
        this.source = view.source;
    }

    Map<K, ?> source() {
        return source;
    }

    /** The source with covered values. */
    private static final class CoveredView<K> extends AbstractMap<K, Object> {

        private final Map<K, ?> source;

        CoveredView(Map<K, ?> source) {
            this.source = source;
        }

        // Lookups go to the source so that a comparator map keeps its own key matching.
        @Override
        public Object get(Object key) {
            return Covers.cover(source.get(key));
        }

        @Override
        public boolean containsKey(Object key) {
            return source.containsKey(key);
        }

        @Override
        public int size() {
            return source.size();
        }

        @Override
        public Set<Map.Entry<K, Object>> entrySet() {
            return new AbstractSet<>() {
                @Override
                public Iterator<Map.Entry<K, Object>> iterator() {
                    return coveredEntries(source.entrySet().iterator());
                }

                @Override
                public int size() {
                    return source.size();
                }
            };
        }

        private static <K> Iterator<Map.Entry<K, Object>> coveredEntries(
                Iterator<? extends Map.Entry<K, ?>> entries) {
            return new Iterator<>() {
                @Override
                public boolean hasNext() {
                    return entries.hasNext();
                }

                @Override
                public Map.Entry<K, Object> next() {
                    Map.Entry<K, ?> entry = entries.next();
                    return new SimpleImmutableEntry<>(
                            entry.getKey(), Covers.cover(entry.getValue()));
                }
            };
        }
    }
}
