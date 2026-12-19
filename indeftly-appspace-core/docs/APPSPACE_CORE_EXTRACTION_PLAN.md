# Appspace core extraction plan

Status: **Phases 0 to 5 DONE.** Phase 3 live Postgres gate passed on 15 Dec 2026. Phase 4 gate passed on 15 Dec 2026. Phase 5 live checks passed on 15 Dec 2026. Date: 15 Dec 2026.
Goal: move the appspace and bearer-auth code into shared library projects so other applications can use it.

Phase 1 created the three modules in `/home/dentoneast/Development/projects/indeftly/indeftly-appspace/`, with the
parent POM. Copies only: the webapp is unchanged. See each module's README.md.

## 1. Current state

- All appspace and bearer code lives in the `webapp` module under `domainapp.webapp.custom` (`appspace`, `auth`). There is no shared module.
- The Postgres appspace schema (`appspaces_directory`, formerly `appspaces_control`, renamed 18 Dec 2026: `func_check_access`, `func_record_access`, `func_list_memberships`) is in `indeftly-appspace-core/src/main/resources/db/appspace/POSTGRESQL`, not in Java.
- The existing `indeftly-beantools` project is a precedent for a shared Indeftly library.

## 2. Proposed modules

| Module | Base package | Depends on | Contents |
|---|---|---|---|
| `indeftly-appspace-core` | `indeftly.appspace` | Spring, servlet, JDBC only | Framework-neutral appspace and bearer logic (2.1) |
| `indeftly-appspace-causeway-core` | `indeftly.appspace.causeway` | `indeftly-appspace-core`, Apache Causeway | Causeway-aware implementations (2.2) |
| `indeftly-appspace-eclipselink-core` | `indeftly.appspace.eclipselink` | `indeftly-appspace-core`, EclipseLink | `AppspaceSessionListener` |

Dependency direction: the Causeway and EclipseLink modules depend on core. Core depends on neither. The Causeway and EclipseLink modules do not depend on each other.

### 2.1 Framework-neutral classes in `indeftly.appspace` (core)

| Class | Notes |
|---|---|
| `AppspaceAccessStore` (interface and nested types) | Store contract |
| `JdbcAppspaceAccessStore` | Calls the `appspaces_directory` functions (formerly `appspaces_control`; the schema name is configurable with `indeftly.appspace.directory.schema`). The unlocked-user check comes from the `UnlockedUserCheck` port (new in 15 Dec 2026 split) |
| `UnlockedUserCheck` | Port: is the user known and unlocked. Core supplies no implementation; startup fails without one, unless the app supplies its own `AppspaceAccessStore` |
| `AppspaceAccessGate` | Membership, status, expiry and grace decision |
| `AppspaceRequestContext` | ThreadLocal, cleared in `finally` |
| `BearerTokenVerifier` | RS256 verification against JWKS |
| `BearerTokenFilter` | Sets `VERIFIED_USER_ATTR`, binds appspace, writes audit rows. Holds the logic; no Causeway types |
| `AppCookieAttributesFilter` | Cookie flags |
| `AdminUiGateFilter` | Profile name defaults to `ADMIN_UI` and is configurable with `indeftly.appspace.admin-ui.profile` (resolved 15 Dec 2026, section 6, item 2) |
| `AdminAppspaceSelection`, `AdminAppspaceFilter` | Admin UI appspace selection and per-request re-check (packages `admin`, `filter`; decision 7) |
| `AppspaceJobRunner`, `JobInteraction` | Unattended job work in one appspace (package `job`; decision 7) |

Tests that move with them: `AppspaceAccessGate_Test`, `BearerTokenVerifier_Test`, and the parts of `BearerTokenFilter_Test` that do not need Causeway.

Core also provides Spring Boot auto-configuration (`META-INF/spring/...AutoConfiguration.imports`) with `@ConditionalOnMissingBean`, so an application adds the dependency and receives the beans.

### 2.2 Causeway-aware classes in `indeftly.appspace.causeway`

