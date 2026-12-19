package indeftly.appspace.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JdbcAppspaceAccessStore_Test {

    @Test
    void isUnlockedUserDelegatesToTheCheckAndDoesNotQueryTheDatabase() {
        DataSource dataSource = mock(DataSource.class);
        var store = new JdbcAppspaceAccessStore(dataSource, name -> "alice".equals(name));

        assertTrue(store.isUnlockedUser("alice"));
        assertFalse(store.isUnlockedUser("bob"));
        verifyNoInteractions(dataSource);
    }

    @Test
    void defaultDirectorySchemaIsAppspacesDirectory() {
        assertEquals("appspaces_directory", JdbcAppspaceAccessStore.DEFAULT_DIRECTORY_SCHEMA);
        assertEquals("appspaces_directory", JdbcAppspaceAccessStore.validDirectorySchema("appspaces_directory"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Appspaces", "appspaces-directory", "appspaces directory", "x; DROP SCHEMA y",
            "\"quoted\"", "public", "pg_catalog", "1directory"})
    void rejectsNamesThatAreNotPlainLowerCaseIdentifiers(final String name) {
        DataSource dataSource = mock(DataSource.class);
        assertThrows(IllegalArgumentException.class,
                () -> new JdbcAppspaceAccessStore(dataSource, name2 -> true, name));
        verifyNoInteractions(dataSource);
    }

    @Test
    void rejectsANameLongerThanPostgresqlAllows() {
        assertThrows(IllegalArgumentException.class,
                () -> JdbcAppspaceAccessStore.validDirectorySchema("a".repeat(64)));
        assertEquals("a".repeat(63), JdbcAppspaceAccessStore.validDirectorySchema("a".repeat(63)));
    }

    @Test
    void rejectsMissingName() {
        DataSource dataSource = mock(DataSource.class);
        assertThrows(IllegalArgumentException.class,
                () -> new JdbcAppspaceAccessStore(dataSource, name -> true, null));
    }
}
