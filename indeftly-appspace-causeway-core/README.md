# indeftly-appspace-causeway-core

Causeway-aware appspace and bearer-auth bindings. Phase 3 of the appspace core extraction plan.

- Coordinates: `indeftly-appspace:indeftly-appspace-causeway-core:1.0.0-SNAPSHOT`
- Base package: `indeftly.appspace.causeway`
- Depends on `indeftly-appspace-core`. It has no Secman dependency: the Secman adapters are in `indeftly-appspace-causeway-secman-core`. It imports the Causeway BOM (`causeway.version` 3.6.0) once Causeway
  dependencies are added in Phase 3.

## Packages

- `indeftly.appspace.causeway` : `CausewayAppspaceAutoConfiguration` (imports the sub-package configurations and scans the GraphQL provider)
- `auth` : `CausewayBearerTokenAuthenticationStrategy` (public, selected by `causeway.viewer.restfulobjects.authentication.strategy-class-name`), `CausewayBearerAuthenticator`, `CausewayBearerAuthenticationRequest` (package-private), `CausewayBearerAuthenticatorConfig`
- `access` : `CausewayAppspaceAuthorizor`, `CausewayAppspaceAuthorizorConfig`
- `admin` : `CausewayAdminAppspaceSelectPage` (public), `CausewayAdminAppspaceSelectionInitializer`, `CausewayAdminAppspaceSelectionConfig`
- `context` : `CausewayGraphQlUserMementoProvider`

Package-private classes are registered through the package's configuration, so the trust boundary is not widened.
The Secman password authenticator is Secman's own; this module does not register a second one.

## Build

```
mvn -B test     # from the parent directory
```