Each Causeway-aware class extends or wires a core type. The core type keeps the logic. The Causeway type holds the framework binding. Every Causeway-bound class takes the `Causeway` prefix, so its module is visible from its name.

| Causeway-aware class | Core type it wraps | Notes |
|---|---|---|
| `CausewayBearerTokenAuthenticationStrategy` | `BearerTokenFilter` (verified user attribute) | Bridges the verified user to Causeway authentication. Returns `null` for non-bearer requests |
| `CausewayBearerAuthenticator`, `CausewayBearerAuthenticationRequest` | `AppspaceAccessGate` | Identity mapping (exact, case-sensitive match to `username`). Refused users produce no identity |
| `CausewayAppspaceAuthorizor` and `CausewayAppspaceAuthorizorConfig` | `AppspaceAccessStore` | Secman answer plus membership on the bound appspace |
| `CausewaySecmanUnlockedUserCheck` and `CausewayUnlockedUserConfig` | `UnlockedUserCheck` (core port) | Secman `applicationuser` lookup, `UNLOCKED` only. Moved out of core in the 15 Dec 2026 split |
| `CausewayAdminUiGateFilter` | `AdminUiGateFilter` | Ties the `ADMIN_UI` profile gate to Wicket |
| `CausewayJobInteraction` | `JobInteraction` (core port) | Runs each job in a Causeway interaction as the job's user. Moved from webapp `quartz/` (decision 9, 15 Dec 2026) |
| `CausewayGraphQlUserMementoProvider` | `AppspaceRequestContext` | Causeway user memento from the bound appspace |
| `CausewaySecmanAuthenticatorConfig` | none | Causeway configuration |
| `CausewayAdminAppspaceSelectionInitializer`, `CausewayAdminAppspaceSelectPage` | `AppspaceRequestContext` | Admin UI appspace selection and Wicket page |

### 2.3 Stays in each application

- `GraphQlVerifiedUserInterceptor` (`webapp/.../custom/auth`). It needs spring-graphql, which core does not allow (decision 7).
- Application jobs (for example `SampleJob`), application properties and the application's own schema migrations in `webapp/src/main/resources/db/migration/POSTGRESQL`.
- The shared provisioning scripts are in `indeftly-appspace-core/db/postgres` (moved 17 Dec 2026). The `appspaces_directory` migrations (formerly `appspaces_control`; the rename is `V2026.12.19.10.00`, moved into this module on 18 Dec 2026) are in `indeftly-appspace-core/src/main/resources/db/appspace/POSTGRESQL`. The Secman SQL (membership grant, Secman check and templates) is in `indeftly-appspace-causeway-secman-core/db/postgres`.

`AppspaceJobRunner` and `JobInteraction` are no longer app-specific. They moved to core under decision 7. Full inventory and test scripts: `APP_SPECIFIC_APPSPACE_CODE.md` and `resources/app-specific/`. Section 8 item 1 of that document is decided by decision 7 and is implemented. The document is updated to match (15 Dec 2026).


`AppspaceSessionListener` moves to `indeftly-appspace-eclipselink-core` (package `indeftly.appspace.eclipselink`). Its only framework dependency is EclipseLink (`SessionEventAdapter`, `Accessor`). It uses `AppspaceRequestContext` from core.

An application that uses neither Causeway nor EclipseLink needs only the core module.

### 2.4 Alternatives considered for the EclipseLink listener

- **A. Separate `indeftly-appspace-eclipselink-core` (chosen).** Keeps core free of EclipseLink. Cost: one more module to version.
- **B. Put it in core with EclipseLink as an optional dependency.** Fewer modules. Core gains an optional dependency, and apps must avoid loading the class when EclipseLink is absent.
- **C. Put it in `indeftly-appspace-causeway-core`.** Couples a non-Causeway hook to Causeway. Not chosen.
- **D. Keep it in each application.** Duplicates session-cleanup logic across apps that share the schema. Not chosen.

## 3. Decisions

