// --- about start ---
// desc: Package doc: the six root types of the collection library and where the other parts live.
// --- about end ---
/**
 * Read-only sequences and keyed maps that turn into JDK collections.
 *
 * <p>The root package holds six types. {@link Enumerable} is the read-only sequence contract with
 * the ordered operations; {@link EnumerableList} is its list form. {@link EnumerableMap} is the
 * read-only keyed map with the same ordered operations. {@link SortDirection} names the sort
 * order. {@link DiwanCollectionsException} and {@link DiwanCollectionsErrorCode} carry the errors
 * of the library.
 *
 * <p>The other parts sit in sub-packages: {@code org.aristonis.diwan.collection.exception}
 * holds the not-found and multiple-match errors, {@code org.aristonis.diwan.collection.list}
 * the base class for your own lists and the partition result,
 * {@code org.aristonis.diwan.collection.path} the dotted-path helpers over nested maps and lists,
 * and
 * {@code org.aristonis.diwan.collection.json} the JSON writer behind toJson and toPrettyJson.
 * The package depends on the JDK and {@code org.aristonis.diwan.contracts} only. It has no
 * dependency on the database packages, so any module can use its types without pulling in a
 * connection or a query builder.
 */
package org.aristonis.diwan.collection;
