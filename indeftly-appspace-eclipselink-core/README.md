# indeftly-appspace-eclipselink-core

EclipseLink connection context for appspaces. Phase 4 of the appspace core extraction plan.

- Coordinates: `indeftly-appspace:indeftly-appspace-eclipselink-core:1.0.0-SNAPSHOT`
- Base package: `indeftly.appspace.eclipselink`
- Depends on `indeftly-appspace-core`. It does not depend on `indeftly-appspace-causeway-core`.

## Status

Empty. Phase 4 moves `AppspaceSessionListener` here from the webapp (`domainapp.webapp.custom.appspace`). The listener
uses `SessionEventAdapter` and `Accessor` from EclipseLink, and `AppspaceRequestContext` from core. Its test
(`AppspaceSessionListener_Test`) moves with it.

## Build

```
mvn -B test     # from the parent directory
```
