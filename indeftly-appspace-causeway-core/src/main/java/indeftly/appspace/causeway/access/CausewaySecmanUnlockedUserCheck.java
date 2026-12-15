package indeftly.appspace.causeway.access;

import org.springframework.jdbc.core.JdbcOperations;

import indeftly.appspace.access.UnlockedUserCheck;

/**
 * Secman implementation of {@link UnlockedUserCheck}: the user exists in Secman's {@code applicationuser} table and is
 * {@code UNLOCKED}. The query is the one that was in core's {@code JdbcAppspaceAccessStore}, unchanged.
 */
class CausewaySecmanUnlockedUserCheck implements UnlockedUserCheck {

    private final JdbcOperations jdbc;

    CausewaySecmanUnlockedUserCheck(final JdbcOperations jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean isUnlocked(final String username) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM causewayextsecman.applicationuser"
                        + " WHERE username = ? AND status = 'UNLOCKED')",
                Boolean.class,
                username));
    }
}
