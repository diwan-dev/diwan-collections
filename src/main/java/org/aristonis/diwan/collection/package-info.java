// --- about start ---
// desc: Package doc: what belongs in the collection package.
// --- about end ---
/**
 * Generic result contracts: read-only sequences that turn into JDK collections.
 *
 * <p>This package holds {@link org.aristonis.diwan.collection.Enumerable}, the read-only list
 * contract {@link org.aristonis.diwan.collection.EnumerableList}, the keyed read-only map contract
 * {@link org.aristonis.diwan.collection.EnumerableMap}, the base class
 * {@link org.aristonis.diwan.collection.AbstractEnumerableList}, together with the sort direction
 * {@link org.aristonis.diwan.collection.SortDirection} and the partition result
 * {@link org.aristonis.diwan.collection.Partition}, and the static path helpers
 * {@link org.aristonis.diwan.collection.Arr} over nested maps and lists. It depends on the JDK and
 * {@code org.aristonis.diwan.contracts}, and has no dependency on the database packages, so any
 * module can use its types without pulling in the connection or the query builder. It does not
 * hold row types, query types or anything that talks to a database. The built-in JSON writer used
 * by toJson and toPrettyJson lives in {@code org.aristonis.diwan.collection.json}.
 */
package org.aristonis.diwan.collection;
