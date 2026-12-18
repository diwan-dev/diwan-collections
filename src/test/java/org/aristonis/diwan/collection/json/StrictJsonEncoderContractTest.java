// --- about start ---
// desc: Runs the contracts JsonEncoderContract kit on StrictJsonEncoder, the locale check alone.
// outline: verifyAllRulesPass, localeCheckPassesAlone
// --- about end ---
package org.aristonis.diwan.collection.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.aristonis.diwan.contracts.testing.ContractCheck;
import org.aristonis.diwan.contracts.testing.support.JsonEncoderContract;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

class StrictJsonEncoderContractTest {

    private static final String LOCALE_CHECK = "encoder.locale.numbersAndEscapesIgnoreLocale";

    private static JsonEncoderContract kit() {
        return new JsonEncoderContract(StrictJsonEncoder::new);
    }

    @Test
    void verifyAllRulesPass() {
        kit().verifyAll();
    }

    @Test
    @ResourceLock(Resources.LOCALE)
    void localeCheckPassesAlone() {
        List<String> failures = new ArrayList<>();
        int ran = 0;
        for (ContractCheck check : kit().checks()) {
            if (!LOCALE_CHECK.equals(check.name())) {
                continue;
            }
            ran++;
            try {
                check.run();
            } catch (AssertionError e) {
                failures.add(check.name() + ": " + e.getMessage());
            }
        }
        assertEquals(1, ran, "the locale check must exist in the kit");
        assertEquals(new ArrayList<String>(), failures, "failed locale checks: " + failures);
    }
}
