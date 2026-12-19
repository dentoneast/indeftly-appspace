package indeftly.appspace.access;

/**
 * Port: whether the user is known to the application's user store and is unlocked. Core does not know which user store
 * that is. {@code indeftly-appspace-causeway-secman-core} supplies the Secman implementation.
 * <p>
 * {@link AppspaceAutoConfiguration} requires exactly one bean of this type, unless the application provides its own
 * {@link AppspaceAccessStore}. An implementation must fail closed: an unknown or locked user returns {@code false}.
 */
@FunctionalInterface
public interface UnlockedUserCheck {

    /** @return true when a user with this name exists in the application's user store and is unlocked */
    boolean isUnlocked(String username);
}
