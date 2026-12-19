package indeftly.appspace.causeway.secman;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.context.annotation.Import;

import indeftly.appspace.causeway.CausewayAppspaceAutoConfiguration;

/**
 * Registers the Secman beans for {@link CausewayAppspaceAutoConfiguration}. The application depends on this module
 * together with the Causeway module.
 */
@AutoConfiguration(after = CausewayAppspaceAutoConfiguration.class)
@AutoConfigureAfter(CausewayAppspaceAutoConfiguration.class)
@Import(CausewaySecmanConfig.class)
public class CausewaySecmanAutoConfiguration {
}
