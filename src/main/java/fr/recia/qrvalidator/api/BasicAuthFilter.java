package fr.recia.qrvalidator.api;

import fr.recia.qrvalidator.infrastructure.config.QrvProperties;
import fr.recia.qrvalidator.infrastructure.metrics.QrMetrics;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Securite sur /api/generate : whitelist IP optionnelle + Basic Auth (secret courant ou precedent pour rotation), comparaison temps constant. */
@Component
public class BasicAuthFilter extends OncePerRequestFilter {

    private final QrvProperties properties;
    private final QrMetrics metrics;

    public BasicAuthFilter(QrvProperties properties, QrMetrics metrics) {
        this.properties = properties;
        this.metrics = metrics;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/generate");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!ipAllowed(request)) {
            metrics.generateRejected("ip_forbidden");
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        List<String> expected = new ArrayList<>();
        String clientId = properties.getAuth().getClientId();
        if (clientId != null && properties.getAuth().getSecret() != null) {
            expected.add(clientId + ":" + properties.getAuth().getSecret());
        }
        String previous = properties.getAuth().getPreviousSecret();
        if (clientId != null && previous != null && !previous.isBlank()) {
            expected.add(clientId + ":" + previous);
        }
        String header = request.getHeader("Authorization");
        boolean ok = false;
        if (header != null && header.startsWith("Basic ")) {
            try {
                String decoded = new String(Base64.getDecoder().decode(header.substring(6)), StandardCharsets.UTF_8);
                byte[] decodedBytes = decoded.getBytes(StandardCharsets.UTF_8);
                for (String cred : expected) {
                    if (MessageDigest.isEqual(decodedBytes, cred.getBytes(StandardCharsets.UTF_8))) {
                        ok = true;
                        break;
                    }
                }
            } catch (IllegalArgumentException ignored) {
                ok = false;
            }
        }
        if (!ok) {
            metrics.generateRejected("unauthorized");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean ipAllowed(HttpServletRequest request) {
        List<String> allowed = properties.getAuth().getAllowedIps();
        if (allowed == null || allowed.isEmpty()) {
            return true;
        }
        String clientIp = clientIp(request);
        for (String rule : allowed) {
            if (rule == null || rule.isBlank()) {
                continue;
            }
            String r = rule.trim();
            if (r.equals(clientIp) || (r.contains("/") && ipv4CidrMatch(clientIp, r))) {
                return true;
            }
        }
        return false;
    }

    /**
     * IP cliente vue par le conteneur. Derriere un proxy de confiance, configurer
     * {@code server.forward-headers-strategy=native|framework} pour que
     * {@code request.getRemoteAddr()} reflète l'IP cliente transmise.
     * On ne lit pas X-Forwarded-For directement pour éviter le spoofing.
     */
    private static String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }

    private static boolean ipv4CidrMatch(String ip, String cidr) {
        String[] parts = cidr.split("/");
        if (parts.length != 2) {
            return false;
        }
        int prefix;
        try {
            prefix = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return false;
        }
        if (prefix < 0 || prefix > 32) {
            return false;
        }
        long ipInt = ipv4ToLong(ip);
        long netInt = ipv4ToLong(parts[0].trim());
        if (ipInt < 0 || netInt < 0) {
            return false;
        }
        long mask = prefix == 0 ? 0 : (0xFFFFFFFFL << (32 - prefix)) & 0xFFFFFFFFL;
        return (ipInt & mask) == (netInt & mask);
    }

    private static long ipv4ToLong(String ip) {
        String[] octets = ip.split("\\.");
        if (octets.length != 4) {
            return -1;
        }
        long result = 0;
        for (String o : octets) {
            int v;
            try {
                v = Integer.parseInt(o);
            } catch (NumberFormatException e) {
                return -1;
            }
            if (v < 0 || v > 255) {
                return -1;
            }
            result = (result << 8) | v;
        }
        return result;
    }
}
