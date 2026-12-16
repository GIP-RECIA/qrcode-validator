package fr.recia.qrvalidator.api;

import io.swagger.v3.oas.annotations.media.Schema;

/** Corps de requête de POST /api/generate (schéma documentaire). */
@Schema(description = "Requête de génération d'un QRCode de login")
public record GenerateRequest(
    @Schema(description = "Identifiant unique de l'utilisateur (uid CAS), 1 à 256 caractères",
        example = "jdupont", requiredMode = Schema.RequiredMode.REQUIRED)
    String uid) {
}
