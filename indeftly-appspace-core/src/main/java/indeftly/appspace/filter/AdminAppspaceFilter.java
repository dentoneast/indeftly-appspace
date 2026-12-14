package indeftly.appspace.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import indeftly.appspace.access.AppspaceAccessStore;
import indeftly.appspace.admin.AdminAppspaceSelection;

/**
 * Re-checks the Admin UI appspace selection on every request, before Wicket runs (plan 4B, A2). When the membership
 * no longer passes, the selection is removed, so the session is unbound from that request on.
 */
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AdminAppspaceFilter implements Filter {

    private final AppspaceAccessStore store;

    public AdminAppspaceFilter(final AppspaceAccessStore store) {
        this.store = store;
    }

    @Override
    public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
            throws IOException, ServletException {
        var session = ((HttpServletRequest) request).getSession(false);
        if (session != null
                && session.getAttribute(AdminAppspaceSelection.SESSION_ATTRIBUTE)
                        instanceof AdminAppspaceSelection.Selected selected
                && !AdminAppspaceSelection.stillAllowed(store, selected)) {
            session.removeAttribute(AdminAppspaceSelection.SESSION_ATTRIBUTE);
        }
        chain.doFilter(request, response);
    }
}
