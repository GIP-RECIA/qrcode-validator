# Guide d'installation et de déploiement — QRcode Validator

**Projet** : Authentification par QRCode — GIP-RECIA
**Artifact** : `qrcode-validator-*.jar` (Spring Boot fat JAR, Java 25 requis)
**Prérequis** : Java 25, une instance Redis accessible, un reverse proxy TLS
(dev / préprod / prod — urls communiquées par RECIA)

---

## 1. Variables d'environnement

Toute la configuration est externalisée — aucune valeur en dur dans le code.

### Obligatoires

| Variable | Rôle | Exemple |
|---|---|---|
| `QRV_CLIENT_ID` | Identifiant Basic Auth attendu sur `/api/generate` | `mce-client` |
| `QRV_CLIENT_SECRET` | Secret partagé MCE ↔ QRV | `<généré, 32+ car.>` |
| `QRV_REDIS_HOST` / `QRV_REDIS_PORT` | Instance Redis existante | `redis.recia.fr` / `6379` |

### Optionnelles

| Variable | Défaut | Rôle |
|---|---|---|
| `QRV_PORT` | `8080` | Port HTTP local (derrière le proxy TLS) |
| `QRV_REDIS_PASSWORD` | — | Mot de passe Redis |
| `QRV_REDIS_DATABASE` | `0` | **Base logique dédiée recommandée** (ex. `8`) — isole les clés `qr:*` des données existantes |
| `QRV_REDIS_SSL` | `false` | `true` si Redis en TLS |
| `QRV_TOKEN_TTL` | `120` | Durée de vie du token (secondes) |
| `QRV_TOKEN_LENGTH` | `64` | Longueur du token (≥ 64) |
| `QRV_AUTH_ALLOWED_IPS` | — | Whitelist IP/CIDR sur `/api/generate` (backend-to-backend) |
| `QRV_AUTH_PREVIOUS_SECRET` | — | Ancien secret accepté pendant une rotation |
| `QRV_AUDIT_FILE` | `logs/audit.jsonl` | Fichier d'audit JSONL |
| `QRV_AUDIT_RETENTION_DAYS` | `365` | Rétention audit (1 an) |

## 2. Démarrage

```bash
QRV_CLIENT_ID=mce-client \
QRV_CLIENT_SECRET='…' \
QRV_REDIS_HOST=redis.recia.fr QRV_REDIS_DATABASE=8 \
QRV_AUTH_ALLOWED_IPS='10.20.30.40' \
java -jar qrcode-validator-*.jar
```

Vérification :

```bash
curl http://localhost:8080/actuator/health        # {"status":"UP"}
curl http://localhost:8080/actuator/metrics      # compteurs qrv_*
```

## 3. Exposition réseau

Le service n'écoute qu'en HTTP local — **TLS terminé au reverse proxy** :

| Route | Usage | Auth |
|---|---|---|
| `POST /api/generate` | MCE → QRV (backend-to-backend) | Basic Auth + whitelist IP |
| `GET /actuator/health`, `/actuator/metrics` | Supervision | À restreindre au réseau d'ops |
| `GET /v3/api-docs`, `/swagger-ui.html` | Documentation OpenAPI | À désactiver en prod (`springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`) |

Le cahier impose **HTTPS de bout en bout** : le proxy doit terminer TLS et
forwarder en HTTP local, ou proxifier en HTTPS de bout en bout.

## 4. Intégration côté MCE (RECIA)

```http
POST https://<qrv-host>/api/generate
Authorization: Basic base64(<QRV_CLIENT_ID>:<QRV_CLIENT_SECRET>)
Content-Type: application/json

{"uid": "jdupont"}
```

Réponse : `{"token":"…64 car.…","code":"C22S","expiresIn":120}`.

Le `token` retourné est encapsulé par l'appelant dans le QRCode affiché ;
le `code` à 4 caractères est affiché à l'écran — il **ne doit jamais**
entrer dans le QR (c'est la preuve de présence physique de l'utilisateur).
Un second appel pour le même `uid` remplace le token précédent.

## 5. Checklist de mise en service

- [ ] Variables d'environnement renseignées (cf. §1)
- [ ] `QRV_REDIS_DATABASE` pointe une base dédiée (recommandé : `8`)
- [ ] `QRV_AUTH_ALLOWED_IPS` restreint `/api/generate` aux IP de la plateforme MCE
- [ ] Proxy configuré pour transmettre l'IP cliente (`server.forward-headers-strategy=native|framework`) si `QRV_AUTH_ALLOWED_IPS` est utilisé — `X-Forwarded-For` n'est pas lu directement
- [ ] Proxy TLS en place + HSTS
- [ ] `/actuator/*` non exposé publiquement
- [ ] `springdoc.api-docs.enabled=false` et `springdoc.swagger-ui.enabled=false` en prod
- [ ] Test de fumée : `POST /api/generate` → `200 {token, code, expiresIn}`
- [ ] Audit JSONL vérifié (`logs/audit.jsonl`)
