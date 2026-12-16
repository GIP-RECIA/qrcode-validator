package fr.recia.qrvalidator.domain.model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ConfirmationCodeTest {

    @Test
    void rejetteLongueurIncorrecte() {
        assertThrows(IllegalArgumentException.class, () -> new ConfirmationCode("ABC"));
        assertThrows(IllegalArgumentException.class, () -> new ConfirmationCode("ABCDE"));
    }

    @Test
    void rejetteCaracteresAmbigus() {
        // 0, O, 1, I, L exclus de l'alphabet
        for (String bad : new String[]{"0BCD", "OBCD", "1BCD", "IBCD", "LBCD", "AB1D", "A0CD"}) {
            assertThrows(IllegalArgumentException.class, () -> new ConfirmationCode(bad), bad);
        }
    }

    @Test
    void hashStableEtDistinctDuClair() {
        ConfirmationCode code = new ConfirmationCode("AB23");
        String hash = code.hash();
        assertEquals(64, hash.length()); // SHA-256 hex
        assertNotEquals("A1B2", hash);
        assertEquals(hash, code.hash());
        assertTrue(code.matchesHash(hash));
        assertFalse(code.matchesHash(new ConfirmationCode("K7M2").hash()));
    }
}
