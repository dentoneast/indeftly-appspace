package indeftly.appspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import indeftly.appspace.access.UnlockedUserCheck;
import indeftly.appspace.auth.BearerTokenVerifier;
import indeftly.appspace.filter.AdminUiGateFilter;
import indeftly.appspace.filter.AppCookieAttributesFilter;
import indeftly.appspace.job.JobInteraction;

/**
 * Tests the configuration keys under {@code indeftly.appspace.*} and the fallback to the former keys.
 * <p>
 * The JWKS URI is used as the probe: a value that is not a URI makes the verifier fail at startup with the value in the
 * message, which shows which key was read.
 */
class AppspaceConfigurationKeys_Test {

    private static final String BAD_NEW = "ht tp://new-value";
    private static final String BAD_OLD = "ht tp://old-value";

    /** The verifier parses the JWKS URI only when issuer and audience are also set. */
    private static String[] withIdentity(final String... properties) {
        var all = new String[properties.length + 2];
        System.arraycopy(properties, 0, all, 0, properties.length);
        all[properties.length] = "indeftly.appspace.auth.issuer=https://idp.local.test/";
        all[properties.length + 1] = "indeftly.appspace.auth.audience=simplemultitenancy-api";
        return all;
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(AppspaceAutoConfiguration.class))
            .withBean(DataSource.class, () -> mock(DataSource.class))
            .withBean(JobInteraction.class, () -> mock(JobInteraction.class))
            .withBean(UnlockedUserCheck.class, () -> mock(UnlockedUserCheck.class));

    @Test
    void newJwkSetUriKeyIsRead() {
        runner.withPropertyValues(withIdentity("indeftly.appspace.auth.jwk-set-uri=" + BAD_NEW))
                .run(context -> assertThat(context).getFailure()
                        .hasStackTraceContaining("indeftly.appspace.auth.jwk-set-uri is not a valid URL: " + BAD_NEW));
    }

    @Test
    void formerJwkSetUriKeyIsStillReadWhenTheNewKeyIsUnset() {
        runner.withPropertyValues(withIdentity("causeway.auth.bearer.jwk-set-uri=" + BAD_OLD))
                .run(context -> assertThat(context).getFailure()
                        .hasStackTraceContaining("indeftly.appspace.auth.jwk-set-uri is not a valid URL: " + BAD_OLD));
    }

    @Test
    void newJwkSetUriKeyWinsOverTheFormerKey() {
        runner.withPropertyValues(withIdentity(
                "indeftly.appspace.auth.jwk-set-uri=" + BAD_NEW,
                "causeway.auth.bearer.jwk-set-uri=" + BAD_OLD))
                .run(context -> assertThat(context).getFailure()
                        .hasStackTraceContaining(BAD_NEW));
    }

    @Test
    void newIssuerAndAudienceKeysAreBound() {
        runner.withPropertyValues(
                "indeftly.appspace.auth.jwk-set-uri=https://idp.local.test/jwks.json",
                "indeftly.appspace.auth.issuer=https://idp.local.test/",
                "indeftly.appspace.auth.audience=simplemultitenancy-api")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(BearerTokenVerifier.class)).isNotNull();
                });
    }

    @Test
    void unsetKeysRefuseEveryToken() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(BearerTokenVerifier.class).verify("anything")).isEmpty();
        });
    }

    @Test
    void newCookiesSecureKeySetsTheSecureFlag() {
        runner.withPropertyValues("indeftly.appspace.cookies.secure=true")
                .run(context -> assertThat(secureFlag(context.getBean(AppCookieAttributesFilter.class))).isTrue());
    }

    @Test
    void formerCookiesSecureKeyIsStillReadWhenTheNewKeyIsUnset() {
        runner.withPropertyValues("domainapp.cookies.secure=true")
                .run(context -> assertThat(secureFlag(context.getBean(AppCookieAttributesFilter.class))).isTrue());
    }

    @Test
    void newCookiesSecureKeyWinsOverTheFormerKey() {
        runner.withPropertyValues(
                "indeftly.appspace.cookies.secure=false",
                "domainapp.cookies.secure=true")
                .run(context -> assertThat(secureFlag(context.getBean(AppCookieAttributesFilter.class))).isFalse());
    }

    @Test
    void secureIsOffWhenNeitherCookiesKeyIsSet() {
        runner.run(context -> assertThat(secureFlag(context.getBean(AppCookieAttributesFilter.class))).isFalse());
    }

    @Test
    void adminUiProfileDefaultsToAdminUi() {
        runner.withPropertyValues("spring.profiles.active=ADMIN_UI")
                .run(context -> assertThat(wicketStatus(context.getBean(AdminUiGateFilter.class))).isEqualTo(200));
        runner.withPropertyValues("spring.profiles.active=ops-admin")
                .run(context -> assertThat(wicketStatus(context.getBean(AdminUiGateFilter.class))).isEqualTo(404));
    }

    @Test
    void adminUiProfileKeySetsTheProfileName() {
        runner.withPropertyValues("indeftly.appspace.admin-ui.profile=ops-admin", "spring.profiles.active=ops-admin")
                .run(context -> assertThat(wicketStatus(context.getBean(AdminUiGateFilter.class))).isEqualTo(200));
        runner.withPropertyValues("indeftly.appspace.admin-ui.profile=ops-admin", "spring.profiles.active=ADMIN_UI")
                .run(context -> assertThat(wicketStatus(context.getBean(AdminUiGateFilter.class))).isEqualTo(404));
    }

    /** Status the gate returns for {@code /wicket/}. */
    private static int wicketStatus(final AdminUiGateFilter filter) {
        try {
            var response = new MockHttpServletResponse();
            filter.doFilter(new MockHttpServletRequest("GET", "/wicket/"), response, (req, res) -> { });
            return response.getStatus();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Runs the filter over a response that receives a cookie and returns the Secure flag it set. */
    private static boolean secureFlag(final AppCookieAttributesFilter filter) {
        try {
            var response = new MockHttpServletResponse();
            FilterChain chain = (req, res) -> ((HttpServletResponse) res).addCookie(new Cookie("probe", "v"));
            filter.doFilter(new MockHttpServletRequest("GET", "/"), response, chain);
            return response.getCookie("probe").getSecure();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
