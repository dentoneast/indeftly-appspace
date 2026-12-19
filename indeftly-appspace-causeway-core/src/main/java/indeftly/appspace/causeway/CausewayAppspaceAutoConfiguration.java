package indeftly.appspace.causeway;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;

import indeftly.appspace.AppspaceAutoConfiguration;
import indeftly.appspace.causeway.access.CausewayAppspaceAuthorizorConfig;
import indeftly.appspace.causeway.admin.CausewayAdminAppspaceSelectionConfig;
import indeftly.appspace.causeway.auth.CausewayBearerAuthenticatorConfig;
import indeftly.appspace.causeway.job.CausewayJobConfig;

/**
 * Registers the Causeway-bound appspace beans. An application that depends on this module receives them.
 * <p>
 * The Secman beans (the {@code BearerUserResolver} and the {@code UnlockedUserCheck}) are registered by
 * {@code indeftly-appspace-causeway-secman-core}, which the application must also depend on.
 * <p>
 * The Secman password authenticator is not registered here. Secman's own {@code AuthenticatorSecman} is the only one,
 * because the webapp imports Secman's auto-configuration as a regular configuration, which ignores ordering.
 * <p>
 * Unlike the core beans, these have no {@code @ConditionalOnMissingBean}. The authorizor is an {@code Authorizor} next to
 * Secman's own, so a missing-bean test on that type would wrongly back off.
 * <p>
 * The GraphQL {@code UserMementoProvider} is a scanned {@code @Component}, not a {@code @Bean}. Causeway's default provider
 * is guarded by {@code @ConditionalOnMissingBean}, and scanned components register before those guards are evaluated.
 * A {@code @Bean} here would therefore sit beside the default, and GraphQL injection would find two providers.
 */
@AutoConfiguration(after = AppspaceAutoConfiguration.class)
@AutoConfigureAfter(AppspaceAutoConfiguration.class)
@Import({
        CausewayBearerAuthenticatorConfig.class,
        CausewayAppspaceAuthorizorConfig.class,
        CausewayAdminAppspaceSelectionConfig.class,
        CausewayJobConfig.class })
@ComponentScan("indeftly.appspace.causeway.context")
public class CausewayAppspaceAutoConfiguration {
}
