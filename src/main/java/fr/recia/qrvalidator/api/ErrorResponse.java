package fr.recia.qrvalidator.api;

import io.swagger.v3.oas.annotations.media.Schema;

/** Corps d'erreur JSON (schéma documentaire). */
@Schema(description = "Erreur au format JSON")
public record ErrorResponse(
    @Schema(description = "Code d'erreur machine", example = "invalid_request")
    String error,
    @Schema(description = "Message lisible", example = "uid manquant")
    String message) {
}
