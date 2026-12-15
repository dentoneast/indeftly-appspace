# Idle-expiry check with the default 15-minute timeout (15 Dec 2026)

Closes the caveat in the plan (Phase 5, section 6 item 5, and security document section 11): the default timeout had
not been waited out. The earlier 60-second runs (`2026-12-15-idle-expiry-live-check/`) left it open.

## Setup

- App on port 38083, started with `docs/resources/app-specific/scripts/start-app.sh 38083 <log>`. No timeout override,
  so `server.servlet.session.timeout=15m` from `application.properties` applies (900 s).
- Profiles `POSTGRESQL,ADMIN_UI`. Throwaway PostgreSQL on `127.0.0.1:36433`, JWKS on `127.0.0.1:8097`.
- Idle test: `docs/resources/app-specific/scripts/idle-test.sh 38083 960`. The wait is 960 s, which is past the 900 s timeout.
- Run started 22:29:37 UTC and finished 22:45:39 UTC.
- The app log uses local time (UTC-5), so `17:28` in the log is `22:28` UTC.

## Result

| Check | Result |
| --- | --- |
| Pre-login `JSESSIONID` set | no |
| Login (`sven`) | 302 |
| Session ID changed at login | yes |
| Active check, before idle | 302 to `/wicket/object/...` (session live) |
| After 960 s idle | 302 to `/wicket/signin` (session expired) |

## App log

- `Started SimpleApp` once, in 24.5 s. 0 ERROR lines.
- 2 WARN lines, both expected: email service not configured, and `spring.jpa.open-in-view` default.
- SIGTERM after the test. The context shut down cleanly, and port 38083 stopped answering.

## Build caveat

The jar (`webapp/target/simplemultitenancy-webapp-3.6.0-exec.jar`, built 16:05 local) predates commit `3b695bb`.
It does not contain the `indeftly.appspace.admin-ui.profile` key. The session timeout does not depend on that
change, and the default profile name `ADMIN_UI` is the same, so the result stands for the current defaults.

Files: `idle-38083.txt` (test output with start and finish times), `app-38083.log` (app log).
