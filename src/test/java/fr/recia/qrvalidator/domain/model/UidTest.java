package fr.recia.qrvalidator.domain.model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class UidTest {

    @Test
    void rejetteNullEtVide() {
        assertThrows(IllegalArgumentException.class, () -> new Uid(null));
        assertThrows(IllegalArgumentException.class, () -> new Uid(""));
        assertThrows(IllegalArgumentException.class, () -> new Uid("   "));
    }

    @Test
    void trimEtValide() {
        assertEquals("jdupont", new Uid("  jdupont  ").value());
    }

    @Test
    void rejetteTropLong() {
        assertThrows(IllegalArgumentException.class, () -> new Uid("x".repeat(Uid.MAX_LENGTH + 1)));
    }
}
