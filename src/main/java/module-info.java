/**
 * Diwan Collections provides read-only sequences and lists that convert to JDK collections.
 *
 * <p>The module depends on the JDK only. The {@code internal} package is not part of the API; it is
 * exported only to the Diwan database modules that build these lists ({@code
 * org.aristonis.diwan.database} and {@code org.aristonis.diwan.database.eloquent}), and a new
 * consumer needs a change here.
 */
// The modules named after "to" are compiled after this one, so javac cannot find them here.
@SuppressWarnings("module")
module org.aristonis.diwan.collection {
    exports org.aristonis.diwan.collection;
    exports org.aristonis.diwan.collection.internal
        to org.aristonis.diwan.database, org.aristonis.diwan.database.eloquent;
}
