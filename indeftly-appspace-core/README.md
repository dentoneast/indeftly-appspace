# indeftly-appspace-core

Framework-neutral appspace and bearer-auth logic. Phase 1 of the appspace core extraction plan.

- Coordinates: `indeftly-appspace:indeftly-appspace-core:1.0.0-SNAPSHOT`
- Base package: `indeftly.appspace`
- Java 17, Spring Boot 3.5.13 (see the parent POM)
- Depends on Spring (context, web, JDBC), the servlet API (provided), nimbus-jose-jwt, and SLF4J. It has no Causeway or spring-graphql dependency.

## Contents

| Class | Purpose |
|---|---|
| `AppspaceAccessStore` | Store contract and nested types (`AppspaceAccess`, `AuditEntry`, `Outcome`) |
| `JdbcAppspaceAccessStore` | Calls the `appspaces_control` functions over JDBC |
| `AppspaceAccessGate` | Membership, status, expiry and grace decision |
| `AppspaceRequestContext` | ThreadLocal request context, cleared in `finally` |
| `BearerTokenVerifier` | RS256 verification against the JWKS |
| `BearerTokenFilter` | Sets the verified user attribute, binds the appspace, writes audit rows |
| `AppCookieAttributesFilter` | Cookie flags (`SameSite`, `HttpOnly`, `Secure`) |
| `AdminUiGateFilter` | Hides `/wicket` unless the `ADMIN_UI` profile is active |
| `AppspaceJobRunner` | Runs work in one appspace as the job identity |
| `JobInteraction` | Port for the job's interaction |
| `AdminAppspaceSelection` | Admin UI appspace selection model |
| `AdminAppspaceFilter` | Servlet filter for the admin UI appspace selection |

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
- Spring auto-configuration is added in Phase 2, step 3.
- The webapp still has its own copies of these classes until Phase 2 deletes them.

## Docs

`docs/` holds copies of `APP_SPECIFIC_APPSPACE_CODE.md`, `APPSPACE_CORE_EXTRACTION_PLAN.md`, the app-specific samples,
SQL and scripts (`docs/resources/app-specific/`), and the live test evidence (`docs/test-evidence/`). These are
reference copies taken from `causeway-app-simplemultitenancy` on 14 Dec 2026. The source project is the one to change.
