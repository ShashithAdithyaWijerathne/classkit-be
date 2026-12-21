# ClassKit backend delivery overview

Requirement source: the owner's 13 December 2026 request to align the existing interconnected ClassKit applications with the bright stationery storefront reference. Preserve initial-development API contracts and operational workflows; deliver scoped feature branches for review.

## Implemented

The newsletter UI previously reported a subscription after only changing React state. The new flow is browser form -> same-origin Next.js BFF -> validated Spring MVC DTO -> transactional service -> MariaDB atomic upsert. The public response says a request was saved, not that a subscription is active or an email was sent. Requests are PENDING and must not be mailed until a future confirmation/unsubscribe workflow and abuse controls are implemented.

`NewsletterDtos.Request` validates nonblank email, maximum 160 characters and explicit consent. `NewsletterServiceImpl` normalizes whitespace/case and owns the transaction. `NewsletterRequestRepository` uses a parameterized MariaDB upsert so duplicate/concurrent requests do not change the original request timestamp or state. The email is the primary key. `NewsletterController` returns the authoritative existing StandardResponse contract with matching HTTP/envelope 200; validation errors use the existing advice and HTTP/envelope 400. Existing response field names are retained for frontend compatibility.

New schema: `newsletter_requests(email, requested_at, status)`. Apply `sql/001-newsletter-requests.sql` through the existing DBA process. Production configuration validates schema. Disposable `local` profile can update/seed a database. No shared or production database was contacted or modified.

Tracked configuration now supplies the service context path, database environment placeholders, pool limits, JWT configuration, safe demo/bootstrap defaults, upload limits and disabled-by-default API docs. Compose binds database/API ports to localhost, requires a supplied JWT secret, keeps the application container port 8080 independent from the host port, and uses the internal database port 3306. There are no committed production credentials.

The Docker build runs tests before packaging. GitHub Actions runs Maven verify on Java 21. Mockito is provided as an explicit startup agent to avoid Java 21 self-attach failures. H2 is test-scoped only and is used to verify catalogue query behavior without changing the MariaDB production dependency.

Catalogue price ordering and variant filtering are now applied before database pagination. Price-low-to-high and price-high-to-low queries order published products by the minimum active-SKU price, keep products without active SKUs last and return totals for the correctly ordered result set. Attribute filtering first finds active SKUs by a parameterized option key/value lookup, then requires every requested option to match the same SKU before restricting the product query. This prevents a product with separate `A4/red` and `A5/blue` variants from incorrectly satisfying an `A4/blue` request. Empty matches return an accurate zero-total page without executing an invalid empty `IN` query. The response envelope, query parameter names and frontend sort values are unchanged.

## Existing API surface retained

- Public `/catalog/**` and `/content/**`: categories, brands, paginated products, product variants, school packs, delivery zones, CMS and contact inquiries.
- `/auth/**`: customer authentication, verification and recovery integrations.
- `/me/**` and `/checkout/**`: authenticated account, address, cart, booklist, support, order and checkout flows.
- `/admin/**`: staff authentication and role-protected operations.

All paths are under `/classkit-service/api/v1`. Default production Swagger and API docs are off; authorized local profile exposes them for review. Request correlation uses the existing filter. Newsletter code logs no email, consent payload, token or credentials.

## Verification limits and release gates

The existing workbook records the initial delivery's 11 JUnit cases and pending gates; the current commit's additional catalogue tests and exact totals are reported by Maven/CI and should be regenerated into the workbook before release evidence is finalized. H2 repository tests verify global ascending/descending minimum-price ordering and case-insensitive option lookup; service tests verify same-SKU multi-attribute matching, pre-page filtering and accurate empty pagination. Native MariaDB query-plan/scale behavior, newsletter upsert concurrency, real schema compatibility, full authentication/stock/payment/booklist/shipment journeys, provider timeouts/recovery, real mail delivery, coverage measurement and SonarQube/Veracode/Qualys evidence are not established by this change. No 95% overall coverage or zero-finding certification is claimed. Keep the PR open and block production promotion until the missing evidence and store policies are reviewed.

## Delivery quote consistency

Order placement resolves the final saved or inline address against active zones before reserving stock. A different zone or changed effective shipping charge returns HTTP 409 (`QUOTE_SHIPPING_CHANGED`). Review the refreshed quote before resubmitting. Free shipping includes the threshold itself. The existing no-zone and fallback rules still apply.

Integration check for a disposable environment: quote a cart for one zone, submit a different zone with the original token and verify 409, unchanged stock and no order. Refresh and retry with the new totals. Unit tests cover pricing and conflict decisions only.

## Next priorities

1. Provision an authorized disposable integrated environment, baseline schema and HTTPS frontend/API routing.
2. Test the MariaDB insert/duplicate/concurrency contract and database constraints against the deployed schema.
3. Verify authenticated E2E journeys, refresh tokens, inventory reservation/idempotency and staff permissions.
4. Implement confirmation/unsubscribe/retention and rate limiting before activating newsletter delivery.
5. Validate catalogue query plans and index needs with representative data on the authorized MariaDB test environment.
6. Establish coverage, external scanner and operational readiness evidence before production promotion.

AI-assisted implementation and author self-review only. No independent approval, production release, data migration or live provider action has been performed.
