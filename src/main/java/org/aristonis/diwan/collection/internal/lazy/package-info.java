// --- about start ---
// desc: The lazy view engine: pass state, pull iterators, sources and steps of a lazy chain, plus the public view, finder and fold entry points.
// --- about end ---
/**
 * The hidden engine of the lazy view.
 *
 * <p>Application code must not use this package. The module does not export it, and its types
 * are package-private except the three public classes the root package calls: {@code LazyView},
 * {@code LazyFinders} and {@code LazyFolds}.
 */
package org.aristonis.diwan.collection.internal.lazy;
