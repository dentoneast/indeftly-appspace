# indeftly-appspace

Shared appspace and bearer-auth libraries, extracted from `causeway-app-simplemultitenancy` (`webapp`).

- Plan: `indeftly-appspace-core/docs/APPSPACE_CORE_EXTRACTION_PLAN.md`. This is the single copy. Shared docs and
  test evidence live in `indeftly-appspace-core/docs/`.
- Status: Phases 0 to 5 are done. Open items are in section 6 of the plan.

| Module | Artifact | Package | Depends on |
|---|---|---|---|
| `indeftly-appspace-core` | `indeftly-appspace:indeftly-appspace-core` | `indeftly.appspace` | none (no Causeway, no EclipseLink) |
| `indeftly-appspace-causeway-core` | `indeftly-appspace:indeftly-appspace-causeway-core` | `indeftly.appspace.causeway` | core |
| `indeftly-appspace-causeway-secman-core` | `indeftly-appspace:indeftly-appspace-causeway-secman-core` | `indeftly.appspace.causeway.secman` | core, causeway-core |
| `indeftly-appspace-eclipselink-core` | `indeftly-appspace:indeftly-appspace-eclipselink-core` | `indeftly.appspace.eclipselink` | core |

The Causeway and EclipseLink modules do not depend on each other.

## Consumers

`causeway-app-simplemultitenancy/webapp` depends on all four modules, including `indeftly-appspace-causeway-secman-core`. The modules are auto-configured or loaded by
class name, so the webapp needs no copies of these classes.

Requirements for an application:

- **Unlocked-user check.** The core store bean needs an `UnlockedUserCheck` bean. Causeway supplies one
  (`CausewaySecmanUnlockedUserCheck`). Without one, startup fails with a message naming the port. An application that
  supplies its own `AppspaceAccessStore` does not need one. The check fails closed: a null result denies access.
- **EclipseLink session listener.** Set `eclipselink.session-event-listener=indeftly.appspace.eclipselink.AppspaceSessionListener`.

Configuration keys (decision 4, closed 15 Dec 2026): the Spring-bound keys are `indeftly.appspace.*`, and the former keys still work as a fallback. The `eclipselink.*` listener keys keep their names, with no bridge and no behaviour change.

## Versions

- Java 17 (`maven.compiler.release` 17)
- Spring Boot 3.5.13 (imported BOM), same as the source project
- Causeway 3.6.0 (`causeway.version`), same as the source project. The Causeway BOM is imported in the Causeway module.
- nimbus-jose-jwt 10.0.2, Surefire 3.7.0 (pinned in the parent)

## Build

```
mvn -B test     # from this directory; builds all three modules
```

Tests use the `*_Test` naming convention (Surefire includes are set in the parent POM).

Last recorded results (15 Dec 2026, after the store split):

| Suite | Result |
|---|---|
| `indeftly-appspace-core` | 87 tests passed |
| `indeftly-appspace-causeway-core` | 29 tests passed |
| `causeway-app-simplemultitenancy/webapp` (`mvn -B test`) | 8 tests passed |

Live checks against Postgres are recorded in `indeftly-appspace-core/docs/test-evidence/`.

## Open items

These are tracked in section 6 of the plan:

All items are resolved. Items 1 to 6 of section 6 are closed.

1. ~~Configuration key rename (decision 4)~~ Resolved 15 Dec 2026: the Spring-bound keys are `indeftly.appspace.*`. The `eclipselink.*` keys keep their names, with no bridge.
2. ~~`AdminUiGateFilter` profile name~~ Resolved 15 Dec 2026: configurable with `indeftly.appspace.admin-ui.profile` (default `ADMIN_UI`).
3. ~~`CausewayJobInteraction`~~ Resolved 15 Dec 2026: moved to `indeftly-appspace-causeway-core` (`indeftly.appspace.causeway.job`).
4. ~~Idle-expiry live test~~ Resolved 15 Dec 2026: 60-second app and 15-minute default both redirect to `/wicket/signin` after idle.
5. ~~Listener live check~~ Resolved 15 Dec 2026: `app.current_appspace` and `search_path` set and reset on the connection (`docs/test-evidence/2026-12-15-listener-live-check/`).
