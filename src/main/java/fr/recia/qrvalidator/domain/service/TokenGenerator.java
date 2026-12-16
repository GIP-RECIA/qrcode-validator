package fr.recia.qrvalidator.domain.service;

import fr.recia.qrvalidator.domain.model.Token;
import java.security.SecureRandom;

/** Generation cryptographiquement sure du qr_token. */
public final class TokenGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();

    private TokenGenerator() {}

    public static Token generate(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(Token.ALPHABET.charAt(RANDOM.nextInt(Token.ALPHABET.length())));
        }
        return new Token(sb.toString());
    }
}
