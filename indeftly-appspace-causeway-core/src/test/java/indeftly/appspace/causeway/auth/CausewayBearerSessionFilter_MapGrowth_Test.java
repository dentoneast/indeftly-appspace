package indeftly.appspace.causeway.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.apache.causeway.applib.services.iactnlayer.InteractionService;
import org.apache.causeway.core.security.authentication.manager.AuthenticationManager;

/**
 * Finding F3 measurement, in process. Drives the real {@link AuthenticationManager} with bearer requests, as
 * {@link CausewayBearerTokenAuthenticationStrategy} does, and reads its {@code userByValidationCode} map size.
 * <p>
 * Without {@link CausewayBearerSessionFilter} the map grows by one entry per request. With the filter it returns to
 * zero after each request, so its size never exceeds one. Only the {@link InteractionService} is a stub; the manager,
 * its validation-code map and the filter are the real classes.
 */
class CausewayBearerSessionFilter_MapGrowth_Test {

    private static final int REQUESTS = 10_000;
    private static final String SUBJECT = "sven";

    @Test
    void withoutTheFilterTheMapGrowsByOneEntryPerBearerRequest() throws Exception {
        var manager = newManager();

        for (int i = 0; i < REQUESTS; i++) {
            manager.authenticate(new CausewayBearerAuthenticationRequest(SUBJECT));
        }

        int size = mapSize(manager);
        System.out.printf("F3 measurement, without filter: %d requests -> userByValidationCode size %d%n", REQUESTS, size);
        assertEquals(REQUESTS, size);
    }

    @Test
    void withTheFilterTheMapReturnsToZeroAfterEveryBearerRequest() throws Exception {
        var manager = newManager();
        var filter = new CausewayBearerSessionFilter(manager);
        int maxSeen = 0;

        for (int i = 0; i < REQUESTS; i++) {
            var interactionContext = manager.authenticate(new CausewayBearerAuthenticationRequest(SUBJECT));
            maxSeen = Math.max(maxSeen, mapSize(manager)); // peak while the request is in flight
            var request = new MockHttpServletRequest("GET", "/restful/objects/x");
            request.setAttribute(CausewayBearerTokenAuthenticationStrategy.AUTHENTICATED_USER_ATTR,
                    interactionContext.getUser());

            filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        }

        int size = mapSize(manager);
        System.out.printf("F3 measurement, with filter: %d requests -> userByValidationCode size %d (max during run %d)%n",
                REQUESTS, size, maxSeen);
        assertEquals(0, size);
        assertEquals(1, maxSeen);
    }

    private static AuthenticationManager newManager() {
        var interactions = mock(InteractionService.class);
        when(interactions.callAnonymous(any())).thenAnswer(invocation -> {
            Callable<?> callable = invocation.getArgument(0);
            return callable.call();
        });
        var authenticator = new CausewayBearerAuthenticator(subject -> Optional.of(subject));
        return new AuthenticationManager(
                List.of(authenticator),
                interactions,
                length -> UUID.randomUUID().toString(),
                Optional.empty(),
                List.of());
    }

    private static int mapSize(final AuthenticationManager manager) throws ReflectiveOperationException {
        var field = AuthenticationManager.class.getDeclaredField("userByValidationCode");
        field.setAccessible(true);
        return ((Map<?, ?>) field.get(manager)).size();
    }
}
