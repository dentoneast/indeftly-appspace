package indeftly.appspace.causeway.auth;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.core.security.authentication.manager.AuthenticationManager;

/**
 * Releases the Causeway authentication entry of a bearer request when the request ends (finding F3).
 * <p>
 * {@link CausewayBearerTokenAuthenticationStrategy} authenticates on every bearer request, and
 * {@link AuthenticationManager} keeps one entry per authentication until {@code closeSession}. The bearer path keeps no
 * state of its own, so the entry is not needed after the request. This filter closes it in {@code finally}, after the
 * chain has run. It does nothing for requests that were never authenticated.
 */
class CausewayBearerSessionFilter implements Filter {

    private final AuthenticationManager authenticationManager;

    CausewayBearerSessionFilter(final AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    @Override
    public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(request, response);
        } finally {
            if (request.getAttribute(CausewayBearerTokenAuthenticationStrategy.AUTHENTICATED_USER_ATTR)
                    instanceof UserMemento user) {
                authenticationManager.closeSession(user);
            }
        }
    }
}
