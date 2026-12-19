package indeftly.appspace.causeway.secman;

import javax.sql.DataSource;

import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import indeftly.appspace.access.UnlockedUserCheck;
import indeftly.appspace.causeway.auth.BearerUserResolver;

/**
 * Supplies the Secman beans of the appspace and bearer-auth ports: the {@link BearerUserResolver} that
 * {@code causeway-core} needs, and the {@link UnlockedUserCheck} that core's {@code AppspaceAccessStore} needs.
 */
@Configuration(proxyBeanMethods = false)
public class CausewaySecmanConfig {

    @Bean
    BearerUserResolver causewaySecmanBearerUserResolver(final ApplicationUserRepository applicationUserRepository) {
        return new CausewaySecmanBearerUserResolver(applicationUserRepository);
    }

    @Bean
    UnlockedUserCheck causewaySecmanUnlockedUserCheck(final DataSource dataSource) {
        return new CausewaySecmanUnlockedUserCheck(new JdbcTemplate(dataSource));
    }
}
