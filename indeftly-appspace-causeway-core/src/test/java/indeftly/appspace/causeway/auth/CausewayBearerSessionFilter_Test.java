package indeftly.appspace.causeway.auth;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.core.security.authentication.manager.AuthenticationManager;

class CausewayBearerSessionFilter_Test {

    private static final UserMemento USER =
            UserMemento.ofNameAndRoleNames("alice", Stream.empty()).withAuthenticationCode("code-1");

    @Test
    void closesTheSessionOfAnAuthenticatedRequestAfterTheChainRuns() throws Exception {
        var manager = mock(AuthenticationManager.class);
        var request = new MockHttpServletRequest("GET", "/restful/objects/x");
        request.setAttribute(CausewayBearerTokenAuthenticationStrategy.AUTHENTICATED_USER_ATTR, USER);
        var chain = new MockFilterChain();

        new CausewayBearerSessionFilter(manager).doFilter(request, new MockHttpServletResponse(), chain);

        verify(manager).closeSession(USER);
    }

    @Test
    void doesNothingForARequestThatWasNotAuthenticated() throws Exception {
        var manager = mock(AuthenticationManager.class);
        var request = new MockHttpServletRequest("GET", "/actuator/health");

        new CausewayBearerSessionFilter(manager).doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        verify(manager, never()).closeSession(any());
    }

    @Test
    void closesTheSessionEvenWhenTheChainFails() {
        var manager = mock(AuthenticationManager.class);
        var request = new MockHttpServletRequest("GET", "/restful/objects/x");
        request.setAttribute(CausewayBearerTokenAuthenticationStrategy.AUTHENTICATED_USER_ATTR, USER);
        var failingChain = new MockFilterChain() {
            @Override
            public void doFilter(final jakarta.servlet.ServletRequest req, final jakarta.servlet.ServletResponse res) {
                throw new IllegalStateException("handler failed");
            }
        };

        assertThrows(IllegalStateException.class,
                () -> new CausewayBearerSessionFilter(manager).doFilter(request, new MockHttpServletResponse(), failingChain));

        verify(manager).closeSession(USER);
    }
}
