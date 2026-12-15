# 15 Dec 2026: live checks after the configuration key rename (decision 4)

App: webapp jar built 13:06 with `POSTGRESQL,ADMIN_UI`, started by `docs/resources/app-specific/scripts/start-app.sh` on port 38080.
Keys used: `indeftly.appspace.auth.{jwk-set-uri,issuer,audience}` (the former `causeway.auth.bearer.*` keys are not set).
Throwaway database b5-pg (127.0.0.1:36433), JWKS on 8097.

Results: bearer-cookie 16/16, cookie-reuse 11/11, admin-cookie matches the 14 Dec and 15 Dec split results.
The app log has no ERROR lines. Files: `bearer-cookie-38080.txt`, `cookie-reuse-38080.txt`, `admin-cookie-38080.txt`, `app-startup-excerpt.txt`.
Note: the start command also passed an unused `--appspace.default-id=x` argument. The app does not read that key.
