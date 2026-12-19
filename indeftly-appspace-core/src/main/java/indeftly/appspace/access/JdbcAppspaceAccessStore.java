package indeftly.appspace.access;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCallback;
import org.springframework.jdbc.core.ResultSetExtractor;

/**
 * PostgreSQL implementation of {@link AppspaceAccessStore}, over the runtime datasource.
 * Membership and audit access go through the SECURITY DEFINER functions in the appspace directory schema.
 * <p>
 * The schema name is configurable (property {@code indeftly.appspace.directory.schema}, default
 * {@link #DEFAULT_DIRECTORY_SCHEMA}). It is validated before any SQL is built from it. The Flyway rename migration
 * in this module (V2026.12.19.10.00) applies the same name, so the two must agree.
 * <p>
 * The unlocked-user check is not a query here. It comes from the {@link UnlockedUserCheck} port, so this class does not
 * depend on any application's user table.
 */
public class JdbcAppspaceAccessStore implements AppspaceAccessStore {

    /** Name used when none is configured. Renamed from the former {@code appspaces_control} (see the core README). */
    public static final String DEFAULT_DIRECTORY_SCHEMA = "appspaces_directory";

    private static final Pattern IDENTIFIER = Pattern.compile("[a-z_][a-z0-9_]{0,62}");

    private final JdbcTemplate jdbc;
    private final UnlockedUserCheck unlockedUsers;
    private final String checkAccessSql;
    private final String listMembershipsSql;
    private final String recordAccessSql;

    public JdbcAppspaceAccessStore(final DataSource dataSource, final UnlockedUserCheck unlockedUsers) {
        this(dataSource, unlockedUsers, DEFAULT_DIRECTORY_SCHEMA);
    }

    /**
     * @param directorySchema lower-case PostgreSQL identifier, not {@code public} and not starting with {@code pg_}
     * @throws IllegalArgumentException if the name is not allowed
     */
    public JdbcAppspaceAccessStore(final DataSource dataSource, final UnlockedUserCheck unlockedUsers,
            final String directorySchema) {
        final String schema = validDirectorySchema(directorySchema);
        this.jdbc = new JdbcTemplate(dataSource);
        this.unlockedUsers = unlockedUsers;
        this.checkAccessSql = "SELECT is_member, appspace_status, valid_until, grace_days"
                + " FROM " + schema + ".func_check_access(?, ?)";
        this.listMembershipsSql = "SELECT appspace_id, slug, status FROM " + schema + ".func_list_memberships(?)";
        this.recordAccessSql = "SELECT " + schema + ".func_record_access(?, ?, ?, ?, ?, ?, ?)";
    }

    /** Checks the name against the identifier pattern and the reserved names. Returns it unchanged when valid. */
    public static String validDirectorySchema(final String name) {
        if (name == null || !IDENTIFIER.matcher(name).matches() || "public".equals(name) || name.startsWith("pg_")) {
            throw new IllegalArgumentException("indeftly.appspace.directory.schema \"" + name
                    + "\" must be a lower-case identifier of up to 63 characters, not public, and not start with pg_");
        }
        return name;
    }

    @Override
    public boolean isUnlockedUser(final String username) {
        return unlockedUsers.isUnlocked(username);
    }

    @Override
    public Optional<AppspaceAccess> lookup(final String username, final UUID appspaceId) {
        final ResultSetExtractor<Optional<AppspaceAccess>> firstRow = rs -> {
            if (!rs.next()) {
                return Optional.empty();
            }
            final OffsetDateTime validUntil = rs.getObject("valid_until", OffsetDateTime.class);
            return Optional.of(new AppspaceAccess(
                    rs.getBoolean("is_member"),
                    rs.getString("appspace_status"),
                    validUntil == null ? null : validUntil.toInstant(),
                    rs.getInt("grace_days")));
        };
        return jdbc.query(
                checkAccessSql,
                firstRow,
                username,
                appspaceId);
    }

    @Override
    public List<AppspaceChoice> memberships(final String username) {
        return jdbc.query(
                listMembershipsSql,
                (rs, rowNum) -> new AppspaceChoice(
                        rs.getObject("appspace_id", UUID.class),
                        rs.getString("slug"),
                        rs.getString("status")),
                username);
    }

    @Override
    public void record(final AuditEntry entry) {
        // SELECT of a void function returns one empty row, so execute() is used rather than update().
        jdbc.execute(
                recordAccessSql,
                (PreparedStatementCallback<Boolean>) ps -> {
                    ps.setString(1, entry.username());
                    ps.setObject(2, entry.appspaceId());
                    ps.setString(3, entry.requestedPath());
                    ps.setString(4, entry.outcome().name());
                    ps.setString(5, entry.reason());
                    ps.setString(6, entry.appspaceStatus());
                    ps.setString(7, entry.clientAddress());
                    return ps.execute();
                });
    }
}
