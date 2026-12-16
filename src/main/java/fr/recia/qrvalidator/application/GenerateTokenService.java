package fr.recia.qrvalidator.application;

import fr.recia.qrvalidator.domain.model.ConfirmationCode;
import fr.recia.qrvalidator.domain.model.Token;
import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.domain.port.in.GenerateTokenUseCase;
import fr.recia.qrvalidator.domain.port.out.AuditLog;
import fr.recia.qrvalidator.domain.port.out.QrTokenStore;
import fr.recia.qrvalidator.domain.service.ConfirmationCodeGenerator;
import fr.recia.qrvalidator.domain.service.TokenGenerator;
import fr.recia.qrvalidator.infrastructure.config.QrvProperties;
import fr.recia.qrvalidator.infrastructure.metrics.QrMetrics;
import org.springframework.stereotype.Service;

@Service
public class GenerateTokenService implements GenerateTokenUseCase {

    private final QrTokenStore store;
    private final AuditLog auditLog;
    private final QrMetrics metrics;
    private final int tokenLength;
    private final int ttlSeconds;

    public GenerateTokenService(QrTokenStore store, AuditLog auditLog, QrvProperties properties, QrMetrics metrics) {
        this.store = store;
        this.auditLog = auditLog;
        this.metrics = metrics;
        this.tokenLength = properties.getToken().getLength();
        this.ttlSeconds = properties.getToken().getTtlSeconds();
    }

    @Override
    public GeneratedToken execute(Uid uid) {
        Token token = TokenGenerator.generate(tokenLength);
        ConfirmationCode code = ConfirmationCodeGenerator.generate();
        store.save(token, uid, code, ttlSeconds);
        auditLog.recordCreation(uid);
        metrics.generateSuccess();
        return new GeneratedToken(token.value(), code.value(), ttlSeconds);
    }
}
