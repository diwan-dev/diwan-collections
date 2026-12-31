// --- about start ---
// desc: Guards that every collections error code has exactly one public final exception class
//   named after it, with one public constructor that yields that code.
// --- about end ---
package org.aristonis.diwan.collection.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Locale;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.junit.jupiter.api.Test;

class ErrorCodeClassTest {

    private static final String PACKAGE = "org.aristonis.diwan.collection.exception.";

    private static String className(DiwanCollectionsErrorCode code) {
        StringBuilder name = new StringBuilder();
        for (String word : code.name().split("_")) {
            name.append(word.charAt(0)).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return PACKAGE + "DiwanCollections" + name + "Exception";
    }

    private static Object sample(Class<?> type) {
        if (type == int.class) {
            return 1;
        }
        if (type == String.class) {
            return "x";
        }
        if (type == List.class) {
            return List.of(1, 2);
        }
        if (type == Class.class) {
            return Object.class;
        }
        if (type == Exception.class || type == Throwable.class) {
            return new Exception("x");
        }
        throw new IllegalStateException("No sample for " + type);
    }

    @Test
    void everyCodeHasOneMatchingExceptionClass() throws Exception {
        for (DiwanCollectionsErrorCode code : DiwanCollectionsErrorCode.values()) {
            Class<?> type = Class.forName(className(code));

            assertTrue(DiwanCollectionsException.class.isAssignableFrom(type), code.name());
            assertTrue(Modifier.isFinal(type.getModifiers()), code.name());
            assertTrue(Modifier.isPublic(type.getModifiers()), code.name());
            assertEquals(1, type.getConstructors().length, code.name());

            Constructor<?> constructor = type.getConstructors()[0];
            Class<?>[] parameters = constructor.getParameterTypes();
            Object[] arguments = new Object[parameters.length];
            for (int i = 0; i < parameters.length; i++) {
                arguments[i] = sample(parameters[i]);
            }
            DiwanCollectionsException error =
                    (DiwanCollectionsException) constructor.newInstance(arguments);

            assertEquals(code, error.errorCode(), code.name());
        }
    }
}
