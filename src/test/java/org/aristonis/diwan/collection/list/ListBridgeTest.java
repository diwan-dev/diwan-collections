// --- about start ---
// desc: Tests ListBridge: copy versus no-copy contract, the type checks and the two hooks.
// --- about end ---
package org.aristonis.diwan.collection.list;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.aristonis.diwan.collection.EnumerableList;
import org.junit.jupiter.api.Test;

class ListBridgeTest {

    private static final String HOOK_MARK = "hook:";

    private static final class Hooked extends AbstractEnumerableList<String> {
        private final boolean isNullResult;
        List<String> lastElements;

        Hooked(boolean isNullResult) {
            this.isNullResult = isNullResult;
        }

        @Override
        public String get(int index) {
            throw new IndexOutOfBoundsException();
        }

        @Override
        public int size() {
            return 0;
        }

        @Override
        protected EnumerableList<String> newList(List<String> elements) {
            lastElements = elements;
            return isNullResult ? null : ListBridge.keeping(elements);
        }

        @Override
        protected Object sameness(Object element) {
            return HOOK_MARK + element;
        }
    }

    @Test
    void copyingDoesNotSeeALaterChangeToTheSource() {
        List<String> source = new ArrayList<>(List.of("a", "b"));

        EnumerableList<String> copy = ListBridge.copying(source);
        source.add("c");

        assertEquals(List.of("a", "b"), copy);
        assertTrue(ListBridge.isCopied(copy));
    }

    @Test
    void keepingShowsALaterChangeToTheSource() {
        List<String> source = new ArrayList<>(List.of("a"));

        EnumerableList<String> kept = ListBridge.keeping(source);
        source.add("b");

        assertEquals(List.of("a", "b"), kept);
    }

    @Test
    void adoptingShowsALaterChangeToTheSource() {
        List<String> source = new ArrayList<>(List.of("a"));

        EnumerableList<String> adopted = ListBridge.adopting(source);
        source.add("b");

        assertEquals(List.of("a", "b"), adopted);
        assertFalse(ListBridge.isCopied(adopted));
    }

    @Test
    void keepingNullThrowsWithMessageElements() {
        NullPointerException error =
                assertThrows(NullPointerException.class, () -> ListBridge.keeping(null));

        assertEquals("elements", error.getMessage());
    }

    @Test
    void isCopiedAndIsOwnFollowTheClassOfTheList() {
        Object copied = ListBridge.copying(List.of("a"));
        Object adopted = ListBridge.adopting(new ArrayList<>(List.of("a")));
        Object plain = new ArrayList<>(List.of("a"));

        assertTrue(ListBridge.isCopied(copied));
        assertTrue(ListBridge.isOwn(copied));
        assertFalse(ListBridge.isCopied(adopted));
        assertTrue(ListBridge.isOwn(adopted));
        assertFalse(ListBridge.isCopied(plain));
        assertFalse(ListBridge.isOwn(plain));
        assertFalse(ListBridge.isCopied(null));
        assertFalse(ListBridge.isOwn(null));
    }

    @Test
    void newListOfCallsTheSubclassHook() {
        Hooked source = new Hooked(false);
        List<String> elements = new ArrayList<>(List.of("x"));

        EnumerableList<String> result = ListBridge.newListOf(source, elements);

        assertSame(elements, source.lastElements);
        assertEquals(List.of("x"), result);
    }

    @Test
    void newListOfPassesANullResultThrough() {
        Hooked source = new Hooked(true);

        assertNull(ListBridge.newListOf(source, new ArrayList<>()));
    }

    @Test
    void samenessOfCallsTheSubclassHook() {
        Hooked source = new Hooked(false);

        assertEquals(HOOK_MARK + "k", ListBridge.samenessOf(source, "k"));
    }
}
