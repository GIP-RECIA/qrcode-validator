# QRcode Validator

Service de génération de tokens de connexion par QRCode pour Libresco-app.
Java 25 / Spring Boot 4, stockage Redis.

## Endpoint

| Endpoint | Auth | Rôle |
|---|---|---|
| `POST /api/generate` | Basic Auth (`qrv.auth.*`) | Génère `{token, code, expiresIn}` — appel backend-to-backend MCE |

Le `token` (64 caractères) est encodé dans le QRCode affiché ; le `code`
à 4 caractères est affiché à l'écran de l'utilisateur pour finaliser la
connexion depuis l'application mobile. Usage unique, durée de vie 120
secondes — un second appel pour le même `uid` remplace le QR précédent.

## Configuration

Tout est externalisé (`application.yml`, surcharge par variables d'env) :

- `QRV_REDIS_HOST/PORT/PASSWORD/DATABASE/SSL` — instance Redis
- `QRV_CLIENT_ID` / `QRV_CLIENT_SECRET` — secret partagé MCE
- `QRV_TOKEN_LENGTH` (64) / `QRV_TOKEN_TTL` (120s)
- `QRV_AUTH_ALLOWED_IPS` — whitelist IP sur `/api/generate` (IP exacte ou
  CIDR IPv4, séparées par virgules ; vide = ouvert)
- `QRV_AUTH_PREVIOUS_SECRET` — ancien secret accepté pendant une rotation
- `QRV_AUDIT_FILE` (logs/audit.jsonl, rétention 1 an)

Aucune URL ni secret en dur.

## Tests

```bash
mvn test
```

Les tests d'intégration Redis nécessitent un Redis accessible sur
`localhost:6379` (ex. `docker run -d -p 6379:6379 redis:7-alpine`).

## Architecture

Hexagonale : `api` / `application` / `domain` (pur, zéro Spring) /
`infrastructure` (Redis, audit, config). Le token est stocké dans Redis
via un script Lua atomique (`src/main/resources/lua/save_qr_token.lua`)
qui garantit l'unicité du token actif par uid.
