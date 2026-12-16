package fr.recia.qrvalidator.api;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI qrvOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("QRcode Validator (QRV)")
                .version("1.0.0")
                .description("""
                    Service interne de génération de QRCodes d'authentification \
                    (projet RECIA — Authentification mobile par QRCode).

                    Flux : le MCE appelle `POST /api/generate` pour un utilisateur ; le QR \
                    affiché (token + code à 4 caractères) est scanné par l'application mobile \
                    pour finaliser la connexion."""))
            .addServersItem(new Server().url("/").description("QRV"))
            .components(new Components().addSecuritySchemes("basicAuth",
                new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("basic")
                    .description("Basic Auth du client MCE — requis sur POST /api/generate "
                        + "(identifiants via QRV_CLIENT_ID / QRV_CLIENT_SECRET)")));
    }
}
