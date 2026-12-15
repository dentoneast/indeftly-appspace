package indeftly.appspace.causeway.job;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.apache.causeway.applib.services.iactnlayer.InteractionService;
import org.apache.causeway.applib.services.xactn.TransactionalProcessor;

import indeftly.appspace.job.JobInteraction;

/**
 * Supplies the {@link JobInteraction} that core's {@code AppspaceJobRunner} needs, over Causeway's interaction service.
 * An application that provides its own {@code JobInteraction} keeps it, because this bean backs off.
 */
@Configuration(proxyBeanMethods = false)
public class CausewayJobConfig {

    @Bean
    @ConditionalOnMissingBean(JobInteraction.class)
    JobInteraction causewayJobInteraction(
            final InteractionService interactionService,
            final TransactionalProcessor transactionalProcessor) {
        return new CausewayJobInteraction(interactionService, transactionalProcessor);
    }
}
