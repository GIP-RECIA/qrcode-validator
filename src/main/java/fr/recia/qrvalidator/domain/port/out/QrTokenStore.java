package fr.recia.qrvalidator.domain.port.out;

import fr.recia.qrvalidator.domain.model.ConfirmationCode;
import fr.recia.qrvalidator.domain.model.Token;
import fr.recia.qrvalidator.domain.model.Uid;

/** Port de persistance de la session QR (implementation Redis). */
public interface QrTokenStore {
    /** Stocke le couple token/uid/codeHash avec TTL. attempts demarre a 0. */
    void save(Token token, Uid uid, ConfirmationCode code, int ttlSeconds);
}
