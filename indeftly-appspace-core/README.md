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
| `indeftly.appspace.filter` | `AdminUiGateFilter` | Hides `/wicket` unless the Admin UI profile is active (default `ADMIN_UI`) |
| `indeftly.appspace.filter` | `AdminAppspaceFilter` | Re-checks the Admin UI appspace selection on each request |
| `indeftly.appspace.access` | `AppspaceAccessGate` | Membership, status, expiry and grace decision |
| `indeftly.appspace.access` | `AppspaceAccessStore` | Store contract and nested types (`AppspaceAccess`, `AuditEntry`, `Outcome`) |
| `indeftly.appspace.access` | `JdbcAppspaceAccessStore` | Calls the appspace directory functions (default schema `appspaces_directory`) over JDBC |
| `indeftly.appspace.access` | `UnlockedUserCheck` | Port: whether the user exists and is unlocked (implemented by the Causeway module) |
| `indeftly.appspace.admin` | `AdminAppspaceSelection` | Admin UI appspace selection model |
| `indeftly.appspace.job` | `AppspaceJobRunner` | Runs work in one appspace as the job identity |
| `indeftly.appspace.job` | `JobInteraction` | Port for the job's interaction |
| `indeftly.appspace.context` | `AppspaceRequestContext` | ThreadLocal request context, cleared in `finally` |

Each package has a `package-info.java` with a summary.

## Spring wiring

No class in this module is a Spring component. `AppspaceAutoConfiguration` (registered in
`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`) declares the beans with
`@ConditionalOnMissingBean`, so an application can replace any of them. Configuration keys live under `indeftly.appspace.*`:

- `indeftly.appspace.auth.jwk-set-uri`, `indeftly.appspace.auth.issuer`, `indeftly.appspace.auth.audience`
  (the verifier refuses every token when any is unset)
- `indeftly.appspace.cookies.secure` (default `false`)
- `indeftly.appspace.admin-ui.profile` (default `ADMIN_UI`): the Spring profile that enables `/wicket`. Blank values are rejected.
- `indeftly.appspace.directory.schema` (default `appspaces_directory`): the schema that holds the appspace registry, memberships, plans and functions. It must match the schema the database was migrated with. It must be lower-case letters, digits and underscores (1-63 characters, not starting with a digit), and not `public` or `pg_*`. Any other value is refused at startup, before SQL is built from it.

The former keys `causeway.auth.bearer.{jwk-set-uri,issuer,audience}` and `domainapp.cookies.secure` are still read when
the new key is unset. A new key always wins. The `eclipselink.*` keys for the session listener are unchanged (see the
extraction plan, decision 4).

`AppspaceJobRunner` needs a `JobInteraction` bean from the application.

## Tests

91 tests, all passing (`mvn -B test`):

| Test | Tests |
|---|---|
| `AppspaceAccessGate_Test` | 17 |
| `BearerTokenVerifier_Test` | 12 |
| `BearerTokenFilter_Test` | 19 |
| `AppCookieAttributesFilter_Test` | 3 |
| `AdminUiGateFilter_Test` | 6 |
| `AppspaceJobRunner_Test` | 8 |
| `AdminAppspaceSelection_Test` | 11 |
| `AppspaceAutoConfiguration_Test` | 3 |
| `AppspaceConfigurationKeys_Test` | 11 |
| `JdbcAppspaceAccessStore_Test` | 1 |

Two bridge tests in the webapp (`AdminUiGateFilter_Test` and `BearerTokenFilter_Test`, both against
`BearerTokenAuthenticationStrategy`) are not copied. They need Causeway and move with the Causeway module in Phase 3.

## Not in this module

- Causeway-bound classes (Phase 3, `indeftly-appspace-causeway-core`; Secman adapters in `indeftly-appspace-causeway-secman-core`), including `BearerTokenAuthenticationStrategy`,
  `AdminAppspaceSelectPage`, `AdminAppspaceSelectionInitializer`, `CausewayJobInteraction` (job path, 15 Dec 2026), `GraphQlVerifiedUserInterceptor` (needs spring-graphql)
- `AppspaceSessionListener` (Phase 4, `indeftly-appspace-eclipselink-core`)
- Application-specific classes that stay in each application: `SampleJob`, `QuartzModule`,
  the custom REST controller and the module marker

## Open items

- Resolved (15 Dec 2026): `JdbcAppspaceAccessStore` no longer queries Secman's table. Its unlocked-user check comes from
  the `UnlockedUserCheck` port, implemented in `indeftly-appspace-causeway-secman-core`. Core's auto-configuration needs one
  `UnlockedUserCheck` bean, or the application's own `AppspaceAccessStore`, and fails at startup without either.
- Resolved (15 Dec 2026): the `AdminUiGateFilter` profile name is configurable with `indeftly.appspace.admin-ui.profile`.
  The default is still `ADMIN_UI`, so existing deployments do not change.
