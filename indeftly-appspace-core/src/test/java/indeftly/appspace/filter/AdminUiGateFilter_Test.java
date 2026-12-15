package indeftly.appspace.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AdminUiGateFilter_Test {

    private static int status(final boolean adminUi, final String path) throws Exception {
        return status(adminUi ? AdminUiGateFilter.DEFAULT_ADMIN_UI_PROFILE : null, null, path);
    }

    /** Activates {@code activeProfile} (if not null) and builds the filter for {@code profileName} (if not null). */
    private static int status(final String activeProfile, final String profileName, final String path) throws Exception {
        var environment = new StandardEnvironment();
        if (activeProfile != null) {
            environment.setActiveProfiles(activeProfile);
        }
        var filter = profileName == null
                ? new AdminUiGateFilter(environment)
                : new AdminUiGateFilter(environment, profileName);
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

    @Test
    void aConfiguredProfileNameEnablesWicket() throws Exception {
        assertEquals(200, status("ops-admin", "ops-admin", "/wicket/"));
    }

    @Test
    void aConfiguredProfileNameIgnoresTheDefaultName() throws Exception {
        assertEquals(404, status("ADMIN_UI", "ops-admin", "/wicket/"));
    }

    @Test
    void aBlankProfileNameIsRejected() {
        var environment = new StandardEnvironment();
        assertThrows(IllegalArgumentException.class, () -> new AdminUiGateFilter(environment, " "));
        assertThrows(IllegalArgumentException.class, () -> new AdminUiGateFilter(environment, null));
    }

}
