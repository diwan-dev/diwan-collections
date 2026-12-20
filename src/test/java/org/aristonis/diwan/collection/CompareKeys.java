// --- about start ---
// desc: Key types the whereBetween tests share: one counts its compareTo calls, one throws from
//       compareTo.
// outline: Counted, Failing
// --- about end ---
package org.aristonis.diwan.collection;

/**
 * Comparable key types that the list and lazy range tests share. Each test builds its own
 * instances, so no state carries over between tests.
 */
final class CompareKeys {

    private CompareKeys() {}

    /** A key whose compareTo counts its calls. */
    static final class Counted implements Comparable<Counted> {

        private final int value;
        private int compareCalls;

        Counted(int value) {
            this.value = value;
        }

        @Override
        public int compareTo(Counted other) {
            compareCalls++;
            return Integer.compare(value, other.value);
        }

        int compareCalls() {
            return compareCalls;
        }
    }

    /** A key whose compareTo always throws the given failure. */
    static final class Failing implements Comparable<Failing> {

        private final RuntimeException failure;

        Failing(RuntimeException failure) {
            this.failure = failure;
        }

        @Override
        public int compareTo(Failing other) {
            throw failure;
        }
    }
}
