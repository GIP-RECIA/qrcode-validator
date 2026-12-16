# QRcode Validator (QRV)

Service de génération de tokens de connexion par QRCode pour Libresco-app.

**Java 25 · Spring Boot 4 · Redis · architecture hexagonale**

Le service produit, pour un utilisateur donné (`uid`), un **token opaque**
(encodé dans le QRCode) et un **code de confirmation à 4 caractères**
(saisi physiquement par l'utilisateur). Token et code sont à usage unique,
valables **120 secondes**, et un nouvel appel pour le même `uid` invalide
le token précédent.

## Vue d'ensemble

```mermaid
flowchart LR
    subgraph Appelants
        MCE["MCE — Mon Compte ENT<br/>(backend-to-backend)"]
    end

    subgraph QRV["QRCode Validator — ce service"]
        API["api<br/>GenerateController<br/>BasicAuthFilter"]
        APP["application<br/>GenerateTokenService"]
        DOM["domain<br/>Token · Uid · ConfirmationCode<br/>ports entrants/sortants"]
        INFRA["infrastructure<br/>Redis · Audit · Metrics · Config"]
        API --> APP --> DOM
        INFRA -. implémente .-> DOM
    end

    subgraph Stockage
        REDIS[("Redis<br/>qr:token:* · qr:uid:*")]
    end

    MCE -- "POST /api/generate<br/>Basic Auth + whitelist IP" --> API
    INFRA -- "EVAL script Lua<br/>(écriture atomique)" --> REDIS
```

| Couche | Responsabilité | Packages |
|---|---|---|
| `api` | Contrôleur REST, filtre Basic Auth + whitelist IP, DTO, OpenAPI | `fr.recia.qrvalidator.api` |
| `application` | Orchestration du cas d'usage `generate` | `fr.recia.qrvalidator.application` |
| `domain` | Modèles (`Token`, `Uid`, `ConfirmationCode`), ports (`QrTokenStore`, `AuditLog`), générateurs `SecureRandom` — **pur Java, zéro Spring** | `fr.recia.qrvalidator.domain` |
| `infrastructure` | Implémentations : store Redis (script Lua), audit JSONL rotatif, métriques Micrometer, configuration | `fr.recia.qrvalidator.infrastructure` |

## Séquence de génération

![Séquence POST /api/generate](docs/img/sequence-generate.svg)

## Cycle de vie du token

```mermaid
stateDiagram-v2
    [*] --> ÉMIS : POST /api/generate<br/>(uid authentifié)
    ÉMIS --> EXPIRÉ : TTL 120 s écoulé<br/>(clé absente ≈ token inconnu)
    ÉMIS --> REMPLACÉ : nouveau generate<br/>pour le même uid<br/>(index qr:uid:* bascule)
    EXPIRÉ --> [*]
    REMPLACÉ --> [*]
```

Un seul token actif par `uid` : l'écriture dans Redis est **atomique**
(script Lua `src/main/resources/lua/save_qr_token.lua`) — le token
précédent du même `uid` est supprimé dans la même opération.

## Modèle de données Redis

| Clé | Valeur | TTL | Rôle |
|---|---|---|---|
| `qr:token:<token 64 car.>` | JSON `{uid, codeHash, attempts}` | `QRV_TOKEN_TTL` (120 s) | Token actif — `codeHash` = SHA-256 du code, jamais le code en clair |
| `qr:uid:<uid>` | token actif (string) | = TTL du token | Index inverse — garantit l'unicité par `uid` |

Le préfixe `qr:` et la base logique `QRV_REDIS_DATABASE` permettent
d'isoler le service sur une instance Redis partagée.

## Endpoint

| Endpoint | Auth | Rôle |
|---|---|---|
| `POST /api/generate` | Basic Auth (`qrv.auth.*`) + whitelist IP | Génère `{token, code, expiresIn}` — appel backend-to-backend MCE |
| `/actuator/health` `/actuator/metrics` | — | Sonde + métriques (exposés via `management.endpoints`) |

Le `token` (64 caractères alphanumériques, `SecureRandom`) est opaque et
destinée à être encodée dans le QRCode ; le `code` à 4 caractères
(alphabet sans ambiguïtés `ABCDEFGHJKMNPQRSTUVWXYZ23456789`) est affiché
à l'écran — c'est la preuve de présence physique saisie par l'utilisateur.

### Contrat

```http
POST /api/generate
Authorization: Basic base64(clientId:secret)
Content-Type: application/json

{"uid": "utilisateur123"}
```

```json
200 OK
{"token": "aB3x…", "code": "K7P2", "expiresIn": 120}
```

| Code | Cause |
|---|---|
| `400` | `uid` absent, vide ou > 256 caractères |
| `401` | Basic Auth absent ou invalide (secret courant ou `previous-secret` pour la rotation) |
| `403` | IP appelante hors `QRV_AUTH_ALLOWED_IPS` |

Documentation interactive : `/swagger-ui.html` (SpringDoc, à désactiver
en production via `springdoc.api-docs.enabled=false` /
`springdoc.swagger-ui.enabled=false`).

## Configuration

Tout est externalisé (`application.yml`, surcharge par variables d'env —
**aucune URL ni secret en dur**) :

| Variable | Défaut | Rôle |
|---|---|---|
| `QRV_PORT` | `8080` | Port HTTP |
| `QRV_REDIS_HOST` / `QRV_REDIS_PORT` | `localhost` / `6379` | Redis |
| `QRV_REDIS_PASSWORD` / `QRV_REDIS_DATABASE` / `QRV_REDIS_SSL` | — / `0` / `false` | Credentials + base logique + TLS Redis |
| `QRV_CLIENT_ID` / `QRV_CLIENT_SECRET` | — | Secret partagé MCE (Basic Auth) |
| `QRV_AUTH_PREVIOUS_SECRET` | — | Ancien secret accepté pendant une rotation |
| `QRV_AUTH_ALLOWED_IPS` | vide = ouvert | Whitelist IP sur `/api/generate` (IP exacte ou CIDR IPv4, séparées par virgules). Derrière un proxy : `server.forward-headers-strategy=native\|framework` — `X-Forwarded-For` n'est pas lu directement (anti-spoofing) |
| `QRV_TOKEN_LENGTH` / `QRV_TOKEN_TTL` | `64` / `120` | Taille du token / durée de vie (s) |
| `QRV_AUDIT_FILE` / `QRV_AUDIT_RETENTION_DAYS` | `logs/audit.jsonl` / `365` | Audit JSONL rotatif (1 an) |

## Audit & observabilité

- **Audit** : un événement JSONL par génération (`uid` + timestamp —
  **jamais** le token ni le code), rotation à 1 an.
- **Métriques** : compteurs Micrometer exposés sur `/actuator/metrics`,
  sonde `/actuator/health` (probes Kubernetes).

## Structure du projet

```
qrcode-validator/
├── pom.xml                          # Spring Boot 4.0.x, Java 25
├── src/main/java/fr/recia/qrvalidator/
│   ├── QrcodeValidatorApplication.java
│   ├── api/                         # controllers, BasicAuthFilter, DTO, OpenAPI
│   ├── application/                 # GenerateTokenService (cas d'usage)
│   ├── domain/
│   │   ├── model/                   # Token, Uid, ConfirmationCode (records)
│   │   ├── port/in/                 # GenerateTokenUseCase
│   │   ├── port/out/                # QrTokenStore, AuditLog
│   │   └── service/                 # TokenGenerator, ConfirmationCodeGenerator (SecureRandom)
│   └── infrastructure/
│       ├── audit/                   # AuditLogFile (JSONL + rotation)
│       ├── config/                  # QrvConfig, QrvProperties
│       ├── metrics/                 # QrMetrics (Micrometer)
│       └── redis/                   # RedisQrTokenStore (script Lua)
├── src/main/resources/
│   ├── application.yml              # config externalisée (env vars)
│   └── lua/save_qr_token.lua        # écriture atomique token + index uid
└── src/test/java/…                  # 30 tests unitaires + intégration Redis
```

## Build & tests

```bash
mvn test          # 30 tests (unitaires + intégration Redis)
mvn package      # → target/qrcode-validator-*.jar
```

Les tests d'intégration Redis nécessitent un Redis accessible sur
`localhost:6379` (ex. `docker run -d -p 6379:6379 redis:7-alpine`).

## Sécurité

- **Transport** : le service n'écoute qu'en HTTP — TLS est terminé au
  proxy/reverse en amont.
- **Auth** : Basic Auth à comparaison temps constant ; rotation sans coupure
  via `QRV_AUTH_PREVIOUS_SECRET`.
- **Anti brute-force / unicité** : un seul token actif par `uid`,
  remplacement atomique en Lua.
- **Données** : le code n'est jamais stocké en clair (empreinte SHA-256) ;
  l'audit ne contient ni token ni code.
- **Surface** : endpoint unique, payload minimal (`uid` ≤ 256 caractères),
  rate limiting à assurer au niveau du proxy.
