package fr.recia.qrvalidator.domain.model;

/** Identifiant utilisateur metier fourni par MCE a la generation. */
public record Uid(String value) {
    public static final int MAX_LENGTH = 256;

    public Uid {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("uid manquant");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("uid trop long");
        }
        value = trimmed;
    }

    /** Index uid -> token actif (un seul token actif par uid). */
    public String activeTokenIndexKey() {
        return "qr:uid:" + value;
    }
}
