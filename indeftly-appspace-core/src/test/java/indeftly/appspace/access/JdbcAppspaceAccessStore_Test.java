package indeftly.appspace.access;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;

class JdbcAppspaceAccessStore_Test {

    @Test
    void isUnlockedUserDelegatesToTheCheckAndDoesNotQueryTheDatabase() {
        DataSource dataSource = mock(DataSource.class);
        var store = new JdbcAppspaceAccessStore(dataSource, name -> "alice".equals(name));

        assertTrue(store.isUnlockedUser("alice"));
        assertFalse(store.isUnlockedUser("bob"));
        verifyNoInteractions(dataSource);
    }
}
