package indeftly.appspace.causeway.secman;

import java.util.Optional;

import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserRepository;
import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserStatus;

import indeftly.appspace.causeway.auth.BearerUserResolver;

/**
 * Secman implementation of {@link BearerUserResolver} (plan 4B, step 2). The verified subject is matched exactly
 * (case-sensitive) against the unique {@code username} column of Secman's user table, which gives at most one user. The
 * user is returned only when it is unlocked.
 */
class CausewaySecmanBearerUserResolver implements BearerUserResolver {

    private final ApplicationUserRepository applicationUserRepository;

    CausewaySecmanBearerUserResolver(final ApplicationUserRepository applicationUserRepository) {
        this.applicationUserRepository = applicationUserRepository;
    }

    @Override
    public Optional<String> resolveUnlockedUsername(final String subject) {
        return applicationUserRepository.findByUsername(subject)
                .filter(appUser -> ApplicationUserStatus.isUnlocked(appUser.getStatus()))
                .map(appUser -> appUser.getUsername());
    }
}
