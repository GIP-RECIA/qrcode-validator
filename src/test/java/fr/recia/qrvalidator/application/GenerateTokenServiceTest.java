package fr.recia.qrvalidator.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import fr.recia.qrvalidator.domain.model.Token;
import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.domain.port.out.AuditLog;
import fr.recia.qrvalidator.domain.port.out.QrTokenStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import fr.recia.qrvalidator.domain.model.ConfirmationCode;
import fr.recia.qrvalidator.infrastructure.config.QrvProperties;
import fr.recia.qrvalidator.infrastructure.metrics.QrMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

@ExtendWith(MockitoExtension.class)
class GenerateTokenServiceTest {

    @Mock QrTokenStore store;
    @Mock AuditLog auditLog;
    QrvProperties properties;
    QrMetrics metrics = new QrMetrics(new SimpleMeterRegistry());

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        properties = new QrvProperties();
        properties.getToken().setLength(64);
        properties.getToken().setTtlSeconds(120);
    }

    @Test
    void casNominalGenereStockeEtAudite() {
        GenerateTokenService service = new GenerateTokenService(store, auditLog, properties, metrics);
        var result = service.execute(new Uid("jdupont"));

        assertEquals(64, result.token().length());
        assertEquals(4, result.code().length());
        assertEquals(120, result.expiresIn());
        assertTrue(result.token().chars().allMatch(c -> Token.ALPHABET.indexOf(c) >= 0));
        assertTrue(result.code().chars().allMatch(c -> ConfirmationCode.ALPHABET.indexOf(c) >= 0));

        ArgumentCaptor<Token> tokenCap = ArgumentCaptor.forClass(Token.class);
        ArgumentCaptor<ConfirmationCode> codeCap = ArgumentCaptor.forClass(ConfirmationCode.class);
        verify(store).save(tokenCap.capture(), eq(new Uid("jdupont")), codeCap.capture(), eq(120));
        assertEquals(result.token(), tokenCap.getValue().value());
        assertEquals(result.code(), codeCap.getValue().value()); // stocke le code, hash calcule dans save
        verify(auditLog).recordCreation(new Uid("jdupont"));
    }

    @Test
    void tokensDifferentsALaSuite() {
        GenerateTokenService service = new GenerateTokenService(store, auditLog, properties, metrics);
        var a = service.execute(new Uid("u1"));
        var b = service.execute(new Uid("u2"));
        assertNotEquals(a.token(), b.token());
    }
}
