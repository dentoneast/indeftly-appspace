# Listener live check, 15 Dec 2026

Checks what `AppspaceSessionListener` sets on each pooled connection: `app.current_appspace` and `search_path`. Closes section 6, item 6 of `APPSPACE_CORE_EXTRACTION_PLAN.md`.

## Method

- Fixture: `postgres:17` container `b5-pg` on `127.0.0.1:36433`, database `simplemultitenancy`. Webapp jar `simplemultitenancy-webapp-3.6.0-exec.jar` (built 15 Dec, POSTGRESQL profile).
- App: `start-app.sh 38080`, profiles `POSTGRESQL,ADMIN_UI`. Startup finished at 17:11:27.898 local (`Started SimpleApp in 24.998 seconds`). No ERROR lines in `app-38080.log`.
- Test inputs outside the repo: `/tmp/b4/mk.py` mints the bearer tokens, and `/tmp/b4/throwaway-login.pw` holds the throwaway login password. Both are needed to re-run the probe.
- Recording: `ALTER SYSTEM SET log_statement = 'all'` on `b5-pg` for the run. The listener's `set_config` calls are logged with their bound values (`DETAIL: Parameters`). The setting was reset to `none` afterwards.
- Script: `listener-probe.sh 38080 b5-pg`.

## Result

| Request | Appspace set on connection | `search_path` | Reset on release | HTTP |
| --- | --- | --- | --- | --- |
| A. Bearer sven, default appspace `…0001`, `/custom/simpleObjects` | `00000000-0000-0000-0000-000000000001` | `simple, public` | `set_config('app.current_appspace', '')` and `RESET search_path` | 200 |
| B. Bearer sven, second appspace `…0002`, `/custom/simpleObjects` | `00000000-0000-0000-0000-000000000002` | `simple, public` | same | 200 |
| C. No bearer: session login as sven, then `/wicket/` | `00000000-0000-0000-0000-000000000001` (default-id) | `simple, public` | same | login 302, `/wicket/` 302 |

Each request's `set_config` is followed by the reset on release, so no value leaks between checkouts. The appspace follows the verified token, and a request without a token falls back to `eclipselink.appspace.default-id`, as the class doc describes.

Caveat: `/wicket/` returned 302, not 200. The check covers the connection context, not the page content.

## What each line means

The listener runs two statements per connection checkout:

1. On acquire: `SELECT set_config($1, $2, false), set_config('search_path', $3, false)`, with `$1 = 'app.current_appspace'`, `$2` = the appspace id, and `$3 = 'simple, public'`. The `DETAIL: Parameters` line shows the bound values.
2. On release: `SELECT set_config('app.current_appspace', '', false)`, then `RESET search_path`.

`set_config(..., false)` makes the value session-wide, not transaction-local. That is why the reset on release is needed. Without it, the next checkout could inherit the previous appspace.

For each request, the appspace comes from the verified bearer token. A request with no token uses `eclipselink.appspace.default-id`. Both values appear in the table above.

## How the probe attributes lines to requests

Postgres does not log a request id, so the probe attributes lines by time window. It records the log line count before each request, then prints the matching lines after the request finishes.

- A request can check out more than one pooled connection. Scenario C produced 6 acquire/release pairs. They ran on two connections, PID `[915]` and `[916]`, which the probe output does not show.
- Lines from different connections can interleave. In `probe-output.txt`, scenario C has a reset (`[915]`) that comes after a set and reset pair from `[916]`. That reset has no set directly above it in the output. Its own set is a few lines earlier in the segment, on `[915]`.
- Startup lines fall in the same log. Two lines at 22:11:11 UTC set only `search_path`, with no `app.current_appspace`. The listener always sets both, so these are not listener calls. Their source was not traced.

## Two probe runs

| Run (local) | Postgres window (UTC) | Saved as | Result |
| --- | --- | --- | --- |
| 17:11:50 | 22:11:50 to 22:11:51 | `pg-set-config-lines.txt` | Scenarios A and B. No session-request lines were saved for this run. |
| 17:13:14 | 22:13:14 to 22:13:16 | `probe-output.txt` | Scenarios A, B, and C. The result table is from this run. |

`pg-set-config-lines.txt` also includes the startup lines from 22:11:27 UTC, which fall during app startup, before the first run.

## What this shows and does not show

Shows: for each checked request, the listener set the expected appspace and `search_path` on the pooled connection, and reset both on release.

Does not show:

- That row-level isolation works. The check does not read data or compare rows across appspaces. That is covered by the RLS and tenant tests.
- Page content for the session request (see the 302 caveat).
- Any request beyond the three scenarios.

## Files

- `listener-probe.sh`: the probe. Usage: `listener-probe.sh PORT PG_CONTAINER`. The Postgres container needs `log_statement = 'all'` set before the run.
- `probe-output.txt`: output of the 17:13 run, with the `set_config` lines per request.
- `pg-set-config-lines.txt`: Postgres log lines for the 17:11 run and app startup. This is not the source of the result table on its own.
- `app-38080.log`, `app-startup-excerpt.txt`: app log and startup warnings.

## Historical note (18 Dec 2026)

The default appspace was then slugged `default`. It is now `appspace000` (migration `V2026.12.18.10.00`). The UUID `00000000-0000-0000-0000-000000000001` is unchanged, and the results above are unaffected. The logs and this README are kept as recorded.
