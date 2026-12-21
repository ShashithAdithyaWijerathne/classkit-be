# ClassKit backend

Java 21 / Spring Boot 3.4 / MariaDB API used by `classkit-fe`. Base branch: `feature/initial-development`.

## Disposable local setup

Copy `.env.example` to `.env`, generate your own JWT secret of at least 32 bytes, set database passwords, then run:

```sh
docker compose up --build
```

The compose stack is local-only: MariaDB and API ports bind to `127.0.0.1`. It explicitly activates the `local` profile, which may update a **disposable** database schema and seed synthetic catalogue data. OTP demo mode and admin bootstrap stay off unless deliberately enabled. Never expose that profile as a public shop. A local owner must supply their own bootstrap username/password and explicitly enable bootstrap for provisioning, then turn it off.

Health: `http://localhost:8080/classkit-service/api/v1/health`. Local OpenAPI: `http://localhost:8080/classkit-service/swagger-ui.html`.

## API integration

Set frontend `CLASSKIT_API_BASE_URL=http://localhost:8080/classkit-service/api/v1` when running Next.js on the same host. For separate containers use a reachable internal service hostname. Keep API credentials on the Next.js server; do not configure them as public browser variables.

The existing controllers cover catalog/search/options, kits, authentication/OTP, customer profile/addresses/cart/booklists/support, checkout/orders, shipments and staff operations. This change adds **POST `/catalog/newsletter`** with `{ "email": "parent@example.test", "consent": true }`. It persists an idempotent PENDING request, returns HTTP/envelope 200 without exposing an email, and does not activate subscriptions or send mail. Invalid email/length/missing consent fail with HTTP 400. The frontend BFF reports upstream failures honestly.

## Shared and production databases

Tracked `application.properties` contains environment placeholders only. Default `ddl-auto=validate` never creates or updates shared schemas. Have the DBA/migration process apply a reviewed initial baseline and `sql/001-newsletter-requests.sql` before deploying this revision. An initial database migration for all legacy entities is still a launch prerequisite; the newsletter migration alone is not a baseline.

Set `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, authorized `CORS_ALLOWED_ORIGINS` and upload settings. Keep `SPRING_PROFILES_ACTIVE=local`, seed/demo modes and bootstrap disabled outside disposable local testing. API docs default off. Use HTTPS, a restricted database network, persistent uploads and a backup/restore plan. Configure and verify the real OTP/email/payment/courier providers before advertising their features.

## Verification

```sh
mvn -B clean verify
```

Java 21 is required. Mockito is attached explicitly as a test JVM agent instead of relying on dynamic self-attachment. CI compiles, tests and packages with Java 21; JUnit evidence is uploaded. Tests cover the existing account contracts and new newsletter HTTP validation, response semantics, normalization and persistence failures. MariaDB native-upsert concurrency and authenticated end-to-end flows still require integration verification.

See `docs/ClassKit_Overview.md`, `docs/ClassKit_Test_Cases.xlsx` and the frontend `docs/DEVELOPMENT.md`. AI-assisted author self-review is not independent approval. Passing these focused tests is not a production security certification.
