package fr.recia.qrvalidator.infrastructure.redis;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import fr.recia.qrvalidator.domain.model.ConfirmationCode;
import fr.recia.qrvalidator.domain.model.Token;
import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.domain.port.out.QrTokenStore;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class RedisQrTokenStore implements QrTokenStore {

    private static final DefaultRedisScript<String> SAVE_SCRIPT = loadScript("lua/save_qr_token.lua");

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper = new ObjectMapper();

    public RedisQrTokenStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void save(Token token, Uid uid, ConfirmationCode code, int ttlSeconds) {
        ObjectNode node = mapper.createObjectNode();
        node.put("uid", uid.value());
        node.put("codeHash", code.hash());
        node.put("attempts", 0);
        redis.execute(SAVE_SCRIPT, List.of(token.key(), uid.activeTokenIndexKey()),
                node.toString(), String.valueOf(ttlSeconds * 1000L), token.value());
    }
    private static DefaultRedisScript<String> loadScript(String resource) {
        String lua;
        try (InputStream in = new ClassPathResource(resource).getInputStream()) {
            lua = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Script Lua introuvable : " + resource, e);
        }
        DefaultRedisScript<String> script = new DefaultRedisScript<>();
        script.setScriptText(lua);
        script.setResultType(String.class);
        return script;
    }
}
