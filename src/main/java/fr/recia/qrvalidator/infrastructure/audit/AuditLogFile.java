package fr.recia.qrvalidator.infrastructure.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.domain.port.out.AuditLog;
import fr.recia.qrvalidator.infrastructure.config.QrvProperties;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

/** Audit JSONL : uid en clair + timestamp, JAMAIS le token (RM-07 / ADR-006).
 *  Rotation quotidienne : audit.jsonl devient audit-AAAA-MM-JJ.jsonl au
 *  changement de jour ; les archives de plus de retention-days sont purgees. */
@Component
public class AuditLogFile implements AuditLog {

    private final Path file;
    private final int retentionDays;
    private final Clock clock;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Object lock = new Object();
    private LocalDate currentDate;

    public AuditLogFile(QrvProperties properties, Clock clock) {
        this.file = Path.of(properties.getAudit().getFile());
        this.retentionDays = properties.getAudit().getRetentionDays();
        this.clock = clock;
        this.currentDate = LocalDate.now(clock);
    }

    @Override
    public void recordCreation(Uid uid) {
        write("qr.created", node -> node.put("uid", uid.value()));
    }
    private void write(String event, Consumer<ObjectNode> fields) {
        ObjectNode node = mapper.createObjectNode();
        node.put("ts", Instant.now(clock).toString());
        node.put("event", event);
        fields.accept(node);
        String line = node.toString();
        synchronized (lock) {
            try {
                rotateIfNeeded();
                Path parent = file.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                Files.writeString(file, line + System.lineSeparator(),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                throw new IllegalStateException("Audit log indisponible", e);
            }
        }
    }

    /** Renomme le fichier courant en archive datee si son dernier jour
     *  d'ecriture ne correspond plus a aujourd'hui, puis purge les archives
     *  plus vieilles que retentionDays. */
    private void rotateIfNeeded() throws IOException {
        LocalDate today = LocalDate.now(clock);
        if (!today.equals(currentDate)) {
            archiveCurrentFile(currentDate);
            purgeExpiredSafely(today);
            currentDate = today;
        }
        if (!Files.exists(file)) {
            return;
        }
        LocalDate fileDate = Files.getLastModifiedTime(file).toInstant()
                .atZone(ZoneOffset.UTC).toLocalDate();
        if (fileDate.equals(today)) {
            return;
        }
        archiveCurrentFile(fileDate);
        purgeExpiredSafely(today);
    }

    private void archiveCurrentFile(LocalDate archiveDate) throws IOException {
        if (!Files.exists(file)) {
            return;
        }
        Path rotated = file.resolveSibling(rotatedName(archiveDate));
        try {
            Files.move(file, rotated);
        } catch (FileAlreadyExistsException e) {
            // Rotation concurrente/deja faite : on conserve l'archive existante.
        }
    }

    private void purgeExpiredSafely(LocalDate today) {
        try {
            purgeExpired(today);
        } catch (IOException ignored) {
            // La purge ne doit pas bloquer l'audit ; le fichier courant reste ecrit.
        }
    }

    private String rotatedName(LocalDate date) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        return stem + "-" + date + ext;
    }

    /** Supprime les archives stem-AAAA-MM-JJ.ext plus vieilles que retentionDays. */
    private void purgeExpired(LocalDate today) throws IOException {
        if (retentionDays <= 0 || file.getParent() == null || !Files.exists(file.getParent())) {
            return;
        }
        LocalDate cutoff = today.minusDays(retentionDays);
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        String prefix = stem + "-";
        try (var stream = Files.list(file.getParent())) {
            for (Path candidate : stream.toList()) {
                String candidateName = candidate.getFileName().toString();
                if (!candidateName.startsWith(prefix) || !candidateName.endsWith(ext)
                        || candidateName.length() <= prefix.length() + ext.length()) {
                    continue;
                }
                String datePart = candidateName.substring(prefix.length(),
                        candidateName.length() - ext.length());
                try {
                    LocalDate archiveDate = LocalDate.parse(datePart);
                    if (archiveDate.isBefore(cutoff)) {
                        Files.deleteIfExists(candidate);
                    }
                } catch (java.time.format.DateTimeParseException ignored) {
                    // nom non conforme : conserve
                }
            }
        }
    }
}
