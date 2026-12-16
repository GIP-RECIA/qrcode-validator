package fr.recia.qrvalidator.infrastructure.audit;

import static org.junit.jupiter.api.Assertions.*;

import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.infrastructure.config.QrvProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuditLogFileTest {

    @TempDir
    Path tempDir;

    @Test
    void ecritUneLigneJsonlSansToken() throws Exception {
        Path file = tempDir.resolve("audit.jsonl");
        QrvProperties props = new QrvProperties();
        props.getAudit().setFile(file.toString());
        props.getAudit().setRetentionDays(365);
        AuditLogFile audit = new AuditLogFile(props, Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC));

        audit.recordCreation(new Uid("jdupont"));

        List<String> lines = Files.readAllLines(file);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("\"event\":\"qr.created\""));
        assertTrue(lines.get(0).contains("\"uid\":\"jdupont\""));
        assertFalse(lines.get(0).contains("token"));
    }

    @Test
    void rotationChangeDeJourEtConserveArchive() throws Exception {
        Path file = tempDir.resolve("audit.jsonl");
        QrvProperties props = new QrvProperties();
        props.getAudit().setFile(file.toString());
        props.getAudit().setRetentionDays(365);

        AuditLogFile day1 = new AuditLogFile(props, Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC));
        day1.recordCreation(new Uid("u1"));

        AuditLogFile day2 = new AuditLogFile(props, Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneOffset.UTC));
        day2.recordCreation(new Uid("u2"));

        assertTrue(Files.exists(file));
        assertTrue(Files.exists(tempDir.resolve("audit-2026-12-16.jsonl")));
        List<String> current = Files.readAllLines(file);
        assertEquals(1, current.size());
        assertTrue(current.get(0).contains("\"uid\":\"u2\""));
    }
}
