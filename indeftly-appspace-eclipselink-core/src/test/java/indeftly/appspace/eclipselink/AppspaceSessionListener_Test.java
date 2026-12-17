package indeftly.appspace.eclipselink;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import org.eclipse.persistence.internal.databaseaccess.Accessor;
import org.eclipse.persistence.sessions.Session;
import org.eclipse.persistence.sessions.SessionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import indeftly.appspace.context.AppspaceRequestContext;

class AppspaceSessionListener_Test {

    private static final UUID VERIFIED = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final String DEFAULT = "00000000-0000-0000-0000-000000000001";

    @AfterEach
    void unbind() {
        AppspaceRequestContext.clear();
    }

    /** Builds an acquire or release event for a connection mock, with the given session properties. */
    private static SessionEvent event(Connection connection, Session session) {
        var accessor = mock(Accessor.class);
        when(accessor.getConnection()).thenReturn(connection);
        var event = new SessionEvent(0, session);
        event.setResult(accessor);
        return event;
    }

    private static Session session() {
        var session = mock(Session.class);
        when(session.getProperty(AppspaceSessionListener.DEFAULT_APPSPACE_PROPERTY)).thenReturn(DEFAULT);
        when(session.getProperty(AppspaceSessionListener.SEARCH_PATH_PROPERTY)).thenReturn("simple, public");
        return session;
    }

    @Test
    void acquireBindsTheVerifiedAppspaceAndSearchPath() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        AppspaceRequestContext.bind(VERIFIED);

        new AppspaceSessionListener().postAcquireConnection(event(connection, session()));

        verify(statement).setString(1, AppspaceSessionListener.APPSPACE_SETTING);
        verify(statement).setString(2, VERIFIED.toString());
        verify(statement).setString(3, "simple, public");
        verify(statement).execute();
    }

    @Test
    void acquireWithoutVerifiedTokenUsesTheDefaultAppspace() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);

        // Covers requests without a token and checkouts outside any request, such as an autocommit read.
        new AppspaceSessionListener().postAcquireConnection(event(connection, session()));

        verify(statement).setString(2, DEFAULT);
    }

    @Test
    void exclusiveAcquireAppliesTheSameContext() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);

        new AppspaceSessionListener().postAcquireExclusiveConnection(event(connection, session()));

        verify(statement).setString(2, DEFAULT);
    }

    @Test
    void acquireFailsClosedWhenTheContextCannotBeSet() throws SQLException {
        var connection = mock(Connection.class);
        when(connection.prepareStatement(anyString())).thenThrow(new SQLException("boom"));

        assertThrows(IllegalStateException.class,
                () -> new AppspaceSessionListener().postAcquireConnection(event(connection, session())));
    }

    @Test
    void acquireRefusesWhenNoDefaultAppspaceIsConfigured() throws SQLException {
        var connection = mock(Connection.class);
        var session = mock(Session.class);
        when(session.getProperty(AppspaceSessionListener.SEARCH_PATH_PROPERTY)).thenReturn("simple, public");

        assertThrows(IllegalStateException.class,
                () -> new AppspaceSessionListener().postAcquireConnection(event(connection, session)));
    }

    @Test
    void releaseResetsTheAppspaceAndSearchPath() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(Statement.class);
        when(connection.createStatement()).thenReturn(statement);

        new AppspaceSessionListener().preReleaseConnection(event(connection, session()));

        verify(statement).execute("SELECT set_config('app.current_appspace', '', false)");
        verify(statement).execute("RESET search_path");
    }

    @Test
    void releaseDoesNotThrowWhenTheResetFails() throws SQLException {
        var connection = mock(Connection.class);
        when(connection.createStatement()).thenThrow(new SQLException("boom"));

        assertDoesNotThrow(() -> new AppspaceSessionListener().preReleaseConnection(event(connection, session())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"simple; drop", "Simple"})
    void acquireRefusesAnInvalidSearchPath(String searchPath) {
        var session = mock(Session.class);
        when(session.getProperty(AppspaceSessionListener.DEFAULT_APPSPACE_PROPERTY)).thenReturn(DEFAULT);
        when(session.getProperty(AppspaceSessionListener.SEARCH_PATH_PROPERTY)).thenReturn(searchPath);

        assertThrows(IllegalStateException.class,
                () -> new AppspaceSessionListener().postAcquireConnection(event(mock(Connection.class), session)));
    }

    @Test
    void keepsSchemaOrderAndNormalisesSpacing() {
        assertEquals("simple, public", AppspaceSessionListener.parseSearchPath("simple,public"));
        assertEquals("simple, public", AppspaceSessionListener.parseSearchPath("  simple ,  public  "));
    }

    @Test
    void acceptsSingleSchemaWithUnderscoresAndDigits() {
        assertEquals("tenant_01", AppspaceSessionListener.parseSearchPath("tenant_01"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Simple",                // upper case is refused
            "simple;drop",           // statement injection
            "simple\"",              // quoted identifier
            "\"simple\"",
            "1simple",               // must start with a letter or underscore
            "simple public",         // space inside a name
            "simple,,public",        // empty entry
            ""                       // empty entry
    })
    void refusesAnythingThatIsNotAPlainIdentifier(String text) {
        assertThrows(IllegalStateException.class, () -> AppspaceSessionListener.parseSearchPath(text));
    }

    @Test
    void acceptsIdentifierOfExactly63Characters() {
        var name = "a".repeat(63);
        assertEquals(name, AppspaceSessionListener.parseSearchPath(name));
    }

    @Test
    void refusesIdentifierLongerThan63Characters() {
        var name = "a".repeat(64); // PostgreSQL truncates longer identifiers, so they are refused
        assertThrows(IllegalStateException.class, () -> AppspaceSessionListener.parseSearchPath(name));
    }
}
