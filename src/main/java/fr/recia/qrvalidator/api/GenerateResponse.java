package fr.recia.qrvalidator.api;

import io.swagger.v3.oas.annotations.media.Schema;

/** Réponse 200 de POST /api/generate (schéma documentaire). */
@Schema(description = "QR généré — à encoder dans le QR affiché et à saisir dans l'app")
public record GenerateResponse(
    @Schema(description = "Token du QRCode (64 caractères aléatoires)", example = "a1b2…64car")
    String token,
    @Schema(description = "Code à 4 caractères affiché à l'écran de l'utilisateur",
        example = "K7P2")
    String code,
    @Schema(description = "Durée de vie restante en secondes", example = "120")
    Integer expiresIn) {
}
