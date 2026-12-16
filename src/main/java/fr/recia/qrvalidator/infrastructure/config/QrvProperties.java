package fr.recia.qrvalidator.infrastructure.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "qrv")
@Validated
public class QrvProperties {

    @Valid
    private final Auth auth = new Auth();
    private final Token token = new Token();
    private final Audit audit = new Audit();

    public Auth getAuth() { return auth; }
    public Token getToken() { return token; }
    public Audit getAudit() { return audit; }

    public static class Auth {
        @NotBlank
        private String clientId;
        @NotBlank
        private String secret;
        private String previousSecret;
        private List<String> allowedIps = List.of();
        public String getClientId() { return clientId; }
        public void setClientId(String v) { clientId = v; }
        public String getSecret() { return secret; }
        public void setSecret(String v) { secret = v; }
        public String getPreviousSecret() { return previousSecret; }
        public void setPreviousSecret(String v) { previousSecret = v; }
        public List<String> getAllowedIps() { return allowedIps; }
        public void setAllowedIps(List<String> v) { allowedIps = v; }
    }

    public static class Token {
        private int length = 64;
        private int ttlSeconds = 120;
        public int getLength() { return length; }
        public void setLength(int v) { length = v; }
        public int getTtlSeconds() { return ttlSeconds; }
        public void setTtlSeconds(int v) { ttlSeconds = v; }
    }

    public static class Audit {
        private String file = "logs/audit.jsonl";
        private int retentionDays = 365;
        public String getFile() { return file; }
        public void setFile(String v) { file = v; }
        public int getRetentionDays() { return retentionDays; }
        public void setRetentionDays(int v) { retentionDays = v; }
    }
}
