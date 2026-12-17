// --- about start ---
// desc: Signals that {@code getAs} found a value whose type is not the requested type.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;

/**
 * Signals that {@code getAs} found a value whose type is not the requested type.
 *
 * <p>Its error code is {@link DiwanCollectionsErrorCode#PATH_VALUE_TYPE_MISMATCH}
 * and its context holds the keys {@code member},
 * {@code expected} and {@code actual}: the operation name and the class names of the requested
 * type and of the value found.
 */
public final class DiwanCollectionsPathValueTypeMismatchException
        extends DiwanCollectionsException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for the given context.
     *
     * @param member the name of the operation that read the value
     * @param expected the requested type
     * @param actual the type of the value found at the path
     * @throws NullPointerException if member, expected or actual is {@code null}
     */
    public DiwanCollectionsPathValueTypeMismatchException(
            String member, Class<?> expected, Class<?> actual) {
        super(DiwanCollectionsErrorCode.PATH_VALUE_TYPE_MISMATCH,
                member + " value is " + actual.getName() + ", expected "
                        + expected.getName(),
                ExceptionContext.of("member", member, "expected", expected.getName(),
                        "actual", actual.getName()));
    }
}
