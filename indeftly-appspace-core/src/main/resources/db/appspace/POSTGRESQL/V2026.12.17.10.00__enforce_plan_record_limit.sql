-- Phase 4C of docs/POSTGRESQL_RLS_MULTIAPPSPACE_PLAN.md: enforce appspace_plan.max_records (shared library).
--
-- Runs as the migrator (owner of appspaces_control). Requires V2026.12.12.10.00 (plan table).
--
-- This file ships the generic enforcement function. An application attaches it to each tenant table with two
-- statement triggers (its own migration, for example V2026.12.17.10.05 in the application's folder). The application
-- must set app.current_appspace on the session, as every tenant table already needs.
--
-- Enforcement is in the database, so it applies to every write path of the runtime role, not only to application
-- code. The limit is per appspace: the count is the number of rows in the tenant table for the appspace bound to the
-- session (app.current_appspace). NULL max_records means unlimited.
--
-- Design:
--   * func_record_limit() reveals only the limit of the bound appspace, so the runtime role cannot read other
--     appspaces' limits. It is SECURITY DEFINER because the runtime role has no access to the plan table.
--   * func_enforce_record_limit() runs as the caller (SECURITY INVOKER). The runtime role's own RLS then counts only the
--     bound appspace's rows, which is the count needed. The table is taken from TG_TABLE_SCHEMA and TG_TABLE_NAME.
--   * A BEFORE statement trigger takes a transaction-scoped advisory lock on the appspace and table, so two concurrent
--     inserts for one appspace cannot both pass the check. An AFTER statement trigger counts with the transition
--     rows already written and refuses the statement if the count is over the limit.
--   * The migrator is the table owner (FORCE RLS) and sees no rows unless a break-glass row exists. Its inserts are
--     not counted; migrator writes are not a tenant path.

CREATE FUNCTION appspaces_control.func_record_limit()
RETURNS bigint
LANGUAGE sql STABLE SECURITY DEFINER
SET search_path = pg_catalog, appspaces_control
AS $$
    SELECT p.max_records
      FROM appspaces_control.appspace_registry r
      JOIN appspaces_control.appspace_plan p ON p.plan_code = r.plan_code
     WHERE r.appspace_id = NULLIF(current_setting('app.current_appspace', true), '')::uuid;
$$;

REVOKE ALL ON FUNCTION appspaces_control.func_record_limit() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION appspaces_control.func_record_limit() TO appuser_runtime;

-- Statement trigger function for any tenant table with an appspace_id column. Attach it with a BEFORE and an AFTER
-- INSERT statement trigger.
CREATE FUNCTION appspaces_control.func_enforce_record_limit()
RETURNS trigger
LANGUAGE plpgsql SECURITY INVOKER
SET search_path = pg_catalog, appspaces_control
AS $$
DECLARE
    v_appspace uuid := NULLIF(current_setting('app.current_appspace', true), '')::uuid;
    v_limit    bigint;
    v_count    bigint;
BEGIN
    IF v_appspace IS NULL THEN
        RETURN NULL;
    END IF;
    v_limit := appspaces_control.func_record_limit();
    IF v_limit IS NULL THEN
        RETURN NULL;
    END IF;

    IF TG_WHEN = 'BEFORE' THEN
        -- Serialise inserts for this appspace and table until the transaction ends.
        PERFORM pg_advisory_xact_lock(
            hashtextextended('record_limit:' || TG_TABLE_SCHEMA || '.' || TG_TABLE_NAME || ':' || v_appspace::text, 0));
        RETURN NULL;
    END IF;

    EXECUTE format('SELECT count(*) FROM %I.%I WHERE appspace_id = $1', TG_TABLE_SCHEMA, TG_TABLE_NAME)
       INTO v_count
      USING v_appspace;
    IF v_count > v_limit THEN
        RAISE EXCEPTION 'plan record limit reached: % of % records', v_count, v_limit
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END;
$$;

REVOKE ALL ON FUNCTION appspaces_control.func_enforce_record_limit() FROM PUBLIC;
