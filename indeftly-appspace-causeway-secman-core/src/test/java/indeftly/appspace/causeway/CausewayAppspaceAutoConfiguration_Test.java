package indeftly.appspace.causeway;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;

import java.util.Arrays;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.apache.causeway.applib.services.iactnlayer.InteractionService;
import org.apache.causeway.applib.services.user.UserService;
import org.apache.causeway.applib.services.xactn.TransactionalProcessor;
import org.apache.causeway.core.security.authentication.Authenticator;
import org.apache.causeway.core.security.authentication.manager.AuthenticationManager;
import org.apache.causeway.core.security.authorization.Authorizor;
import org.apache.causeway.core.security.authorization.manager.AuthorizorChooser;
import org.apache.causeway.extensions.secman.applib.user.dom.ApplicationUserRepository;
import org.apache.causeway.extensions.secman.integration.authenticator.AuthenticatorSecman;
import org.apache.causeway.extensions.secman.integration.authenticator.AuthenticatorSecmanAutoConfiguration;
import org.apache.causeway.viewer.graphql.applib.auth.UserMementoProvider;

import indeftly.appspace.access.AppspaceAccessStore;
import indeftly.appspace.access.UnlockedUserCheck;
import indeftly.appspace.causeway.auth.BearerUserResolver;
import indeftly.appspace.causeway.secman.CausewaySecmanAutoConfiguration;
import indeftly.appspace.job.JobInteraction;

/**
 * Phase 3 gate: the Causeway auto-configuration and Secman's own auto-configuration load together. Secman's password
 * authenticator is registered once, and each Causeway bean appears once. External dependencies are mocked.
 */
class CausewayAppspaceAutoConfiguration_Test {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(CausewayAppspaceAutoConfiguration.class, CausewaySecmanAutoConfiguration.class))
            .withBean(AppspaceAccessStore.class, () -> mock(AppspaceAccessStore.class))
            .withBean(DataSource.class, () -> mock(DataSource.class))
            .withBean(ApplicationUserRepository.class, () -> mock(ApplicationUserRepository.class))
            .withBean(UserService.class, () -> mock(UserService.class))
            .withBean(InteractionService.class, () -> mock(InteractionService.class))
            .withBean(TransactionalProcessor.class, () -> mock(TransactionalProcessor.class))
            .withBean(AuthenticationManager.class, () -> mock(AuthenticationManager.class))
            .withUserConfiguration(SecmanImport.class, SecmanStubs.class, CausewayDefaultsStub.class);

    @Test
    void exactlyOneUnlockedUserCheck() {
        runner.run(context -> assertEquals(1, context.getBeansOfType(UnlockedUserCheck.class).size()));
    }

    @Test
    void exactlyOneBearerUserResolver() {
        runner.run(context -> assertEquals(1, context.getBeansOfType(BearerUserResolver.class).size()));
    }

    /**
     * Exactly two {@code Authenticator} beans: Secman's own password authenticator (registered once, by Secman) and the
     * Causeway bearer authenticator. Causeway does not register a second Secman authenticator.
     */
    @Test
    void exactlyOneSecmanAuthenticatorAndOneBearerAuthenticator() {
        runner.run(context -> {
            String[] names = context.getBeanNamesForType(Authenticator.class);
            Arrays.sort(names);
            assertArrayEquals(new String[] { "causeway.ext.secman.AuthenticatorSecman", "causewayBearerAuthenticator" }, names);
            assertInstanceOf(AuthenticatorSecman.class, context.getBean("causeway.ext.secman.AuthenticatorSecman"));
        });
    }

    @Test
    void eachCausewayBeanAppearsOnce() {
        // The Causeway classes are package-private in their sub-packages, so they are counted by simple class name.
        runner.run(context -> {
            assertEquals(1, beansOfTypeNamed(context, "CausewayAppspaceAuthorizor"));
            assertEquals(1, beansOfTypeNamed(context, "CausewayBearerAuthenticator"));
            assertEquals(1, beansOfTypeNamed(context, "CausewayGraphQlUserMementoProvider"));
            assertEquals(1, beansOfTypeNamed(context, "CausewayAdminAppspaceSelectionInitializer"));
            assertEquals(1, beansOfTypeNamed(context, "CausewayJobInteraction"));
        });
    }

    @Test
    void exactlyOneJobInteraction() {
        runner.run(context -> assertEquals(1, context.getBeansOfType(JobInteraction.class).size()));
    }

    private static long beansOfTypeNamed(final ApplicationContext context, final String simpleName) {
        return Arrays.stream(context.getBeanDefinitionNames())
                .map(context::getType)
                .filter(type -> type != null && type.getSimpleName().equals(simpleName))
                .count();
    }

    @Test
    void exactlyOneUserMementoProviderAndItIsTheCausewayOne() {
        runner.run(context -> {
            String[] names = context.getBeanNamesForType(UserMementoProvider.class);
            assertArrayEquals(new String[] { "causewayGraphQlUserMementoProvider" }, names);
        });
    }

    /**
     * Imports Secman's auto-configuration as a regular configuration, as the webapp does through Secman's
     * {@code CausewayModuleExtSecmanIntegration}. Regular imports are processed before the Causeway auto-configuration,
     * so Secman's authenticator is registered alongside the bearer authenticator.
     */
    @Configuration(proxyBeanMethods = false)
    @Import(AuthenticatorSecmanAutoConfiguration.class)
    static class SecmanImport {
    }

    /** Secman's authorizor and password encoder, both qualified "Secman" as in the real wiring. */
    @Configuration(proxyBeanMethods = false)
    static class SecmanStubs {

        @Bean
        @Qualifier("Secman")
        Authorizor secmanAuthorizor() {
            return mock(Authorizor.class);
        }

        @Bean
        @Qualifier("Secman")
        PasswordEncoder secmanPasswordEncoder() {
            return mock(PasswordEncoder.class);
        }
    }

    /** Stands in for Causeway's default provider, which is guarded by {@code @ConditionalOnMissingBean}. */
    @Configuration(proxyBeanMethods = false)
    static class CausewayDefaultsStub {

        @Bean
        @ConditionalOnMissingBean(UserMementoProvider.class)
        UserMementoProvider defaultIdentityProvider() {
            return mock(UserMementoProvider.class);
        }
    }
}
