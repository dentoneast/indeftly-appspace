# Idle-expiry live check (15 Dec 2026)

Re-run of the idle-expiry test that was not re-run after the rename and split (plan Phase 5, open item 5).
It uses a separate app with the session timeout overridden to 60 seconds, as on 14 Dec (port 38082).

## Setup

- Webapp jar rebuilt on 15 Dec with the current causeway-core, using `mvn -o package -Pjdbc-postgresql`.
  The `spring.profiles.active` property alone did not add the PostgreSQL driver to the jar.
- Started with `docs/resources/app-specific/scripts/start-app.sh 38082 <log> --server.servlet.session.timeout=60s`.
  Profiles `POSTGRESQL,ADMIN_UI`. The new `indeftly.appspace.auth.*` keys were used.
- Throwaway PostgreSQL on `127.0.0.1:36433`, same database as the other 15 Dec checks.
- Idle test: `docs/resources/app-specific/scripts/idle-test.sh 38082 75`.

## Result

| Check | Result |
| --- | --- |
| Pre-login `JSESSIONID` set | no |
| Login (`sven`) | 302 |
| Session ID changed at login | yes |
| Active check, before idle | 302 to `/wicket/object/...` (session live) |
| After 75 s idle | 302 to `/wicket/signin` (session expired) |

The 14 Dec run (`2026-12-14-session-and-client-api/idle-38082.txt`) gave the same result.

## App log

- `Started SimpleApp` once. 0 ERROR lines. 2 WARN lines, both expected: email service not configured, and
  `spring.jpa.open-in-view` default.
- The app was stopped after the test with SIGTERM and shut down cleanly.

Files: `idle-38082.txt` (test output), `app-startup-excerpt.txt` (startup lines and the WARN lines).

## Not covered

- The default 15-minute timeout (design B4) was not waited out. It needs a run of about 15 minutes, and is
  still listed in the security document, section 11.
