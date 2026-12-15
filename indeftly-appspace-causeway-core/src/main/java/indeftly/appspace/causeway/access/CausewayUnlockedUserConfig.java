package indeftly.appspace.causeway.access;

import javax.sql.DataSource;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import indeftly.appspace.access.UnlockedUserCheck;

/**
 * Supplies the {@link UnlockedUserCheck} that core's {@code AppspaceAccessStore} needs. The check reads Secman's user
 * table, which is why it lives in the Causeway module and not in core.
 */
@Configuration
public class CausewayUnlockedUserConfig {

    @Bean
    UnlockedUserCheck causewaySecmanUnlockedUserCheck(final DataSource dataSource) {
        return new CausewaySecmanUnlockedUserCheck(new JdbcTemplate(dataSource));
    }
}
