package fr.recia.qrvalidator.domain.model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class TokenTest {

    @Test
    void rejetteTokenTropCourt() {
        assertThrows(IllegalArgumentException.class, () -> new Token("abc123"));
    }

    @Test
    void rejetteTokenNull() {
        assertThrows(IllegalArgumentException.class, () -> new Token(null));
    }

    @Test
    void rejetteTokenHorsAlphabet() {
        assertThrows(IllegalArgumentException.class,
                () -> new Token("!".repeat(Token.MIN_LENGTH)));
    }

    @Test
    void accepteTokenValide() {
        String v = "a1B2".repeat(16); // 64 chars
        Token t = new Token(v);
        assertEquals(v, t.value());
        assertEquals("qr:token:" + v, t.key());
    }
}
