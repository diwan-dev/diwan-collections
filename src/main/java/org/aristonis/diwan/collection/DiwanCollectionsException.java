// --- about start ---
// desc: Root exception for every error the collections package throws on purpose.
// outline: abstract class; protected constructors (without and with a cause)
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.Map;
import org.aristonis.diwan.contracts.error.DiwanException;

/**
 * Root of every error the collections package throws on purpose.
 *
 * <p>The error code and the context map come from {@link DiwanException}. The list of codes lives
 * in {@link DiwanCollectionsErrorCode}.
 *
 * <p>The class is abstract and is never thrown directly. Each code has its own subclass in
 * {@code org.aristonis.diwan.collection.exception}. Application code catches this class or a
 * subclass; it never builds one.
 */
public abstract class DiwanCollectionsException extends DiwanException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param code the code that names the error
     * @param message the human-readable description, without row values or user data
     * @param context the values the code declares, keyed by name
     * @throws NullPointerException if an argument, a context key or a context value is
     *     {@code null}
     * @throws IllegalArgumentException if the context keys differ from the keys of
     *     {@code code}
     */
    protected DiwanCollectionsException(
            DiwanCollectionsErrorCode code, String message, Map<String, Object> context) {
        super(code, message, context);
    }

    /**
     * Creates the exception with a cause.
     *
     * @param code the code that names the error
     * @param message the human-readable description, without row values or user data
     * @param context the values the code declares, keyed by name
     * @param cause the failure that led to this one, or {@code null} for none
     * @throws NullPointerException if {@code code}, {@code message}, {@code context}, or a
     *     context key or value is {@code null}
     * @throws IllegalArgumentException if the context keys differ from the keys of
     *     {@code code}
     */
    protected DiwanCollectionsException(
            DiwanCollectionsErrorCode code, String message, Map<String, Object> context,
            Throwable cause) {
        super(code, message, context, cause);
    }
}
