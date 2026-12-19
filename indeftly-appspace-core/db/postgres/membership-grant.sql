\set ON_ERROR_STOP on
--
-- membership-grant.sql
--
-- Grants or revokes a user's membership in an appspace (plan 4B, identity section). Run as the migrator role.
-- A user can use an appspace only with a membership there. Membership is checked on every request.
--
-- Required psql variables:
--   username   Causeway / Secman user name; must equal the verified token subject ("sub")
--   slug       the appspace slug from <directory_schema>.appspace_registry
-- Optional psql variables:
--   role       APPSPACE_MEMBER (default), APPSPACE_ADMIN or APPSPACE_VIEWER
--   directory_schema  the appspace directory schema (default appspaces_directory; must match indeftly.appspace.directory.schema)
--   action     grant (default) or revoke
--   enforce_limits  on (default) or off. Plan user limit (Phase 4C): on refuses a new membership that would exceed
--              appspace_plan.max_users; off prints a NOTICE only. Pass -v enforce_limits=off only for a deliberate
--              override, and say why in the change record.
--
-- Examples:
--   psql -v username=alice -v slug=acme -v role=APPSPACE_ADMIN -f membership-grant.sql
--   psql -v username=alice -v slug=acme -v action=revoke -f membership-grant.sql
--
-- A grant on an existing membership changes the role and increments membership_version.
-- A grant refuses a user with no Secman account, so that a membership cannot name an unknown subject.
-- A locked Secman account is allowed (a NOTICE is shown); the application refuses it on every request anyway.
--

\if :{?role}
\else
\set role 'APPSPACE_MEMBER'
\endif
\if :{?action}
\else
\set action 'grant'
\endif
\if :{?enforce_limits}
\else
\set enforce_limits 'on'
\endif
\if :{?directory_schema}
\else
\set directory_schema appspaces_directory
\endif

-- Pass values to the DO block through session settings (psql does not substitute inside $$ strings).
-- The directory schema is used through EXECUTE format(... %I ...), so it can be set per installation.
SELECT set_config('membership.username', :'username', false),
       set_config('membership.slug', :'slug', false),
       set_config('membership.role', :'role', false),
       set_config('membership.action', :'action', false),
       set_config('membership.enforce_limits', :'enforce_limits', false),
       set_config('membership.directory_schema', :'directory_schema', false)
\g /dev/null

DO $$
DECLARE
    v_user   text := current_setting('membership.username');
    v_slug   text := current_setting('membership.slug');
    v_role   text := current_setting('membership.role');
    v_action text := current_setting('membership.action');
    v_enforce text := current_setting('membership.enforce_limits');
    v_dir    text := current_setting('membership.directory_schema');
    v_appspace uuid;
    v_status   text;
    v_rows     integer;
    v_max      integer;
    v_count    integer;
    v_exists   boolean;
BEGIN
    IF v_dir !~ '^[a-z_][a-z0-9_]{0,62}$' OR v_dir = 'public' OR v_dir LIKE 'pg\_%' THEN
        RAISE EXCEPTION 'directory_schema "%" is not allowed', v_dir;
    END IF;
    IF v_enforce NOT IN ('on', 'off') THEN
        RAISE EXCEPTION 'enforce_limits must be on or off, not "%"', v_enforce;
    END IF;
    IF v_action NOT IN ('grant', 'revoke') THEN
        RAISE EXCEPTION 'action must be grant or revoke, not "%"', v_action;
    END IF;
    IF v_role NOT IN ('APPSPACE_ADMIN', 'APPSPACE_MEMBER', 'APPSPACE_VIEWER') THEN
        RAISE EXCEPTION 'role "%" is not one of APPSPACE_ADMIN, APPSPACE_MEMBER, APPSPACE_VIEWER', v_role;
    END IF;
    IF length(btrim(v_user)) = 0 THEN
        RAISE EXCEPTION 'username is empty';
    END IF;

    EXECUTE format('SELECT r.appspace_id FROM %I.appspace_registry r WHERE r.slug = $1', v_dir)
       INTO v_appspace USING v_slug;
    IF v_appspace IS NULL THEN
        RAISE EXCEPTION 'no appspace with slug "%"', v_slug;
    END IF;

    IF v_action = 'revoke' THEN
        EXECUTE format('DELETE FROM %I.appspace_membership m WHERE m.appspace_id = $1 AND m.username = $2', v_dir)
           USING v_appspace, v_user;
        GET DIAGNOSTICS v_rows = ROW_COUNT;
        IF v_rows = 0 THEN
            RAISE NOTICE 'no membership of % in %; nothing revoked', v_user, v_slug;
        ELSE
            RAISE NOTICE 'membership of % in % revoked', v_user, v_slug;
        END IF;
        RETURN;
    END IF;

    SELECT u.status INTO v_status
      FROM causewayextsecman.applicationuser u
     WHERE u.username = v_user;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'no Secman user named "%"; create the user before granting membership', v_user;
    END IF;
    IF v_status <> 'UNLOCKED' THEN
        RAISE NOTICE 'Secman user % is % (the application refuses locked users)', v_user, v_status;
    END IF;

    -- Plan limit on users (Phase 4C). Counted only for a new membership: a role change adds no user.
    -- On by default: the grant is refused over the limit. enforce_limits=off reports it as a NOTICE only.
    EXECUTE format('SELECT EXISTS (SELECT 1 FROM %I.appspace_membership m WHERE m.appspace_id = $1 AND m.username = $2)',
                   v_dir) INTO v_exists USING v_appspace, v_user;
    IF NOT v_exists THEN
        EXECUTE format('SELECT p.max_users FROM %1$I.appspace_registry r JOIN %1$I.appspace_plan p ON p.plan_code = r.plan_code
                         WHERE r.appspace_id = $1', v_dir) INTO v_max USING v_appspace;
        IF v_max IS NOT NULL THEN
            EXECUTE format('SELECT count(*) FROM %I.appspace_membership m WHERE m.appspace_id = $1', v_dir)
               INTO v_count USING v_appspace;
            IF v_count >= v_max THEN
                IF v_enforce = 'on' THEN
                    RAISE EXCEPTION 'plan user limit reached in %: % of % users', v_slug, v_count, v_max;
                END IF;
                RAISE NOTICE 'plan user limit reached in % (not enforced): % of % users', v_slug, v_count, v_max;
            END IF;
        END IF;
    END IF;

    EXECUTE format($q$INSERT INTO %I.appspace_membership (appspace_id, username, role)
                      VALUES ($1, $2, $3)
                      ON CONFLICT (appspace_id, username) DO UPDATE
                          SET role = EXCLUDED.role,
                              membership_version = appspace_membership.membership_version + 1,
                              granted_at = now(),
                              granted_by = session_user$q$, v_dir)
       USING v_appspace, v_user, v_role;

    RAISE NOTICE 'membership of % in % granted as %', v_user, v_slug, v_role;
END
$$;
