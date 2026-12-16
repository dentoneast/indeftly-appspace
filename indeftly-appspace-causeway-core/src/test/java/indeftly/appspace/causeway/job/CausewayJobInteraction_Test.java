package indeftly.appspace.causeway.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.apache.causeway.applib.services.iactnlayer.InteractionContext;
import org.apache.causeway.applib.services.iactnlayer.InteractionService;
import org.apache.causeway.applib.services.xactn.TransactionalProcessor;
import org.apache.causeway.commons.functional.Try;

/**
 * The interaction service and transactional processor are mocked. The mocks run the work as Causeway would: inside the
 * interaction, and captured as a {@link Try} so that a failure surfaces through {@code ifFailureFail}.
 */
class CausewayJobInteraction_Test {

    private InteractionService interactionService;
    private TransactionalProcessor transactionalProcessor;
    private CausewayJobInteraction interaction;

    @BeforeEach
    void setUp() {
        interactionService = mock(InteractionService.class);
        transactionalProcessor = mock(TransactionalProcessor.class);
        doAnswer(invocation -> ((Callable<?>) invocation.getArgument(1)).call())
                .when(interactionService).call(any(InteractionContext.class), any());
        when(transactionalProcessor.callWithinCurrentTransactionElseCreateNew(any()))
                .thenAnswer(invocation -> Try.call(invocation.getArgument(0)));
        interaction = new CausewayJobInteraction(interactionService, transactionalProcessor);
    }

    @Test
    void opensTheInteractionForTheNamedUser() throws Exception {
        var contexts = ArgumentCaptor.forClass(InteractionContext.class);
        interaction.callAs("appusersm_jobrunner", () -> "done");
        verify(interactionService).call(contexts.capture(), any());
        assertEquals("appusersm_jobrunner", contexts.getValue().getUser().getName());
    }

    @Test
    void returnsTheResultOfTheWork() {
        assertEquals(Optional.of("done"), interaction.callAs("appusersm_jobrunner", () -> "done"));
    }

    @Test
    void runsTheWorkInATransactionWithinTheInteraction() {
        Callable<String> work = () -> "done";
        interaction.callAs("appusersm_jobrunner", work);
        verify(transactionalProcessor).callWithinCurrentTransactionElseCreateNew(work);
    }

    @Test
    void aFailedWorkPropagatesItsFailure() {
        var failure = assertThrows(IllegalStateException.class,
                () -> interaction.callAs("appusersm_jobrunner", () -> {
                    throw new IllegalStateException("work failed");
                }));
        assertEquals("work failed", failure.getMessage());
    }
}
