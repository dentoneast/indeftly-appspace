\set ON_ERROR_STOP on
--
-- appspace-provision.sql
--
-- Registers a new appspace in <directory_schema>.appspace_registry. Run as the migrator role.
--
-- Required psql variables:
--   slug            appspaceNNN (three digits, for example appspace001); appspace-generate.sh applies the same rule
--   display_name    shown in the UI (1-120 chars)
-- Optional psql variables:
--   description     shown in the UI (default: empty, stored as NULL)
--   status          PENDING (default), ACTIVE, SUSPENDED or ARCHIVED
--   directory_schema  the appspace directory schema (default appspaces_directory). Must equal
--                   indeftly.appspace.directory.schema in the application.
--
-- Example:
--   psql -v slug=appspace001 -v display_name='Acme Ltd' -v description='Acme workspace' -f appspace-provision.sql
--
-- Reserved slugs are refused here. The list must be kept in sync with the application's list.
-- Slugs are not changed by this script. Renaming an ACTIVE appspace is a separate provisioning action.
-- Note: the slug rules are also enforced by a CHECK constraint on the table.
--

\if :{?directory_schema}
\else
\set directory_schema appspaces_directory
\endif
\if :{?description}
\else
\set description ''
\endif
\if :{?status}
\else
\set status 'PENDING'
\endif

-- Pass values to the DO block through session settings (psql does not substitute inside $$ strings).
SELECT set_config('provision.slug', :'slug', false),
       set_config('provision.display_name', :'display_name', false),
       set_config('provision.description', :'description', false),
       set_config('provision.status', :'status', false),
       set_config('provision.directory_schema', :'directory_schema', false)
\g /dev/null

DO $$
DECLARE
    v_slug text := current_setting('provision.slug');
BEGIN
    IF v_slug IN ('www', 'api', 'admin', 'app', 'static', 'assets', 'login', 'logout',
                  'health', 'actuator', 'default', 'appspace000') THEN
        RAISE EXCEPTION 'slug "%" is reserved', v_slug;
    END IF;

    EXECUTE format(
        'INSERT INTO %I.appspace_registry (appspace_id, slug, display_name, description, status)'
        || ' VALUES (gen_random_uuid(), $1, $2, NULLIF($3, ''''), $4)',
        current_setting('provision.directory_schema'))
    USING v_slug,
          current_setting('provision.display_name'),
          current_setting('provision.description'),
          current_setting('provision.status');

    RAISE NOTICE 'appspace % provisioned with status %', v_slug, current_setting('provision.status');
END
$$;
