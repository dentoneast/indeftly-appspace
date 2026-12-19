/**
 * Causeway authentication. {@link indeftly.appspace.causeway.auth.CausewayBearerTokenAuthenticationStrategy} bridges the
 * verified bearer identity into Causeway. {@link indeftly.appspace.causeway.auth.CausewayBearerAuthenticator} maps that
 * identity through {@link indeftly.appspace.causeway.auth.BearerUserResolver}, a port implemented in
 * {@code indeftly-appspace-causeway-secman-core}, and accepts only its own request type, so the trust boundary stays
 * inside this package.
 */
package indeftly.appspace.causeway.auth;
