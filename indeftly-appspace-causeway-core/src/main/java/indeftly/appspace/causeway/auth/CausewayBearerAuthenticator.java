package indeftly.appspace.causeway.auth;

import java.util.stream.Stream;

import org.apache.causeway.applib.services.iactnlayer.InteractionContext;
import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.core.security.authentication.AuthenticationRequest;
import org.apache.causeway.core.security.authentication.Authenticator;

/**
 * Accepts only {@link CausewayBearerAuthenticationRequest}, which is produced solely by the strategy from a verified token.
 * <p>
 * Identity mapping (plan 4B, step 2) is delegated to {@link BearerUserResolver}. The subject is matched there, exactly
 * and case-sensitively, against the identity store, and only an unlocked user is returned. The interaction is opened for
 * the name the resolver returns. Users are global; appspace membership scopes them, not this class.
 * <p>
 * A subject that the resolver does not map to an unlocked user is refused, so a token for an unknown subject never opens an
 * interaction. There is no password check: the signature was verified upstream.
 */
class CausewayBearerAuthenticator implements Authenticator {

    private final BearerUserResolver resolver;

    CausewayBearerAuthenticator(final BearerUserResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public boolean canAuthenticate(final Class<? extends AuthenticationRequest> authenticationRequestClass) {
        return CausewayBearerAuthenticationRequest.class.isAssignableFrom(authenticationRequestClass);
    }

    @Override
    public InteractionContext authenticate(final AuthenticationRequest request, final String code) {
        var subject = request.getName();
        if (subject == null) {
            return null;
        }
        return resolver.resolveUnlockedUsername(subject)
                .map(username -> InteractionContext.ofUserWithSystemDefaults(
                        UserMemento.ofNameAndRoleNames(username, Stream.empty()).withAuthenticationCode(code)))
                .orElse(null);
    }

    @Override
    public void logout() {
        // nothing to do; the AuthenticationManager invalidates the validation code
    }
}