- Configuration keys (decision 4, closed 15 Dec 2026): the Spring-bound keys moved to `indeftly.appspace.*` with fallback to
  the former keys. The `eclipselink.*` listener keys keep their names, with no bridge.
- Phase 2 is done: the webapp uses this module and its own copies are deleted (uncommitted in
  `causeway-app-simplemultitenancy`, branch `extract-core`).

## Docs

`docs/` is the single home for the shared extraction documents and live test evidence:
`APPSPACE_CORE_EXTRACTION_PLAN.md`, `APP_SPECIFIC_APPSPACE_CODE.md`, the app-specific samples, SQL and scripts
(`docs/resources/app-specific/`), and the live check outputs (`docs/test-evidence/`). The copies in
`causeway-app-simplemultitenancy` were deleted on 15 Dec 2026. Edit only the copies here.

`causeway-app-simplemultitenancy/docs/` keeps the webapp-specific documents: the multitenancy recipe, the RLS plan,
the security token document and two research notes. The samples in `docs/resources/app-specific/` are copies of
webapp source files in `causeway-app-simplemultitenancy`. Re-copy a sample when its source changes.

## Role names

Naming rule: database roles use `approle_`; database logins use `appuser_`; Secman roles use `approlesm_`; Secman users use `appusersm_`. Names in older documents map as follows:

| Name in older documents | Current name | Use |
|---|---|---|
| `simpleapp_migrator` | `appuser_migrator` | Database login, owns the database, runs Flyway DDL |
| `simpleapp_runtime` | `appuser_runtime` | Database login, application runtime, DML only |
| `appuser_admin` | `approle_admin` | Reserved database admin role (not created) |
| `appuser_approver` | `approle_approver` | Reserved database approval role (not created) |
| `appspace_jobrunner` (Secman user) | `appusersm_jobrunner` | Unattended job identity (`JOB_USER`) |
| `appspace_jobrunner` (Secman role) | `approlesm_jobrunner` | Secman role granted to the job user |

`appuser_auditor` (login) and `approle_auditor` (group role) keep their names.

Exceptions to the naming rule: the Secman role `simple-superuser` (seed data in the webapp and `vehicle-passbook-parent`) and the test users `alice` and `sven` keep their names. Test evidence in `docs/test-evidence/` keeps the old names as recorded. Existing databases must be recreated, or have the jobrunner user and role renamed and `flyway repair` run, because migration checksums change.

## Appspace slugs

- The default appspace is `00000000-0000-0000-0000-000000000001` with the slug `appspace000` (decided 18 Dec 2026). Before that its slug was `default`. The application's migration `V2026.12.18.10.00` renames it. The UUID and `eclipselink.appspace.default-id` are unchanged.
- Slugs such as `appspace000` and `appspace001` are names only. They do not select a schema. Schema per appspace is a separate decision and is not made. Every table stays in `simple`, and the registry stays in the directory schema (`appspaces_directory` by default).
- Reserved slugs are refused by `appspace-provision.sql` and `appspace-generate.sh`. The list includes `appspace000`.
- The generator (`db/postgres/appspace-generate.sh`) takes `--slug` as optional. Without it, the next free `appspaceNNN` is read from the registry (all statuses, so slugs are not reused). A given slug must match `appspaceNNN` and pass the reserved list. Slug format: `appspace` followed by three digits (decided 18 Dec 2026).

## Directory schema name

- The schema is `appspaces_directory` (decided 18 Dec 2026). It was `appspaces_control` until then. The rename is in this module's migration `src/main/resources/db/appspace/POSTGRESQL/V2026.12.19.10.00__rename_appspace_directory_schema.sql`, which renames the schema and re-creates its functions, because function bodies name the schema literally. Applied migrations keep the old name in their text, so their checksums stay valid.
- The name is configurable with `indeftly.appspace.directory.schema`. A new install that keeps the default needs no change. A database that was migrated under `appspaces_control` is renamed by the migration on its next start, and the property must then match.
- The migration reads the Flyway placeholder `appspaceDirectorySchema`. The application sets it with `spring.flyway.placeholders.appspaceDirectorySchema=${indeftly.appspace.directory.schema}`. Any other consumer must set it too, or Flyway fails on the unresolved placeholder.
- Scripts take the name as the psql variable `directory_schema` (default `appspaces_directory`). Run them with `-v directory_schema=NAME` when the name is changed.

| Name in older documents | Current name | Notes |
|---|---|---|
| `appspaces_control` | `appspaces_directory` | Renamed by migration `V2026.12.19.10.00`. The old name stays in applied migrations (before that version) and in the samples under `docs/resources/` (snapshots of 14 Dec 2026) |
| `default` (slug) | `appspace000` | Renamed 18 Dec 2026 |