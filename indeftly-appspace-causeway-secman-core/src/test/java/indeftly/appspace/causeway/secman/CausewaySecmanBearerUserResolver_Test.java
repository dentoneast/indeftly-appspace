package indeftly.appspace.causeway.secman;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserRepository;
import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserStatus;
import org.apache.causeway.extensions.secman.jpa.user.dom.ApplicationUser;

/**
 * Identity mapping (plan 4B, step 2): a verified subject maps to exactly one unlocked Secman user, matched by the stored
 * {@code username} with an exact, case-sensitive comparison.
 */
class CausewaySecmanBearerUserResolver_Test {

    @Test
    void unlockedUserIsReturnedByItsStoredUsername() {
        var resolver = new CausewaySecmanBearerUserResolver(repositoryWith(user("alice", ApplicationUserStatus.UNLOCKED)));

        assertEquals(Optional.of("alice"), resolver.resolveUnlockedUsername("alice"));
    }

    @Test
    void lockedUserIsRefused() {
        var resolver = new CausewaySecmanBearerUserResolver(repositoryWith(user("alice", ApplicationUserStatus.LOCKED)));

        assertEquals(Optional.empty(), resolver.resolveUnlockedUsername("alice"));
    }

    @Test
    void subjectWithNoSecmanUserIsRefused() {
        var resolver = new CausewaySecmanBearerUserResolver(repositoryWith(user("alice", ApplicationUserStatus.UNLOCKED)));

        assertEquals(Optional.empty(), resolver.resolveUnlockedUsername("bob"));
    }

    @Test
    void subjectIsMatchedExactlyNotByCase() {
        var resolver = new CausewaySecmanBearerUserResolver(repositoryWith(user("alice", ApplicationUserStatus.UNLOCKED)));

        assertFalse(resolver.resolveUnlockedUsername("Alice").isPresent());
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
