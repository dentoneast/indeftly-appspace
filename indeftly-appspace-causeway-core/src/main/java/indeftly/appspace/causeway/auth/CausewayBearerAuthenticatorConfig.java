package indeftly.appspace.causeway.auth;

import org.apache.causeway.core.security.authentication.manager.AuthenticationManager;
import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers {@link CausewayBearerAuthenticator} and {@link CausewayBearerSessionFilter}. They are declared here, in the
 * {@code auth} package, so the authenticator class and its constructor stay package-private (plan 4B, step 4).
 */
@Configuration(proxyBeanMethods = false)
public class CausewayBearerAuthenticatorConfig {

    @Bean
    CausewayBearerAuthenticator causewayBearerAuthenticator(final ApplicationUserRepository applicationUserRepository) {
        return new CausewayBearerAuthenticator(applicationUserRepository);
    }

    @Bean
    CausewayBearerSessionFilter causewayBearerSessionFilter(final AuthenticationManager authenticationManager) {
        return new CausewayBearerSessionFilter(authenticationManager);
    }
}
