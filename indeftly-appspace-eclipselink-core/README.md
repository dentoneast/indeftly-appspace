# indeftly-appspace-eclipselink-core

EclipseLink connection context for appspaces. Phase 4 of the appspace core extraction plan.

- Coordinates: `indeftly-appspace:indeftly-appspace-eclipselink-core:1.0.0-SNAPSHOT`
- Base package: `indeftly.appspace.eclipselink`
- Depends on `indeftly-appspace-core`. It does not depend on `indeftly-appspace-causeway-core`.

## Status

Done (Phase 4). `indeftly.appspace.eclipselink.AppspaceSessionListener` sets the appspace and search path on each pooled
connection. Register it with `eclipselink.session-event-listener=indeftly.appspace.eclipselink.AppspaceSessionListener`.
The listener uses `SessionEventAdapter` and `Accessor` from EclipseLink (`org.eclipse.persistence.core`, 4.0.9), and
`AppspaceRequestContext` from core. Tests: 12 in `AppspaceSessionListener_Test`.

## Build

```
mvn -B test     # from the parent directory
```
