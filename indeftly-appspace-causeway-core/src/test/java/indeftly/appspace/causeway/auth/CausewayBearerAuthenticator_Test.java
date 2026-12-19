package indeftly.appspace.causeway.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import org.apache.causeway.core.security.authentication.AuthenticationRequest;

/**
 * The authenticator opens an interaction for the username that the {@link BearerUserResolver} returns, and refuses
 * when the resolver returns nothing. Exact matching and the lock check are tested with the Secman implementation, in
 * {@code indeftly-appspace-causeway-secman-core}.
 */
class CausewayBearerAuthenticator_Test {

    private static final String CODE = "validation-code";

    @Test
    void mapsToTheUsernameTheResolverReturns() {
        var authenticator = new CausewayBearerAuthenticator(subject -> Optional.of("alice"));

        var context = authenticator.authenticate(new CausewayBearerAuthenticationRequest("sub-1"), CODE);

        assertEquals("alice", context.getUser().getName());
        assertEquals(CODE, context.getUser().getAuthenticationCode());
    }

    @Test
    void refusesWhenTheResolverFindsNoUnlockedUser() {
        var authenticator = new CausewayBearerAuthenticator(subject -> Optional.empty());

        assertNull(authenticator.authenticate(new CausewayBearerAuthenticationRequest("bob"), CODE));
    }

    @Test
    void passesTheSubjectToTheResolverUnchanged() {
        var seen = new AtomicReference<String>();
        var authenticator = new CausewayBearerAuthenticator(subject -> {
            seen.set(subject);
            return Optional.empty();
        });

        authenticator.authenticate(new CausewayBearerAuthenticationRequest("Alice"), CODE);

        assertEquals("Alice", seen.get());
    }

    @Test
    void nullNameIsRefusedWithoutCallingTheResolver() {
        var calls = new AtomicInteger();
        var authenticator = new CausewayBearerAuthenticator(subject -> {
            calls.incrementAndGet();
            return Optional.of("alice");
        });

        assertNull(authenticator.authenticate(new CausewayBearerAuthenticationRequest(null), CODE));
        assertEquals(0, calls.get());
    }

    @Test
    void onlyBearerRequestsAreHandled() {
        var authenticator = new CausewayBearerAuthenticator(subject -> Optional.empty());

        assertTrue(authenticator.canAuthenticate(CausewayBearerAuthenticationRequest.class));
        assertFalse(authenticator.canAuthenticate(AuthenticationRequest.class));
    }

    /**
     * Trust boundary (plan 4B, step 4): the bridge and its request type are package-private, so code outside the
     * {@code auth} package cannot construct a pre-verified identity or name the authenticator.
     */
    @Test
    void bridgeIsNotVisibleOutsideThePackage() {
        assertFalse(Modifier.isPublic(CausewayBearerAuthenticator.class.getModifiers()));
        assertFalse(Modifier.isPublic(CausewayBearerAuthenticationRequest.class.getModifiers()));
    }
}
