# indeftly-appspace

Shared appspace and bearer-auth libraries, extracted from `causeway-app-simplemultitenancy` (`webapp`).
Plan: `docs/APPSPACE_CORE_EXTRACTION_PLAN.md` (copy in `indeftly-appspace-core/docs/`).

| Module | Artifact | Package | Status |
|---|---|---|---|
| `indeftly-appspace-core` | `indeftly-appspace:indeftly-appspace-core` | `indeftly.appspace` | Phase 1 done |
| `indeftly-appspace-causeway-core` | `indeftly-appspace:indeftly-appspace-causeway-core` | `indeftly.appspace.causeway` | Empty, Phase 3 |
| `indeftly-appspace-eclipselink-core` | `indeftly-appspace:indeftly-appspace-eclipselink-core` | `indeftly.appspace.eclipselink` | Empty, Phase 4 |

## Versions

- Java 17 (`maven.compiler.release` 17)
- Spring Boot 3.5.13 (imported BOM), same as the source project
- Causeway 3.6.0 (`causeway.version`), same as the source project. The Causeway BOM is imported in the Causeway module (Phase 3)
- nimbus-jose-jwt 10.0.2, Surefire 3.7.0 (pinned in the parent)

## Build

```
mvn -B test     # from this directory; builds all three modules
```

Tests use the `*_Test` naming convention (Surefire includes are set in the parent POM).

## Source

The parent POM and all three module POMs are new. The sources in `indeftly-appspace-core` are copies of the webapp
classes, with packages renamed from `domainapp.webapp.custom.{auth,appspace}` to `indeftly.appspace`. The webapp is
unchanged and still has its own copies until Phase 2.
