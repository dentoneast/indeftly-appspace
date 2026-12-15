package indeftly.appspace.causeway.auth;

import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers {@link CausewayBearerAuthenticator}. It is declared here, in the {@code auth} package, so the authenticator
 * class and its constructor stay package-private (plan 4B, step 4).
 */
@Configuration(proxyBeanMethods = false)
public class CausewayBearerAuthenticatorConfig {

    @Bean
    CausewayBearerAuthenticator causewayBearerAuthenticator(final ApplicationUserRepository applicationUserRepository) {
        return new CausewayBearerAuthenticator(applicationUserRepository);
    }
}
