package indeftly.appspace.causeway.admin;

import org.apache.causeway.applib.services.user.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import indeftly.appspace.access.AppspaceAccessStore;

/**
 * Registers {@link CausewayAdminAppspaceSelectionInitializer}. It is declared here, in the {@code admin} package, so the
 * initializer stays package-private.
 */
@Configuration(proxyBeanMethods = false)
public class CausewayAdminAppspaceSelectionConfig {

    @Bean
    CausewayAdminAppspaceSelectionInitializer causewayAdminAppspaceSelectionInitializer(
            final AppspaceAccessStore store,
            final UserService users) {
        return new CausewayAdminAppspaceSelectionInitializer(store, users);
    }
}
