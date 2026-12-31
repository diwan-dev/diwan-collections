// --- about start ---
// desc: Module descriptor: exports the root, exception, json, list and path packages and
//   requires diwan-contracts transitively; the internal package is not exported.
// --- about end ---
/**
 * Diwan Collections provides read-only sequences and lists that convert to JDK collections.
 *
 * <p>The module depends on the JDK and org.aristonis.diwan.contracts. It exports
 * org.aristonis.diwan.collection (the main types), .exception (the errors callers catch by
 * type), .list (the base class for your own lists), .path (the Arr path helpers) and .json (the
 * strict JSON writer, which imports only the JDK and org.aristonis.diwan.contracts). The
 * .internal package is not exported.
 */
module org.aristonis.diwan.collection {
    requires transitive org.aristonis.diwan.contracts;
    exports org.aristonis.diwan.collection;
    exports org.aristonis.diwan.collection.exception;
    exports org.aristonis.diwan.collection.json;
    exports org.aristonis.diwan.collection.list;
    exports org.aristonis.diwan.collection.path;
}
