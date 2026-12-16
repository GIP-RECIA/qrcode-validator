package fr.recia.qrvalidator.domain.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Code de confirmation a 4 caracteres — alphabet sans ambiguites (0/O, 1/I/L exclus). */
public record ConfirmationCode(String value) {
    public static final int LENGTH = 4;
    public static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    public ConfirmationCode {
        if (value == null || value.length() != LENGTH || !value.chars().allMatch(c -> ALPHABET.indexOf(c) >= 0)) {
            throw new IllegalArgumentException("Code de confirmation invalide");
        }
    }

    /** Empreinte SHA-256 hex lowercase — jamais le code clair en stockage (ADR-001). */
    public String hash() {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean matchesHash(String storedHash) {
        return MessageDigest.isEqual(
                hash().getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8));
    }
}
