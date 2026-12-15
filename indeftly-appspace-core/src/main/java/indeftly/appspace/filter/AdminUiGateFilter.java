package indeftly.appspace.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/**
 * Hides the Wicket UI unless the Admin UI profile is active (plan 4B, step 6; Admin UI, placement A1).
 * <p>
 * The profile name defaults to {@code ADMIN_UI}. An application can choose another name (section 2.1 of the extraction
 * plan; auto-configuration key {@code indeftly.appspace.admin-ui.profile}).
 * <p>
 * Client deployments do not set the profile, so {@code /wicket/**} returns 404 there. Wicket is the internal Admin UI,
 * not a client interface, and it uses a server session, which clients must not have.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AdminUiGateFilter implements Filter {

    /** Default profile name. */
    public static final String DEFAULT_ADMIN_UI_PROFILE = "ADMIN_UI";

    private final boolean adminUiEnabled;

    public AdminUiGateFilter(final Environment environment) {
        this(environment, DEFAULT_ADMIN_UI_PROFILE);
    }

    public AdminUiGateFilter(final Environment environment, final String profile) {
        if (profile == null || profile.isBlank()) {
            throw new IllegalArgumentException("The Admin UI profile name must not be blank");
        }
        this.adminUiEnabled = environment.acceptsProfiles(Profiles.of(profile.trim()));
    }

    @Override
    public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
            throws IOException, ServletException {
        var httpRequest = (HttpServletRequest) request;
        var path = httpRequest.getRequestURI().substring(httpRequest.getContextPath().length());
        if (!adminUiEnabled && isWicketPath(path)) {
            ((HttpServletResponse) response).sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        chain.doFilter(request, response);
    }

    static boolean isWicketPath(final String path) {
        return path.equals("/wicket") || path.startsWith("/wicket/");
    }
}
