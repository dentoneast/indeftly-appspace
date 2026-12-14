/**
 * Bearer-token verification. {@link indeftly.appspace.auth.BearerTokenVerifier} accepts only RS256 tokens from the
 * configured JWKS, issuer and audience, and refuses every token when that configuration is incomplete.
 */
package indeftly.appspace.auth;
