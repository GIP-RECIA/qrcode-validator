package fr.recia.qrvalidator.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.domain.port.in.GenerateTokenUseCase;
import fr.recia.qrvalidator.infrastructure.metrics.QrMetrics;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "generate", description = "Génération de QRCodes — appelé par le MCE")
public class GenerateController {

    private final GenerateTokenUseCase useCase;
    private final QrMetrics metrics;
    private final ObjectMapper mapper = new ObjectMapper();

    public GenerateController(GenerateTokenUseCase useCase, QrMetrics metrics) {
        this.useCase = useCase;
        this.metrics = metrics;
    }

    @Operation(
        summary = "Générer un QRCode de login",
        description = "Réservé au MCE (Basic Auth + whitelist IP). Retourne le `token` "
            + "(64 caractères, à encoder dans le QR) et le `code` à 4 caractères "
            + "(à afficher à l'écran de l'utilisateur). Usage unique, durée de vie "
            + "120 secondes — un second appel pour le même uid remplace le QR précédent.",
        security = @SecurityRequirement(name = "basicAuth"))
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "QR généré",
            content = @Content(schema = @Schema(implementation = GenerateResponse.class))),
        @ApiResponse(responseCode = "400", description = "Requête invalide (uid absent ou vide)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "401", description = "Basic Auth absent ou invalide"),
        @ApiResponse(responseCode = "403", description = "IP appelante hors whitelist")
    })
    @PostMapping(value = "/api/generate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> generate(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(schema = @Schema(implementation = GenerateRequest.class)))
        @RequestBody String body) throws IOException {
        JsonNode node;
        try {
            node = mapper.readTree(body);
        } catch (JsonProcessingException e) {
            return invalidRequest();
        }
        JsonNode uidNode = node == null ? null : node.get("uid");
        String rawUid = uidNode == null || uidNode.isNull() ? null : uidNode.asText();
        if (rawUid == null || rawUid.isBlank()) {
            return invalidRequest();
        }
        Uid uid;
        try {
            uid = new Uid(rawUid);
        } catch (IllegalArgumentException e) {
            return invalidRequest();
        }
        GenerateTokenUseCase.GeneratedToken generated = useCase.execute(uid);
        ObjectNode ok = mapper.createObjectNode();
        ok.put("token", generated.token());
        ok.put("code", generated.code());
        ok.put("expiresIn", generated.expiresIn());
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(ok.toString());
    }

    private ResponseEntity<String> invalidRequest() {
        metrics.generateRejected("invalid_request");
        ObjectNode err = mapper.createObjectNode();
        err.put("error", "invalid_request");
        err.put("message", "uid manquant");
        return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).body(err.toString());
    }
}
