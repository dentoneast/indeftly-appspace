package indeftly.appspace;

import javax.sql.DataSource;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

import indeftly.appspace.access.AppspaceAccessGate;
import indeftly.appspace.access.AppspaceAccessStore;
import indeftly.appspace.access.JdbcAppspaceAccessStore;
import indeftly.appspace.access.UnlockedUserCheck;
import indeftly.appspace.auth.BearerTokenVerifier;
import indeftly.appspace.filter.AdminAppspaceFilter;
import indeftly.appspace.filter.AdminUiGateFilter;
import indeftly.appspace.filter.AppCookieAttributesFilter;
import indeftly.appspace.filter.BearerTokenFilter;
import indeftly.appspace.job.AppspaceJobRunner;
import indeftly.appspace.job.JobInteraction;

/**
 * Registers the appspace and bearer-auth beans. An application that depends on this module receives them.
 * <p>
 * Each bean backs off when the application defines a bean of the same type, so an application can replace any of
 * them. The property keys are unchanged (decision 4 in the extraction plan).
 */
@AutoConfiguration
public class AppspaceAutoConfiguration {

    /**
     * Requires a {@link UnlockedUserCheck} bean (provided by {@code indeftly-appspace-causeway-core} for Causeway and
     * Secman), unless the application supplies its own {@link AppspaceAccessStore}. Startup fails otherwise, so no user
     * can be treated as unlocked by default.
     */
    @Bean
    @ConditionalOnMissingBean
    public AppspaceAccessStore appspaceAccessStore(final DataSource dataSource,
            final ObjectProvider<UnlockedUserCheck> unlockedUsers) {
        final UnlockedUserCheck check = unlockedUsers.getIfAvailable();
        if (check == null) {
            throw new IllegalStateException("No UnlockedUserCheck bean. Provide one, for example with"
                    + " indeftly-appspace-causeway-core on a Causeway application, or supply your own AppspaceAccessStore.");
        }
        return new JdbcAppspaceAccessStore(dataSource, check);
    }

    @Bean
    @ConditionalOnMissingBean
    public AppspaceAccessGate appspaceAccessGate(final AppspaceAccessStore store) {
        return new AppspaceAccessGate(store);
    }

    @Bean
    @ConditionalOnMissingBean
    public BearerTokenVerifier bearerTokenVerifier(
            @Value("${causeway.auth.bearer.jwk-set-uri:}") final String jwkSetUri,
            @Value("${causeway.auth.bearer.issuer:}") final String issuer,
            @Value("${causeway.auth.bearer.audience:}") final String audience) {
        return new BearerTokenVerifier(jwkSetUri, issuer, audience);
    }

    @Bean
    @ConditionalOnMissingBean
    public BearerTokenFilter bearerTokenFilter(final BearerTokenVerifier verifier, final AppspaceAccessGate gate) {
        return new BearerTokenFilter(verifier, gate);
    }

    @Bean
    @ConditionalOnMissingBean
    public AdminUiGateFilter adminUiGateFilter(final Environment environment) {
        return new AdminUiGateFilter(environment);
    }

    @Bean
    @ConditionalOnMissingBean
    public AppCookieAttributesFilter appCookieAttributesFilter(
            @Value("${domainapp.cookies.secure:false}") final boolean secure) {
        return new AppCookieAttributesFilter(secure);
    }

    @Bean
    @ConditionalOnMissingBean
    public AdminAppspaceFilter adminAppspaceFilter(final AppspaceAccessStore store) {
        return new AdminAppspaceFilter(store);
    }

    /** Requires the application to provide a {@link JobInteraction} bean. */
    @Bean
    @ConditionalOnMissingBean
    public AppspaceJobRunner appspaceJobRunner(final AppspaceAccessStore store, final JobInteraction interaction) {
        return new AppspaceJobRunner(store, interaction);
    }
}
