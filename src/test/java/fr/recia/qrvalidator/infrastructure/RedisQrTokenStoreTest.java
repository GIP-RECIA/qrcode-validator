package fr.recia.qrvalidator.infrastructure;

import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.recia.qrvalidator.domain.model.ConfirmationCode;
import fr.recia.qrvalidator.domain.model.Token;
import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.infrastructure.redis.RedisQrTokenStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.TestPropertySource;

/** Integration reelle contre Redis (conteneur local qrv-redis ou service CI). */
@SpringBootTest
@TestPropertySource(properties = {
        "qrv.auth.client-id=test-client",
        "qrv.auth.secret=test-secret",
        "spring.data.redis.host=localhost",
        "spring.data.redis.port=6379",
})
class RedisQrTokenStoreTest {

    @Autowired RedisQrTokenStore store;
    @Autowired StringRedisTemplate redis;

    @Test
    void saveCreeEntreeAvecUidCodeHashAttemptsEtTtl() throws Exception {
        Token token = new Token("x".repeat(64));
        ConfirmationCode code = new ConfirmationCode("AB23");
        store.save(token, new Uid("jdupont"), code, 120);

        String raw = redis.opsForValue().get(token.key());
        assertNotNull(raw);
        JsonNode json = new ObjectMapper().readTree(raw);
        assertEquals("jdupont", json.get("uid").asText());
        assertEquals(code.hash(), json.get("codeHash").asText());
        assertEquals(0, json.get("attempts").asInt());
        Long ttl = redis.getExpire(token.key(), java.util.concurrent.TimeUnit.SECONDS);
        assertNotNull(ttl);
        assertTrue(ttl > 0 && ttl <= 120, "TTL doit etre <= 120s, etait " + ttl);
        // jamais le code en clair dans Redis
        assertFalse(raw.contains("AB23"));
    }
}
