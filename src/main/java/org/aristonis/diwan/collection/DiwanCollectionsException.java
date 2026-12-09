// --- about start ---
// desc: Root exception for every error the collections package throws on purpose.
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.Map;
import org.aristonis.diwan.contracts.error.DiwanException;

/**
 * Root of every error the collections package throws on purpose.
 *
 * <p>The error code and the context map come from {@link DiwanException}. The list of codes lives
 * in {@link DiwanCollectionsErrorCode}.
 */
public class DiwanCollectionsException extends DiwanException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param code the code that names the error
     * @param message the human-readable description, without row values or user data
     * @param context the values the code declares, keyed by name
     */
    DiwanCollectionsException(
            DiwanCollectionsErrorCode code, String message, Map<String, Object> context) {
        super(code, message, context);
    }
}
