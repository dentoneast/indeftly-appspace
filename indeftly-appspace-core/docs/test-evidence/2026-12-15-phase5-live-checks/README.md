# Phase 5 live checks (15 Dec 2026)

Re-run of the 14 Dec live bearer, cookie and appspace checks on the new module layout
(`indeftly-appspace-core`, `indeftly-appspace-causeway-core`, `indeftly-appspace-eclipselink-core`).

Setup:
- Throwaway `postgres:17` on `127.0.0.1:36433`, database `simplemultitenancy`. Runtime role `appuser_runtime`, migrator `appuser_migrator`.
- Webapp exec jar built with `-Dspring.profiles.active=POSTGRESQL`, run with profiles `POSTGRESQL,ADMIN_UI` on port 38080.
- JWKS on `127.0.0.1:8097`, throwaway RSA key. Issuer `https://idp.local.test/`, audience `simplemultitenancy-api`.
- Scripts: the 14 Dec scripts in `../2026-12-14-session-and-client-api/`, unchanged.

## Results

| Output | Script | Result | 14 Dec result |
| --- | --- | --- | --- |
| `bc-38080.txt` | `bearer-cookie-test.sh 38080` | 16/16 pass | 16/16 |
| `cookie-reuse-38080.txt` | `cookie-reuse-test.sh 38080` | 11/11 pass | 11/11 |
| `admin-cookie-38080.txt` | `admin-cookie-test.sh 38080` (run with `bash`) | output matches 14 Dec | matches |
| `fixation-38080.txt` | `fixation-test.sh 38080` | regenerated: yes | regenerated: yes |

`live-checks.txt` is the earlier full run of the same scripts on the same app (16/16, 11/11, admin, fixation). The four
files above are the re-run that produced the results in this table.

## Not re-run

- `idle-test.sh`: the 14 Dec run used a 60-second app on port 38082. It was not part of this phase's set. Idle
  expiry for the 15-minute timeout (design B4) is still open, as noted in the 14 Dec README.
