package fr.recia.qrvalidator.domain.model;

/** Jeton aleatoire de connexion QR — 64 caracteres minimum, alphabet alphanumerique. */
public record Token(String value) {
    public static final int MIN_LENGTH = 64;
    public static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    public Token {
        if (value == null || value.length() < MIN_LENGTH || !value.chars().allMatch(c -> ALPHABET.indexOf(c) >= 0)) {
            throw new IllegalArgumentException("Token invalide");
        }
    }

    public String key() {
        return "qr:token:" + value;
    }
}
