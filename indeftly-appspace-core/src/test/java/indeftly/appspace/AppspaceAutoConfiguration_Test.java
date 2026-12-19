package indeftly.appspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import indeftly.appspace.access.AppspaceAccessStore;
import indeftly.appspace.access.JdbcAppspaceAccessStore;
import indeftly.appspace.access.UnlockedUserCheck;
import indeftly.appspace.job.JobInteraction;

class AppspaceAutoConfiguration_Test {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(AppspaceAutoConfiguration.class))
            .withBean(DataSource.class, () -> mock(DataSource.class))
            .withBean(JobInteraction.class, () -> mock(JobInteraction.class));

    @Test
    void startupFailsWithoutAnUnlockedUserCheckSoNoUserIsUnlockedByDefault() {
        runner.run(context -> assertThat(context).getFailure().hasStackTraceContaining("UnlockedUserCheck"));
    }

    @Test
    void storeUsesTheSuppliedUnlockedUserCheck() {
        var check = mock(UnlockedUserCheck.class);
        when(check.isUnlocked("alice")).thenReturn(true);

        runner.withBean(UnlockedUserCheck.class, () -> check).run(context -> {
            assertThat(context).hasNotFailed();
            AppspaceAccessStore store = context.getBean(AppspaceAccessStore.class);
            assertThat(store).isInstanceOf(JdbcAppspaceAccessStore.class);
            assertThat(store.isUnlockedUser("alice")).isTrue();
        });
    }

    @Test
    void anApplicationStoreReplacesTheDefaultAndNeedsNoCheck() {
        AppspaceAccessStore own = mock(AppspaceAccessStore.class);

        runner.withBean(AppspaceAccessStore.class, () -> own).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(AppspaceAccessStore.class)).isSameAs(own);
        });
    }

    @Test
    void directorySchemaIsConfigurableAndAcceptsAPlainName() {
        var check = mock(UnlockedUserCheck.class);

        runner.withBean(UnlockedUserCheck.class, () -> check)
                .withPropertyValues(AppspaceAutoConfiguration.DIRECTORY_SCHEMA + "=custom_directory")
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void startupFailsOnAnInvalidDirectorySchemaName() {
        var check = mock(UnlockedUserCheck.class);

        runner.withBean(UnlockedUserCheck.class, () -> check)
                .withPropertyValues(AppspaceAutoConfiguration.DIRECTORY_SCHEMA + "=appspaces-control")
                .run(context -> assertThat(context).getFailure()
                        .hasStackTraceContaining("indeftly.appspace.directory.schema"));
    }
}
