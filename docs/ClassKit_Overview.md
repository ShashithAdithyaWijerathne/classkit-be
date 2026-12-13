# ClassKit backend delivery overview

Requirement source: the owner's 13 December 2026 request to align the existing interconnected ClassKit applications with the bright stationery storefront reference. Preserve initial-development API contracts and operational workflows; deliver scoped feature branches for review.

## Implemented

The newsletter UI previously reported a subscription after only changing React state. The new flow is browser form -> same-origin Next.js BFF -> validated Spring MVC DTO -> transactional service -> MariaDB atomic upsert. The public response says a request was saved, not that a subscription is active or an email was sent. Requests are PENDING and must not be mailed until a future confirmation/unsubscribe workflow and abuse controls are implemented.

`NewsletterDtos.Request` validates nonblank email, maximum 160 characters and explicit consent. `NewsletterServiceImpl` normalizes whitespace/case and owns the transaction. `NewsletterRequestRepository` uses a parameterized MariaDB upsert so duplicate/concurrent requests do not change the original request timestamp or state. The email is the primary key. `NewsletterController` returns the authoritative existing StandardResponse contract with matching HTTP/envelope 200; validation errors use the existing advice and HTTP/envelope 400. Existing response field names are retained for frontend compatibility.

New schema: `newsletter_requests(email, requested_at, status)`. Apply `sql/001-newsletter-requests.sql` through the existing DBA process. Production configuration validates schema. Disposable `local` profile can update/seed a database. No shared or production database was contacted or modified.

Tracked configuration now supplies the service context path, database environment placeholders, pool limits, JWT configuration, safe demo/bootstrap defaults, upload limits and disabled-by-default API docs. Compose binds database/API ports to localhost, requires a supplied JWT secret, keeps the application container port 8080 independent from the host port, and uses the internal database port 3306. There are no committed production credentials.

The Docker build runs tests before packaging. GitHub Actions runs Maven verify on Java 21. Mockito is provided as an explicit startup agent to avoid Java 21 self-attach failures. No new application dependency was added.

## Existing API surface retained

- Public `/catalog/**` and `/content/**`: categories, brands, paginated products, product variants, school packs, delivery zones, CMS and contact inquiries.
- `/auth/**`: customer authentication, verification and recovery integrations.
- `/me/**` and `/checkout/**`: authenticated account, address, cart, booklist, support, order and checkout flows.
- `/admin/**`: staff authentication and role-protected operations.

All paths are under `/classkit-service/api/v1`. Default production Swagger and API docs are off; authorized local profile exposes them for review. Request correlation uses the existing filter. Newsletter code logs no email, consent payload, token or credentials.

## Verification limits and release gates

See the workbook for JUnit-derived results and pending gates. Native MariaDB upsert concurrency, real schema compatibility, full authentication/stock/payment/booklist/shipment journeys, provider timeouts/recovery, real mail delivery, coverage measurement and SonarQube/Veracode/Qualys evidence are not established by this change. No 95% overall coverage or zero-finding certification is claimed. Keep the PR open and block production promotion until the missing evidence and store policies are reviewed.

## Next priorities

1. Provision an authorized disposable integrated environment, baseline schema and HTTPS frontend/API routing.
2. Test the MariaDB insert/duplicate/concurrency contract and database constraints against the deployed schema.
3. Verify authenticated E2E journeys, refresh tokens, inventory reservation/idempotency and staff permissions.
4. Implement confirmation/unsubscribe/retention and rate limiting before activating newsletter delivery.
5. Reproduce multi-page product price sorting/attribute-filter behavior before changing the existing catalog query.
6. Establish coverage, external scanner and operational readiness evidence before production promotion.

AI-assisted implementation and author self-review only. No independent approval, production release, data migration or live provider action has been performed.
