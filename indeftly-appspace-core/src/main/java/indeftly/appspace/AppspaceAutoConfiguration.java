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
 * them.
 * <p>
 * Property keys live under {@code indeftly.appspace.*} (decision 4 in the extraction plan). The former keys
 * ({@code causeway.auth.bearer.*}, {@code domainapp.cookies.secure}) are still read when the new key is unset, so
 * existing deployments keep working. A new key always wins over a former key.
 */
@AutoConfiguration
public class AppspaceAutoConfiguration {

    /** Expected {@code iss}. Replaces {@code causeway.auth.bearer.issuer}. */
    public static final String ISSUER = "indeftly.appspace.auth.issuer";
    /** JWKS URI. Replaces {@code causeway.auth.bearer.jwk-set-uri}. */
    public static final String JWK_SET_URI = "indeftly.appspace.auth.jwk-set-uri";
    /** Required {@code aud} value. Replaces {@code causeway.auth.bearer.audience}. */
    public static final String AUDIENCE = "indeftly.appspace.auth.audience";
    /** Sets the {@code Secure} cookie attribute. Replaces {@code domainapp.cookies.secure}. */
    public static final String COOKIES_SECURE = "indeftly.appspace.cookies.secure";
    /** Spring profile that enables the Wicket Admin UI. Default {@code ADMIN_UI}. */
    public static final String ADMIN_UI_PROFILE = "indeftly.appspace.admin-ui.profile";
    /**
     * Name of the schema that holds the appspace registry, plan, membership and audit objects. Default
     * {@link JdbcAppspaceAccessStore#DEFAULT_DIRECTORY_SCHEMA}. Must match the Flyway placeholder appspaceDirectorySchema used by the rename migration in this module.
     */
    public static final String DIRECTORY_SCHEMA = "indeftly.appspace.directory.schema";

    /** Former key, read only when {@link #ISSUER} is unset. */
    static final String LEGACY_ISSUER = "causeway.auth.bearer.issuer";
    /** Former key, read only when {@link #JWK_SET_URI} is unset. */
    static final String LEGACY_JWK_SET_URI = "causeway.auth.bearer.jwk-set-uri";
    /** Former key, read only when {@link #AUDIENCE} is unset. */
    static final String LEGACY_AUDIENCE = "causeway.auth.bearer.audience";
    /** Former key, read only when {@link #COOKIES_SECURE} is unset. */
    static final String LEGACY_COOKIES_SECURE = "domainapp.cookies.secure";

    /**
     * Requires a {@link UnlockedUserCheck} bean (provided by {@code indeftly-appspace-causeway-secman-core} for Causeway and
     * Secman), unless the application supplies its own {@link AppspaceAccessStore}. Startup fails otherwise, so no user
     * can be treated as unlocked by default.
     */
    @Bean
    @ConditionalOnMissingBean
    public AppspaceAccessStore appspaceAccessStore(final DataSource dataSource,
            final ObjectProvider<UnlockedUserCheck> unlockedUsers,
            @Value("${" + DIRECTORY_SCHEMA + ":" + JdbcAppspaceAccessStore.DEFAULT_DIRECTORY_SCHEMA + "}")
            final String directorySchema) {
        final UnlockedUserCheck check = unlockedUsers.getIfAvailable();
        if (check == null) {
            throw new IllegalStateException("No UnlockedUserCheck bean. Provide one, for example with"
                    + " indeftly-appspace-causeway-secman-core on a Causeway application, or supply your own AppspaceAccessStore.");
        }
        return new JdbcAppspaceAccessStore(dataSource, check, directorySchema);
    }

    @Bean
    @ConditionalOnMissingBean
    public AppspaceAccessGate appspaceAccessGate(final AppspaceAccessStore store) {
        return new AppspaceAccessGate(store);
    }

    @Bean
    @ConditionalOnMissingBean
    public BearerTokenVerifier bearerTokenVerifier(
            @Value("${" + JWK_SET_URI + ":${" + LEGACY_JWK_SET_URI + ":}}") final String jwkSetUri,
            @Value("${" + ISSUER + ":${" + LEGACY_ISSUER + ":}}") final String issuer,
            @Value("${" + AUDIENCE + ":${" + LEGACY_AUDIENCE + ":}}") final String audience) {
        return new BearerTokenVerifier(jwkSetUri, issuer, audience);
    }

    @Bean
    @ConditionalOnMissingBean
    public BearerTokenFilter bearerTokenFilter(final BearerTokenVerifier verifier, final AppspaceAccessGate gate) {
        return new BearerTokenFilter(verifier, gate);
    }

    @Bean
    @ConditionalOnMissingBean
    public AdminUiGateFilter adminUiGateFilter(
            @Value("${" + ADMIN_UI_PROFILE + ":" + AdminUiGateFilter.DEFAULT_ADMIN_UI_PROFILE + "}") final String profile,
            final Environment environment) {
        return new AdminUiGateFilter(environment, profile);
    }

    @Bean
    @ConditionalOnMissingBean
    public AppCookieAttributesFilter appCookieAttributesFilter(
            @Value("${" + COOKIES_SECURE + ":${" + LEGACY_COOKIES_SECURE + ":false}}") final boolean secure) {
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