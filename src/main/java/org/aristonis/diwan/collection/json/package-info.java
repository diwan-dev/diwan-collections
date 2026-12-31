// --- about start ---
// desc: Package doc: the strict JSON writer and what belongs in the json package.
// --- about end ---
/**
 * The built-in strict JSON writer for the value types of the Diwan libraries.
 *
 * <p>{@link org.aristonis.diwan.collection.json.StrictJsonEncoder} is the public entry point. It
 * writes a closed set of values (null, strings, booleans, numbers, string-keyed maps, lists, and
 * the {@code Jsonable} and {@code Arrayable} contracts) and refuses everything else with a
 * contract error. It never parses text and never uses reflection.
 *
 * <p>The package depends on the JDK and {@code org.aristonis.diwan.contracts} only. The boundary
 * is one way: nothing in it imports the collection types, so the package can move to its own
 * module later. The other classes here are package-private helpers of the writer and are not
 * part of the API.
 */
package org.aristonis.diwan.collection.json;