| # | Decision | Status |
|---|---|---|
| 1 | Base packages: `indeftly.appspace` (core), `indeftly.appspace.causeway` (Causeway), `indeftly.appspace.eclipselink` (EclipseLink). Rename from `domainapp.webapp.custom.*`. | Decided 14 Dec 2026 |
| 2 | Causeway-aware module `indeftly-appspace-causeway-core` is created now, and depends on core. | Decided 14 Dec 2026 |
| 3 | `AppspaceSessionListener` moves to `indeftly-appspace-eclipselink-core`, which depends on core. | Decided 14 Dec 2026 (option A) |
| 4 | Configuration keys: keep the current key names through Phases 1 to 4, so there is no behaviour change. Moving them under `indeftly.appspace.*` is a separate change in Phase 5 with its own tests. **Done 15 Dec 2026 for the Spring-bound keys:** `indeftly.appspace.auth.{jwk-set-uri,issuer,audience}` and `indeftly.appspace.cookies.secure`. The former keys are still read as a fallback when the new key is unset. **Not moved, closed 15 Dec 2026:** `eclipselink.session-event-listener`, `eclipselink.appspace.{default-id,search-path}` keep their names. Causeway forwards only `eclipselink.*` properties into the EclipseLink session, and the listener reads them from there. The rename covers only the Spring-bound keys, with no behaviour change. No bridge is planned. | Decided 14 Dec 2026 (Phase 0); amended and closed 15 Dec 2026 |
| 5 | Database ownership: the library ships the SQL as versioned, documented resources. Each application applies it through its own Flyway. Applications sharing a database must run the same `appspaces_directory` version (formerly `appspaces_control`, renamed 18 Dec 2026). | Decided 14 Dec 2026 (Phase 0) |
| 6 | Location and build: groupId `indeftly-appspace`; artifactId equals the project name (`indeftly-appspace-core`, `indeftly-appspace-causeway-core`, `indeftly-appspace-eclipselink-core`). Location `/home/dentoneast/Development/projects/indeftly/<artifactId>`, each with its own parent POM and structure modelled on `fsl-tally-core`. | Decided 14 Dec 2026 (Phase 0) |
| 7 | Classes in `APP_SPECIFIC_APPSPACE_CODE.md` section 8, item 1: `AppspaceJobRunner`, `JobInteraction`, `AdminAppspaceSelection` and `AdminAppspaceFilter` move to core, because they use only core types (Spring Web and servlet are in core's allowed set). `GraphQlVerifiedUserInterceptor` stays in the webapp, because it needs spring-graphql, which core does not allow. This overrides the 2.3 bullet. | Decided 14 Dec 2026 (Phase 0). Implemented: core packages `job`, `admin`, `filter` (checked 15 Dec 2026) |
| 8 | Core sub-packages: `auth` (`BearerTokenVerifier`), `filter` (servlet filters), `access` (gate, store, JDBC store), `admin` (`AdminAppspaceSelection`), `job` (`AppspaceJobRunner`, `JobInteraction`), `context` (`AppspaceRequestContext`). `AppspaceAutoConfiguration` stays at `indeftly.appspace`. | Decided 14 Dec 2026 (Phase 2) |
| 9 | Causeway sub-packages, mirroring decision 8: `auth` (`CausewayBearerTokenAuthenticationStrategy`, `CausewayBearerAuthenticator`, `CausewayBearerAuthenticationRequest`, `CausewayBearerAuthenticatorConfig`), `access` (`CausewayAppspaceAuthorizor`, `CausewayAppspaceAuthorizorConfig`), `admin` (`CausewayAdminAppspaceSelectPage`, `CausewayAdminAppspaceSelectionInitializer`, `CausewayAdminAppspaceSelectionConfig`), `context` (`CausewayGraphQlUserMementoProvider`), `job` (`CausewayJobInteraction`, `CausewayJobConfig`). `CausewayAppspaceAutoConfiguration` stays at `indeftly.appspace.causeway`. Bridge classes stay package-private; each sub-package's config declares their beans. | Decided 14 Dec 2026 (Phase 3); `job` added 15 Dec 2026 |
| 10 | Default appspace slug is `appspace000` (was `default`); the UUID `00000000-0000-0000-0000-000000000001` and `eclipselink.appspace.default-id` are unchanged. Slugs such as `appspace000` and `appspace001` are names only. Schema per appspace is a separate decision and is not made here (it stays open, and nothing in this plan depends on it). Applied by app migration `V2026.12.18.10.00`. | Decided 18 Dec 2026 |

## 4. Migration order

Each step must keep the webapp green.

1. Create `indeftly-appspace-core`. Copy the framework-neutral classes (2.1) and their tests. Run the core tests.
2. Make `webapp` depend on core. Delete the moved copies, rename packages to `indeftly.appspace`, and fix imports. Run the webapp suite. Expected: 109 tests pass, no behaviour change.
3. Add core auto-configuration and simplify the webapp's component scan.
4. Create `indeftly-appspace-causeway-core` with the classes in 2.2. Move the Causeway-bound pieces out of `webapp` and run the webapp suite again.
5. Create `indeftly-appspace-eclipselink-core` with `AppspaceSessionListener`. Run its tests and the webapp suite.
6. Re-run the live bearer, cookie, and appspace checks on the webapp. Results should match the 14 Dec evidence.
7. Update the plan and recipe docs with the new module layout.

## 4a. Phases

Phases group the migration steps in section 4. Each phase ends with a gate. Do not start the next phase until its gate passes.

### Phase 0: Decisions and baseline — DONE

- Resolve open decisions 4 (config keys), 5 (database ownership) and 6 (location and build). Done, see section 3.
- Resolve the conflict in 2.3 about `AppspaceJobRunner`, `JobInteraction`, `AdminAppspaceSelection` and `AdminAppspaceFilter`. Done, decision 7.
- Record the baseline: `mvn -pl webapp -am test` gives 109 tests, 0 failures, BUILD SUCCESS (14 Dec 2026).

Gate: decisions 4 to 7 are decided, and the baseline is green. Passed.

### Phase 1: Core library (step 1) — DONE

- Create `indeftly-appspace-core` with its parent POM.
- Copy the framework-neutral classes in 2.1 and their tests.

Gate: core tests pass. The webapp is unchanged. Passed (14 Dec 2026): 69 tests, 0 failures, Java 17.
Done: the parent POM and the three modules exist, with READMEs. Two bridge tests (`AdminUiGateFilter_Test`,
`BearerTokenFilter_Test`) that need Causeway were held back for Phase 3. Phase 3 kept them in the webapp. The gate
tests for `AdminUiGateFilter` are in core. The 109-test count reconciles as 69 in core plus 2 held back plus 38 in the webapp.
Still open from Phase 1: none. The `AdminUiGateFilter` profile name was made configurable on 15 Dec 2026 (section 6, item 2). The Causeway table
query in `JdbcAppspaceAccessStore` was resolved on 15 Dec 2026 (section 6, item 3).

### Phase 2: Webapp adopts core (steps 2 and 3) — DONE

- Make `webapp` depend on core. Delete the moved copies, rename packages to `indeftly.appspace`, and fix imports.
- Add core auto-configuration and simplify the webapp component scan.

Gate: webapp suite passes with 109 tests, and there is no behaviour change.

Core sub-packages (decision 8): `auth`, `filter`, `access`, `admin`, `job`, `context`, with `AppspaceAutoConfiguration`
at the root. Done with `package-info.java` summaries. Core 69 tests and webapp 40 tests pass after the regrouping.

Done (14 Dec 2026): the webapp depends on `indeftly-appspace-core` (1.0.0-SNAPSHOT). The moved main classes and tests
are deleted from `causeway-app-simplemultitenancy/webapp`, and imports point at `indeftly.appspace`. Core is
auto-configured by `AppspaceAutoConfiguration`, with `@ConditionalOnMissingBean` on each bean. The webapp component
scan needed no change, because the moved classes are no longer in `domainapp.webapp`. Two bridge tests stay in the webapp.
Counts: core 69 plus webapp 40 (38 webapp tests plus 2 bridge tests) = 109, all passing. Changes are uncommitted on branch
`extract-core`. Core also changed: `AppspaceAccessStore.AppspaceAccess(boolean, String)` is public, for the webapp tests.

Database run (14 Dec 2026): the webapp started against the compose Postgres (`localhost:15433`, database
`simplemultitenancy`) with profile `POSTGRESQL`. The runtime role `appuser_runtime` served the app and `appuser_migrator`
ran Flyway. Startup took about 15 seconds. Live checks on port 8081: `/` returns 200, `/restful/` returns 401 without a
token, `/wicket/` returns 404. Bearer auth is unconfigured (no JWKS URI, issuer or audience), so every bearer token is
refused. Webapp suite: 40 tests, 0 failures, BUILD SUCCESS. The suite does not boot a Spring context, so it does not
exercise Postgres. Closed in Phase 3. An earlier start log showed EclipseLink SQL errors against H2 (`Column "name" not found`) and a
503 on `/restful/`. The current log at `/tmp/webapp-postgres-run.log` shows neither. The Phase 3 clean live run confirmed this.

### Phase 3: Causeway module (step 4) — DONE

- Create `indeftly-appspace-causeway-core` with the classes in 2.2.
- Move the Causeway-bound pieces out of `webapp`.

Gate: webapp suite passes. Check for duplicate beans (see Risks). Passed (15 Dec 2026): suite green (causeway 24, webapp 20), and the live Postgres run is clean. `indeftly-appspace-causeway-core` holds the Causeway-bound classes under `indeftly.appspace.causeway`,
with Causeway prefixes. They are registered by `CausewayAppspaceAutoConfiguration` (imports file). It has no ordering
against Secman, because it does not register a Secman authenticator. The Causeway-bound files are removed from the webapp. The
webapp depends on the causeway module, and `causeway.viewer.restfulobjects.authentication.strategy-class-name` points at
`CausewayBearerTokenAuthenticationStrategy`.

Counts (14 Dec 2026, `mvn test`): core 69, causeway 24 (11 authorizor, 7 authenticator, 2 strategy, 4 context), webapp 20.
Total 113. The earlier total of 109 had 20 Causeway tests in the webapp. Those moved to the causeway module, and the
4 context tests are new. The causeway module and the webapp suite both exit 0.

Packages (decision 9, 14 Dec 2026): the Causeway classes are split into `auth`, `access`, `admin` and `context`, mirroring
core. Each of `auth`, `access` and `admin` has a `*Config` class that declares its beans, and the root auto-configuration
imports them. The bridge classes stay package-private. Tests moved to the matching packages. Counts unchanged after the
move: causeway 24, webapp 20.

Secman authenticator: there is no explicit Secman configuration class in the causeway module or the webapp. Secman's own
`AuthenticatorSecmanAutoConfiguration` registers the password authenticator (`causeway.ext.secman.AuthenticatorSecman`).
The causeway module adds only `causewayBearerAuthenticator`. The context test imports Secman's auto-configuration as a
regular configuration, and it shows exactly one password authenticator alongside the bearer authenticator.

Duplicate-bean check without a database: the context test loads the Causeway and Secman auto-configurations together,
with mocked dependencies. The `Authenticator` beans are `causeway.ext.secman.AuthenticatorSecman` and
`causewayBearerAuthenticator`, and each Causeway bean appears once.

Live gate (15 Dec 2026, PASSED): the webapp was packaged with `-Dspring.profiles.active=POSTGRESQL` (the driver is in the
jar) and started on port 8090 against the compose Postgres (`127.0.0.1:15433`, database `simplemultitenancy`, PostgreSQL 17.12).
The runtime role `appuser_runtime` served the app, and `appuser_migrator` ran Flyway (17 migrations validated). Startup took
about 25 seconds. The log has no bean-override or duplicate-bean error, so Causeway registers one `Authenticator` per type
and no duplicate beans. Live checks: `/` 200, `/restful/` 401 without a token, `/restful/` 401 with a bogus bearer token,
`/restful/` 401 with Basic auth, `/wicket/` 404. The log has no SQL errors and no 503. The only WARN lines are the expected
ones: bearer auth unconfigured, email not configured, and `open-in-view` default. The log is in
`docs/test-evidence/2026-12-15-phase3-postgres-gate.log`. This also closes the Phase 2 open item (H2 SQL errors and 503),
which did not recur on a clean run.

### Phase 4: EclipseLink module (step 5) — DONE

- Create `indeftly-appspace-eclipselink-core` with `AppspaceSessionListener`.

Gate: its tests pass, and the webapp suite passes. Passed (15 Dec 2026).

Done: `AppspaceSessionListener` and `AppspaceSessionListener_Test` moved to `indeftly-appspace-eclipselink-core`, package
`indeftly.appspace.eclipselink`, unchanged apart from the package. The module depends on core and on EclipseLink
`org.eclipse.persistence.core` 4.0.9 (the version in causeway-bom 3.6.0). The webapp depends on the module, the old
webapp copies are deleted, and `eclipselink.session-event-listener` now names `indeftly.appspace.eclipselink.AppspaceSessionListener`.
Counts (`mvn install` and `mvn test`): core 69, causeway 24, eclipselink 12, webapp 8. Total 113, unchanged. Listener
registration is by class name, so no bean ordering or duplicate-bean risk applies. No live Postgres run was done in this phase. The Phase 5 live run did exercise the listener, because every request
acquires a connection under the POSTGRESQL profile. The listener-specific check (`app.current_appspace` and `search_path`
on the connection) was run on 15 Dec 2026 and passed. Results are in `docs/test-evidence/2026-12-15-listener-live-check/`. See section 6, item 6.

### Phase 5: Verification and documentation (steps 6 and 7) — DONE

- Re-run the live bearer, cookie and appspace checks. Results must match the 14 Dec evidence.
- Update the plan and recipe docs with the new module layout.

Gate: live checks match, and the docs describe the new layout. Passed (15 Dec 2026).

Done: the webapp jar was built with `-Dspring.profiles.active=POSTGRESQL` on the Phase 4 tree and run with profiles
`POSTGRESQL,ADMIN_UI` on port 38080 against a throwaway `postgres:17` (`127.0.0.1:36433`). The runtime role was
`appuser_runtime`. The 14 Dec scripts ran unchanged. Results, saved in `docs/test-evidence/2026-12-15-phase5-live-checks/`:

| Check | 14 Dec | 15 Dec |
| --- | --- | --- |
| `bearer-cookie-test.sh` | 16/16 | 16/16 |
| `cookie-reuse-test.sh` | 11/11 | 11/11 |
| `admin-cookie-test.sh` | matches | matches |
| `fixation-test.sh` | regenerated: yes | regenerated: yes |

The idle-expiry test was re-run on 15 Dec 2026 with a separate 60-second app on port 38082 (`2026-12-15-idle-expiry-live-check/`). Session ID changed at login, the session was live before the idle wait, and after 75 s the request redirected to `/wicket/signin`. Same result as 14 Dec. The default 15-minute timeout was run on 15 Dec 2026 as well (port 38083, no override, 960 s idle): the session redirected to `/wicket/signin` (`2026-12-15-idle-expiry-default-timeout/`).

Re-run after the store split (15 Dec 2026, commit `1fce79c`, which moves the Secman unlocked check into `indeftly-appspace-causeway-core`). The same scripts and the same throwaway database were used against the rebuilt webapp. Results are in `docs/test-evidence/2026-12-15-split-rerun-live-checks/`: bearer 16/16, cookie reuse 11/11, admin matches 14 Dec, fixation regenerated. The app log has no errors. The pre-split run is kept in `2026-12-15-phase5-live-checks/`.

Recipe: `causeway-app-simplemultitenancy/docs/MULTITENANCY_IMPLEMENTATION_RECIPE.md` now lists the new module layout, and
the old `domainapp.webapp.custom` classes are removed from the file list. Dated entries keep their old class names.

Key rename from decision 4, done 15 Dec 2026 for the Spring-bound keys. `indeftly.appspace.auth.{jwk-set-uri,issuer,audience}`
and `indeftly.appspace.cookies.secure` replace the former keys, which still work as a fallback when the new key is unset.
New key without a former key: `indeftly.appspace.admin-ui.profile` (default `ADMIN_UI`) sets the Spring profile that enables `/wicket`.
Tests: core `AppspaceConfigurationKeys_Test` (11), webapp `CookieSecureConfig_Test` (5). The `eclipselink.*` listener keys
are not moved, because Causeway forwards only `eclipselink.*` into the session (decision 4). The live checks were re-run
with the new keys on 15 Dec 2026: bearer 16/16, cookie reuse 11/11, admin matches. Results are in
`docs/test-evidence/2026-12-15-rename-live-checks/`.

## 5. Risks

- **Security boundaries.** The bearer and appspace checks must keep the same order, the same audit writes, and the same `finally` clearing of `AppspaceRequestContext`. Verify with the existing tests, not by reading the code alone.
- **Bean clashes.** A shared ThreadLocal and Spring component scan can cause duplicate beans. Use `@ConditionalOnMissingBean` or distinct bean names.
- **Version drift.** Applications that share a database must agree on the schema version and on the library versions.
- **Causeway-bound code moves before a second application needs it.** Step 4 is done now, as decided. Keep the webapp suite green as the check.

## 6. Open items

Decisions 1 to 9 are all decided (section 3). All open items are resolved.

1. ~~**`eclipselink.*` key bridge**~~ (decision 4) Resolved 15 Dec 2026: the `eclipselink.*` keys keep their names, with no bridge and no behaviour change. Only the Spring-bound keys were renamed (see Phase 5).
2. ~~**`AdminUiGateFilter` profile name**~~ Resolved 15 Dec 2026: the profile name is configurable with `indeftly.appspace.admin-ui.profile`. The default is `ADMIN_UI`, so no deployment changes. Core tests: `AdminUiGateFilter_Test` (6) and `AppspaceConfigurationKeys_Test` (11).
3. ~~**`JdbcAppspaceAccessStore` Causeway table.**~~ Resolved 15 Dec 2026 (commit `1fce79c`; tests green: core 73, causeway 29, webapp 8). The Secman query moved to `CausewaySecmanUnlockedUserCheck` in the causeway module, behind core's `UnlockedUserCheck` port. Core's store keeps the three directory functions (called `appspaces_control` until the 18 Dec 2026 rename). Checked live on 15 Dec after the split (see Phase 5).
4. ~~**`CausewayJobInteraction`**~~ Resolved 15 Dec 2026: moved to `indeftly-appspace-causeway-core` (package `indeftly.appspace.causeway.job`), listed in 2.2, decision 9. The webapp copy was deleted. Causeway-core tests pass (33 including the bridge tests) and the webapp suite passes (13 tests).
5. ~~**Idle-expiry live test**~~ Resolved 15 Dec 2026 with a 60-second app on port 38082: session expired after 75 s idle, as on 14 Dec (`2026-12-15-idle-expiry-live-check/`). The 15-minute default was also run: 960 s idle, redirect to `/wicket/signin` (`2026-12-15-idle-expiry-default-timeout/`).
6. ~~**Listener live check.**~~ Resolved 15 Dec 2026. On a live run against the POSTGRESQL profile, the listener set `app.current_appspace` to the verified token's appspace (default `…0001` and second `…0002`) and to the default-id for a session request with no bearer token. It set `search_path` to `simple, public` each time and reset both on release. Statement logging captured the bound values (`docs/test-evidence/2026-12-15-listener-live-check/`).
