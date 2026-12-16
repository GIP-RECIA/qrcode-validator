package fr.recia.qrvalidator.domain.service;

import fr.recia.qrvalidator.domain.model.ConfirmationCode;
import java.security.SecureRandom;

public final class ConfirmationCodeGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();

    private ConfirmationCodeGenerator() {}

    public static ConfirmationCode generate() {
        StringBuilder sb = new StringBuilder(ConfirmationCode.LENGTH);
        for (int i = 0; i < ConfirmationCode.LENGTH; i++) {
            sb.append(ConfirmationCode.ALPHABET.charAt(RANDOM.nextInt(ConfirmationCode.ALPHABET.length())));
        }
        return new ConfirmationCode(sb.toString());
    }
}
