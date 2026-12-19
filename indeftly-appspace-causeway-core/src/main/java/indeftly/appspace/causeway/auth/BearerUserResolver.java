package indeftly.appspace.causeway.auth;

import java.util.Optional;

/**
 * Port (plan 4B, Secman split S2): maps a verified token subject to the stored name of an unlocked user in the identity
 * store. The implementation lives in {@code indeftly-appspace-causeway-secman-core}, so this module has no Secman
 * dependency.
 * <p>
 * An implementation returns the stored name only when a user matches the subject exactly and is unlocked. It returns
 * empty otherwise, and {@link CausewayBearerAuthenticator} then refuses the request.
 */
public interface BearerUserResolver {

    Optional<String> resolveUnlockedUsername(String subject);
}
