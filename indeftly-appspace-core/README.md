# indeftly-appspace-core

Framework-neutral appspace and bearer-auth logic. Phases 1 and 2 of the appspace core extraction plan are done.

- Coordinates: `indeftly-appspace:indeftly-appspace-core:1.0.0-SNAPSHOT`
- Base package: `indeftly.appspace`
- Java 17, Spring Boot 3.5.13 (see the parent POM)
- Depends on Spring (context, web, JDBC), the servlet API (provided), nimbus-jose-jwt, and SLF4J. It has no Causeway or spring-graphql dependency.

## Contents

| Package | Class | Purpose |
|---|---|---|
| `indeftly.appspace` | `AppspaceAutoConfiguration` | Registers the beans (the only class at the root) |
| `indeftly.appspace.auth` | `BearerTokenVerifier` | RS256 verification against the JWKS |
| `indeftly.appspace.filter` | `BearerTokenFilter` | Entry point for client requests: verifies, gates, audits, binds |
| `indeftly.appspace.filter` | `AppCookieAttributesFilter` | Cookie flags (`SameSite`, `HttpOnly`, `Secure`) |
| `indeftly.appspace.filter` | `AdminUiGateFilter` | Hides `/wicket` unless the `ADMIN_UI` profile is active |
| `indeftly.appspace.filter` | `AdminAppspaceFilter` | Re-checks the Admin UI appspace selection on each request |
| `indeftly.appspace.access` | `AppspaceAccessGate` | Membership, status, expiry and grace decision |
| `indeftly.appspace.access` | `AppspaceAccessStore` | Store contract and nested types (`AppspaceAccess`, `AuditEntry`, `Outcome`) |
| `indeftly.appspace.access` | `JdbcAppspaceAccessStore` | Calls the `appspaces_control` functions over JDBC |
| `indeftly.appspace.admin` | `AdminAppspaceSelection` | Admin UI appspace selection model |
| `indeftly.appspace.job` | `AppspaceJobRunner` | Runs work in one appspace as the job identity |
| `indeftly.appspace.job` | `JobInteraction` | Port for the job's interaction |
| `indeftly.appspace.context` | `AppspaceRequestContext` | ThreadLocal request context, cleared in `finally` |

Each package has a `package-info.java` with a summary.

## Spring wiring

No class in this module is a Spring component. `AppspaceAutoConfiguration` (registered in
`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`) declares the beans with
`@ConditionalOnMissingBean`, so an application can replace any of them. Configuration keys are unchanged:

- `causeway.auth.bearer.jwk-set-uri`, `causeway.auth.bearer.issuer`, `causeway.auth.bearer.audience`
  (the verifier refuses every token when any is unset)
- `domainapp.cookies.secure` (default `false`)

`AppspaceJobRunner` needs a `JobInteraction` bean from the application.

## Tests

69 tests, all passing (`mvn -B test`):

| Test | Tests |
|---|---|
| `AppspaceAccessGate_Test` | 17 |
| `BearerTokenVerifier_Test` | 12 |
| `BearerTokenFilter_Test` | 19 |
| `AppCookieAttributesFilter_Test` | 3 |
| `AdminUiGateFilter_Test` | 3 |
| `AppspaceJobRunner_Test` | 8 |
| `AdminAppspaceSelection_Test` | 7 |

Two bridge tests in the webapp (`AdminUiGateFilter_Test` and `BearerTokenFilter_Test`, both against
`BearerTokenAuthenticationStrategy`) are not copied. They need Causeway and move with the Causeway module in Phase 3.

## Not in this module

- Causeway-bound classes (Phase 3, `indeftly-appspace-causeway-core`), including `BearerTokenAuthenticationStrategy`,
  `AdminAppspaceSelectPage`, `AdminAppspaceSelectionInitializer`, `GraphQlVerifiedUserInterceptor` (needs spring-graphql)
- `AppspaceSessionListener` (Phase 4, `indeftly-appspace-eclipselink-core`)
- Application-specific classes that stay in each application: `SampleJob`, `QuartzModule`, `CausewayJobInteraction`,
  the custom REST controller and the module marker

## Open items

- `JdbcAppspaceAccessStore` queries `causewayextsecman.applicationuser`, which is a Causeway table. This couples the
  "neutral" store to Causeway's schema. It is copied as is (no behaviour change) and needs a decision before Phase 2.
- `AdminUiGateFilter` profile name is still hard-coded (`ADMIN_UI`). The plan (2.1) asks for it to be configurable. Not done in Phase 1.
- Configuration keys are unchanged (decision 4): `causeway.auth.bearer.*`, `domainapp.cookies.secure`, and the
  `domainapp.admin.selectedAppspace` session attribute.
- Phase 2 is done: the webapp uses this module and its own copies are deleted (uncommitted in
  `causeway-app-simplemultitenancy`, branch `extract-core`).

## Docs

`docs/` holds copies of `APP_SPECIFIC_APPSPACE_CODE.md`, `APPSPACE_CORE_EXTRACTION_PLAN.md`, the app-specific samples,
SQL and scripts (`docs/resources/app-specific/`), and the live test evidence (`docs/test-evidence/`). These are
reference copies taken from `causeway-app-simplemultitenancy` on 14 Dec 2026. The source project is the one to change.
