package indeftly.appspace.causeway.auth;

import org.apache.causeway.core.security.authentication.manager.AuthenticationManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers {@link CausewayBearerAuthenticator} and {@link CausewayBearerSessionFilter}. They are declared here, in the
 * {@code auth} package, so the authenticator class and its constructor stay package-private (plan 4B, step 4).
 * <p>
 * The {@link BearerUserResolver} bean is supplied by {@code indeftly-appspace-causeway-secman-core}. Without that
 * module the application fails at startup, which is the intended fail-closed behaviour.
 */
@Configuration(proxyBeanMethods = false)
public class CausewayBearerAuthenticatorConfig {

    @Bean
    CausewayBearerAuthenticator causewayBearerAuthenticator(final BearerUserResolver resolver) {
        return new CausewayBearerAuthenticator(resolver);
    }

    @Bean
    CausewayBearerSessionFilter causewayBearerSessionFilter(final AuthenticationManager authenticationManager) {
        return new CausewayBearerSessionFilter(authenticationManager);
    }
}
