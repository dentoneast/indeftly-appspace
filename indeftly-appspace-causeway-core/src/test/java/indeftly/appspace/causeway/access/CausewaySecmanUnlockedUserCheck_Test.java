package indeftly.appspace.causeway.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcOperations;

class CausewaySecmanUnlockedUserCheck_Test {

    @Test
    void unlockedUserIsTrue() {
        JdbcOperations jdbc = mock(JdbcOperations.class);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), eq("alice"))).thenReturn(true);
        assertTrue(new CausewaySecmanUnlockedUserCheck(jdbc).isUnlocked("alice"));
    }

    @Test
    void lockedOrUnknownUserIsFalse() {
        JdbcOperations jdbc = mock(JdbcOperations.class);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), eq("bob"))).thenReturn(false);
        assertFalse(new CausewaySecmanUnlockedUserCheck(jdbc).isUnlocked("bob"));
    }

    @Test
    void nullResultFailsClosed() {
        JdbcOperations jdbc = mock(JdbcOperations.class);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), eq("carol"))).thenReturn(null);
        assertFalse(new CausewaySecmanUnlockedUserCheck(jdbc).isUnlocked("carol"));
    }

    @Test
    void queriesSecmanTableForUnlockedStatus() {
        JdbcOperations jdbc = mock(JdbcOperations.class);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), eq("alice"))).thenReturn(true);
        new CausewaySecmanUnlockedUserCheck(jdbc).isUnlocked("alice");

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        org.mockito.Mockito.verify(jdbc).queryForObject(sql.capture(), eq(Boolean.class), eq("alice"));
        assertEquals("SELECT EXISTS (SELECT 1 FROM causewayextsecman.applicationuser"
                + " WHERE username = ? AND status = 'UNLOCKED')", sql.getValue());
    }
}
