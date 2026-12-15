# Live checks after the store split (15 Dec 2026)

Re-run of the 14 Dec live bearer, cookie and admin checks on the build that contains the `UnlockedUserCheck` split
(`indeftly-appspace` commit `1fce79c`). It follows the pre-split Phase 5 run in `../2026-12-15-phase5-live-checks/`, which is kept unchanged.

Setup:
- Throwaway `postgres:17` on `127.0.0.1:36433`, database `simplemultitenancy`, reused from the Phase 5 run. The schema is unchanged by the split. Runtime role `appuser_runtime`, migrator `appuser_migrator`.
- Modules installed from `1fce79c` (`indeftly-appspace-core`, `indeftly-appspace-causeway-core`). The webapp exec jar was rebuilt with `-Dspring.profiles.active=POSTGRESQL`. It contains `indeftly/appspace/causeway/access/CausewaySecmanUnlockedUserCheck.class` and `indeftly/appspace/access/UnlockedUserCheck.class`.
- Run with profiles `POSTGRESQL,ADMIN_UI` on port 38080 via the 14 Dec `start-app.sh`, unchanged. JWKS on `127.0.0.1:8097`.
- Scripts: the 14 Dec scripts in `../2026-12-14-session-and-client-api/`, unchanged.

## Results

| Output | Script | Result | Pre-split (15 Dec) | 14 Dec |
| --- | --- | --- | --- | --- |
| `bc-38080.txt` | `bearer-cookie-test.sh 38080` | 16/16 pass | 16/16 | 16/16 |
| `cookie-reuse-38080.txt` | `cookie-reuse-test.sh 38080` | 11/11 pass | 11/11 | 11/11 |
| `admin-cookie-38080.txt` | `admin-cookie-test.sh 38080` | identical to 14 Dec | identical | matches |
| `fixation-38080.txt` | `fixation-test.sh 38080` | regenerated: yes | yes | yes |

The app log has no ERROR lines. Refusals in the log are the expected ones: `alice` (token subject with no user, "user unknown or locked"
via the new Secman check), `sven` on the second appspace ("no membership") and `secman-admin` on the second appspace ("no membership").

## Not re-run

- `idle-test.sh`: needs a separate 60-second app. It was not part of this run.
