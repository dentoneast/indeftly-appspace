package indeftly.appspace.causeway.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import org.apache.causeway.core.security.authentication.AuthenticationRequest;
import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserRepository;
import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserStatus;
import org.apache.causeway.extensions.secman.jpa.user.dom.ApplicationUser;

/**
 * Identity mapping (plan 4B, step 2): a verified subject maps to exactly one unlocked Secman user, matched by the
 * stored {@code username} with an exact, case-sensitive comparison.
 */
class CausewayBearerAuthenticator_Test {

    private static final String CODE = "validation-code";

    @Test
    void unlockedUserIsMappedToItsStoredUsername() {
        var authenticator = new CausewayBearerAuthenticator(repositoryWith(user("alice", ApplicationUserStatus.UNLOCKED)));

        var context = authenticator.authenticate(new CausewayBearerAuthenticationRequest("alice"), CODE);

        assertEquals("alice", context.getUser().getName());
        assertEquals(CODE, context.getUser().getAuthenticationCode());
    }

    @Test
    void lockedUserIsRefused() {
        var authenticator = new CausewayBearerAuthenticator(repositoryWith(user("alice", ApplicationUserStatus.LOCKED)));

        assertNull(authenticator.authenticate(new CausewayBearerAuthenticationRequest("alice"), CODE));
    }

    @Test
    void subjectWithNoSecmanUserIsRefused() {
        var authenticator = new CausewayBearerAuthenticator(repositoryWith(user("alice", ApplicationUserStatus.UNLOCKED)));

        assertNull(authenticator.authenticate(new CausewayBearerAuthenticationRequest("bob"), CODE));
    }

    @Test
    void subjectIsMatchedExactlyNotByCase() {
        var authenticator = new CausewayBearerAuthenticator(repositoryWith(user("alice", ApplicationUserStatus.UNLOCKED)));

        assertNull(authenticator.authenticate(new CausewayBearerAuthenticationRequest("Alice"), CODE));
    }

    @Test
    void nullNameIsRefused() {
        var authenticator = new CausewayBearerAuthenticator(repositoryWith(user("alice", ApplicationUserStatus.UNLOCKED)));

        assertNull(authenticator.authenticate(new CausewayBearerAuthenticationRequest(null), CODE));
    }

    @Test
    void onlyBearerRequestsAreHandled() {
        var authenticator = new CausewayBearerAuthenticator(repositoryWith());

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

    private static ApplicationUser user(final String username, final ApplicationUserStatus status) {
        var user = new ApplicationUser();
        user.setUsername(username);
        user.setStatus(status);
        return user;
    }

    /** Repository stub: {@code findByUsername} is an exact match over the given users; other methods are not used. */
    private static ApplicationUserRepository repositoryWith(final ApplicationUser... users) {
        return (ApplicationUserRepository) Proxy.newProxyInstance(
                ApplicationUserRepository.class.getClassLoader(),
                new Class<?>[] {ApplicationUserRepository.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("findByUsername")) {
                        var name = (String) args[0];
                        return Arrays.stream(users)
                                .filter(u -> u.getUsername().equals(name))
                                .findFirst();
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }
}
