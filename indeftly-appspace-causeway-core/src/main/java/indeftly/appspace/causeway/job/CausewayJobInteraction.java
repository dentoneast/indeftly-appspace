package indeftly.appspace.causeway.job;

import java.util.Optional;
import java.util.concurrent.Callable;

import org.apache.causeway.applib.services.iactnlayer.InteractionContext;
import org.apache.causeway.applib.services.iactnlayer.InteractionService;
import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.applib.services.xactn.TransactionalProcessor;

import indeftly.appspace.job.JobInteraction;

/**
 * Opens a Causeway interaction for the job user and runs the work in a transaction within it.
 */
class CausewayJobInteraction implements JobInteraction {

    private final InteractionService interactionService;
    private final TransactionalProcessor transactionalProcessor;

    CausewayJobInteraction(
            final InteractionService interactionService,
            final TransactionalProcessor transactionalProcessor) {
        this.interactionService = interactionService;
        this.transactionalProcessor = transactionalProcessor;
    }

    @Override
    public <T> Optional<T> callAs(final String username, final Callable<T> work) {
        return interactionService.call(
                        InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName(username)),
                        () -> transactionalProcessor.callWithinCurrentTransactionElseCreateNew(work))
                .ifFailureFail()
                .getValue();
    }
}
