// --- about start ---
// desc: Module descriptor: exports the collection package and requires diwan-contracts
//   transitively.
// --- about end ---
/**
 * Diwan Collections provides read-only sequences and lists that convert to JDK collections.
 *
 * <p>The module depends on the JDK and org.aristonis.diwan.contracts.
 */
module org.aristonis.diwan.collection {
    requires transitive org.aristonis.diwan.contracts;
    exports org.aristonis.diwan.collection;
}
