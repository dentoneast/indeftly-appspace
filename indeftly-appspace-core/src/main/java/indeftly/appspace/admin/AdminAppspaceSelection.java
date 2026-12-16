package indeftly.appspace.admin;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import indeftly.appspace.access.AppspaceAccessStore;
import indeftly.appspace.access.AppspaceAccessStore.AuditEntry;
import indeftly.appspace.access.AppspaceAccessStore.Outcome;

/**
 * The appspace an operator selected for the Admin UI session (plan 4B, A2).
 * <p>
 * The selection is stored in the Wicket session as a {@link Selected}. It is made only when the operator is an unlocked
 * user, a member of the appspace, the appspace is ACTIVE, and it has not expired past its grace period.
 * {@link AdminAppspaceFilter} re-checks it on every request,
 * so a revoked membership ends the selection at the next request. A selection that ends is audited as REFUSED.
 */
public final class AdminAppspaceSelection {

    /** The Wicket session attribute that holds the {@link Selected} value. */
    public static final String SESSION_ATTRIBUTE = "indeftly.appspace.admin.selectedAppspace";

    static final String AUDIT_PATH = "admin:select";
    private static final String ACTIVE = "ACTIVE";

    private AdminAppspaceSelection() {}

    /** The selection stored in the session: the operator and the appspace they selected. */
    public record Selected(String username, UUID appspaceId) {}

    /**
     * Makes a selection when the operator may use the appspace. Every outcome is audited.
     *
     * @return the selection to store in the session, or empty when the operator may not select this appspace
     */
    public static Optional<Selected> select(final AppspaceAccessStore store, final String username, final UUID appspaceId) {
        return select(store, username, appspaceId, Clock.systemUTC());
    }

    /** As {@link #select(AppspaceAccessStore, String, UUID)}, with the clock for the expiry check. */
    static Optional<Selected> select(final AppspaceAccessStore store, final String username, final UUID appspaceId,
            final Clock clock) {
        var refusal = refusal(store, username, appspaceId, clock);
        if (refusal == null) {
            store.record(new AuditEntry(username, appspaceId, AUDIT_PATH, Outcome.GRANTED, "admin selection", ACTIVE, null));
            return Optional.of(new Selected(username, appspaceId));
        }
        store.record(new AuditEntry(username, appspaceId, AUDIT_PATH, Outcome.REFUSED, refusal, null, null));
        return Optional.empty();
    }

    /**
     * Re-checks a stored selection. A selection that no longer passes is audited as REFUSED and must be removed.
     *
     * @return true when the selection still stands
     */
    public static boolean stillAllowed(final AppspaceAccessStore store, final Selected selected) {
        return stillAllowed(store, selected, Clock.systemUTC());
    }

    /** As {@link #stillAllowed(AppspaceAccessStore, Selected)}, with the clock for the expiry check. */
    static boolean stillAllowed(final AppspaceAccessStore store, final Selected selected, final Clock clock) {
        var refusal = refusal(store, selected.username(), selected.appspaceId(), clock);
        if (refusal == null) {
            return true;
        }
        store.record(new AuditEntry(
                selected.username(), selected.appspaceId(), AUDIT_PATH, Outcome.REFUSED,
                "selection ended: " + refusal, null, null));
        return false;
    }

    /**
     * The expiry rule matches {@code AppspaceAccessGate}: past {@code valid_until} plus {@code grace_days} the
     * selection is refused as "expired". Inside the grace period it is allowed, because the Admin UI has no writes
     * (plan, item 5). An appspace with no {@code valid_until} does not expire.
     *
     * @return the reason the operator may not use the appspace, or null when they may
     */
    private static String refusal(final AppspaceAccessStore store, final String username, final UUID appspaceId,
            final Clock clock) {
        if (!store.isUnlockedUser(username)) {
            return "user unknown or locked";
        }
        var access = store.lookup(username, appspaceId);
        if (access.isEmpty()) {
            return "appspace unknown";
        }
        var appspace = access.get();
        if (!appspace.member()) {
            return "no membership";
        }
        if (!ACTIVE.equals(appspace.status())) {
            return "appspace not active";
        }
        if (appspace.validUntil() != null) {
            var graceEnd = appspace.validUntil().plus(Duration.ofDays(appspace.graceDays()));
            if (clock.instant().isAfter(graceEnd)) {
                return "expired";
            }
        }
        return null;
    }
}
