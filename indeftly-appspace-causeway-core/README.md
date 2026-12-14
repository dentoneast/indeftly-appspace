# indeftly-appspace-causeway-core

Causeway-aware appspace and bearer-auth bindings. Phase 3 of the appspace core extraction plan.

- Coordinates: `indeftly-appspace:indeftly-appspace-causeway-core:1.0.0-SNAPSHOT`
- Base package: `indeftly.appspace.causeway`
- Depends on `indeftly-appspace-core`, and imports the Causeway BOM (`causeway.version` 3.6.0) once Causeway
  dependencies are added in Phase 3.

## Status

Empty. Phase 3 moves the Causeway-bound classes here (plan section 2.2):

- `CausewayBearerTokenAuthenticationStrategy` (the webapp's `BearerTokenAuthenticationStrategy`)
- `CausewayBearerAuthenticator`, `CausewayBearerAuthenticationRequest`
- `CausewayAppspaceAuthorizor`, `CausewayAppspaceAuthorizorConfig`
- `CausewayAdminUiGateFilter`
- `CausewayGraphQlUserMementoProvider` (the webapp's `GraphQlUserMementoProvider`)
- `CausewaySecmanAuthenticatorConfig`
- `CausewayAdminAppspaceSelectionInitializer`, `CausewayAdminAppspaceSelectPage`

Renaming to the `Causeway` prefix happens in Phase 3. Until then the webapp keeps the original names.

## Build

```
mvn -B test     # from the parent directory
```
