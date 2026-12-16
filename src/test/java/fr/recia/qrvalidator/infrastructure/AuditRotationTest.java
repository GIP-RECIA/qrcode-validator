package fr.recia.qrvalidator.infrastructure;

import static org.junit.jupiter.api.Assertions.*;
import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.infrastructure.audit.AuditLogFile;
import fr.recia.qrvalidator.infrastructure.config.QrvProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuditRotationTest {

    @TempDir Path dir;

    private QrvProperties props() {
        QrvProperties props = new QrvProperties();
        props.getAudit().setFile(dir.resolve("audit.jsonl").toString());
        props.getAudit().setRetentionDays(365);
        return props;
    }

    private static Clock fixed(String iso) {
        return Clock.fixed(Instant.parse(iso), ZoneOffset.UTC);
    }

    private static void setMtime(Path file, String iso) throws Exception {
        Files.setLastModifiedTime(file, FileTime.from(Instant.parse(iso)));
    }

    @Test
    void memeJourPasDeRotation() throws Exception {
        QrvProperties props = props();
        AuditLogFile audit = new AuditLogFile(props, fixed("2026-01-10T10:00:00Z"));

        audit.recordCreation(new Uid("alice"));
        setMtime(dir.resolve("audit.jsonl"), "2026-01-10T12:00:00Z");
        audit.recordCreation(new Uid("bob"));

        assertFalse(Files.exists(dir.resolve("audit-2026-01-10.jsonl")));
        String content = Files.readString(dir.resolve("audit.jsonl"));
        assertTrue(content.contains("alice"));
        assertTrue(content.contains("bob"));
    }

    @Test
    void changementDeJourArchiveEtReprend() throws Exception {
        QrvProperties props = props();
        Path file = dir.resolve("audit.jsonl");

        new AuditLogFile(props, fixed("2026-01-10T10:00:00Z")).recordCreation(new Uid("alice"));
        setMtime(file, "2026-01-10T23:59:00Z");

        new AuditLogFile(props, fixed("2026-01-11T00:01:00Z")).recordCreation(new Uid("bob"));

        Path archive = dir.resolve("audit-2026-01-10.jsonl");
        assertTrue(Files.exists(archive));
        assertTrue(Files.readString(archive).contains("alice"));
        String current = Files.readString(file);
        assertTrue(current.contains("bob"));
        assertFalse(current.contains("alice"));
    }

    @Test
    void purgeArchivesPlusVieillesQueRetention() throws Exception {
        QrvProperties props = props();
        Path file = dir.resolve("audit.jsonl");

        Files.writeString(dir.resolve("audit-2020-01-01.jsonl"), "expire");
        Files.writeString(dir.resolve("audit-2025-12-01.jsonl"), "conserve");
        Files.writeString(dir.resolve("audit-pasuneDate.jsonl"), "conserve");
        Files.writeString(file, "courant");
        setMtime(file, "2026-01-10T20:00:00Z");

        new AuditLogFile(props, fixed("2026-01-11T08:00:00Z")).recordCreation(new Uid("carol"));

        assertFalse(Files.exists(dir.resolve("audit-2020-01-01.jsonl")));
        assertTrue(Files.exists(dir.resolve("audit-2025-12-01.jsonl")));
        assertTrue(Files.exists(dir.resolve("audit-pasuneDate.jsonl")));
        assertTrue(Files.exists(dir.resolve("audit-2026-01-10.jsonl")));
        assertTrue(Files.readString(file).contains("carol"));
    }

    @Test
    void retentionNulleDesactiveLaPurge() throws Exception {
        QrvProperties props = props();
        props.getAudit().setRetentionDays(0);
        Path file = dir.resolve("audit.jsonl");

        Files.writeString(dir.resolve("audit-2010-01-01.jsonl"), "vieux");
        Files.writeString(file, "courant");
        setMtime(file, "2026-01-10T20:00:00Z");

        new AuditLogFile(props, fixed("2026-01-11T08:00:00Z")).recordCreation(new Uid("dan"));

        assertTrue(Files.exists(dir.resolve("audit-2010-01-01.jsonl")));
    }
}
