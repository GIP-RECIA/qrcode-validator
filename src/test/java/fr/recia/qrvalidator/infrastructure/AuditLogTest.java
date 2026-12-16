package fr.recia.qrvalidator.infrastructure;

import static org.junit.jupiter.api.Assertions.*;
import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.infrastructure.audit.AuditLogFile;
import fr.recia.qrvalidator.infrastructure.config.QrvProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuditLogTest {

    @TempDir Path dir;

    @Test
    void ecritUidEtTimestampSansToken() throws Exception {
        QrvProperties props = new QrvProperties();
        props.getAudit().setFile(dir.resolve("audit.jsonl").toString());
        AuditLogFile audit = new AuditLogFile(props, Clock.systemUTC());
        audit.recordCreation(new Uid("jdupont"));

        String content = Files.readString(dir.resolve("audit.jsonl"));
        assertTrue(content.contains("jdupont"));
        assertTrue(content.contains("qr.created"));
        assertTrue(content.contains("\"ts\""));
        assertFalse(content.toLowerCase().contains("token"));
    }
}
