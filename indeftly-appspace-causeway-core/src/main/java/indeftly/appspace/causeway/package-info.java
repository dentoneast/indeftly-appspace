/**
 * Causeway-aware appspace bindings, split by concern: {@code auth} (bearer authentication), {@code access} (authorization),
 * {@code admin} (Admin UI selection) and {@code context} (GraphQL user). {@link indeftly.appspace.causeway.CausewayAppspaceAutoConfiguration}
 * imports the configurations of the sub-packages and scans the GraphQL provider.
 */
package indeftly.appspace.causeway;
