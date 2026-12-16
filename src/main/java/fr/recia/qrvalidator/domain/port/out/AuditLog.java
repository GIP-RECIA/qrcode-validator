package fr.recia.qrvalidator.domain.port.out;

import fr.recia.qrvalidator.domain.model.Uid;

/** Port d'audit transverse — uid en clair + timestamp, JAMAIS le token (RM-07). */
public interface AuditLog {
    void recordCreation(Uid uid);
}
