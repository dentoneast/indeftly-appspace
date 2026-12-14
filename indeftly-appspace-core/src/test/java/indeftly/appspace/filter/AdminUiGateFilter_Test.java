package indeftly.appspace.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AdminUiGateFilter_Test {

    private static int status(final boolean adminUi, final String path) throws Exception {
        var environment = new StandardEnvironment();
        if (adminUi) {
            environment.setActiveProfiles(AdminUiGateFilter.ADMIN_UI_PROFILE);
        }
        var filter = new AdminUiGateFilter(environment);
        var response = new MockHttpServletResponse();
        var chainCalls = new AtomicInteger();
        filter.doFilter(new MockHttpServletRequest("GET", path), response, (req, res) -> chainCalls.incrementAndGet());
        if (response.getStatus() == 200) {
            assertEquals(1, chainCalls.get(), path);
        }
        return response.getStatus();
    }

    @Test
    void wicketIsHiddenWithoutAdminUiProfile() throws Exception {
        assertEquals(404, status(false, "/wicket"));
        assertEquals(404, status(false, "/wicket/"));
        assertEquals(404, status(false, "/wicket/bookmarkable/x"));
    }

    @Test
    void wicketIsServedWithAdminUiProfile() throws Exception {
        assertEquals(200, status(true, "/wicket/"));
        assertEquals(200, status(true, "/wicket"));
    }

    @Test
    void otherPathsAreNotAffectedByTheGate() throws Exception {
        assertEquals(200, status(false, "/restful/objects/x"));
        assertEquals(200, status(false, "/wicketish"));
        assertEquals(200, status(false, "/"));
    }

}
