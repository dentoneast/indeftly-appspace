#!/usr/bin/env bash
# Listener live check: records app.current_appspace and search_path as set on each pooled connection.
# Method: statement logging (log_statement=all) on the Postgres fixture; the listener's set_config
# calls and the reset calls are matched to each request by log line range.
# Test fixture; not part of the repository.
# usage: listener-probe.sh PORT PG_CONTAINER
set -u
PORT=${1:-38080}
PG=${2:-b5-pg}
B=http://127.0.0.1:$PORT
DEFAULT=00000000-0000-0000-0000-000000000001
SECOND=00000000-0000-0000-0000-000000000002
MINT=/tmp/b4/mk.py
J=$(mktemp)

mark() { docker logs "$PG" 2>&1 | wc -l; }
segment() { # name startLine
  echo "=== $1"
  docker logs "$PG" 2>&1 | tail -n +"$(( $2 + 1 ))" \
    | grep -E "set_config|RESET search_path|DETAIL:  Parameters: \\\$1 = 'app.current_appspace'" \
    | sed -E 's/^[0-9-]+ [0-9:.]+ UTC \[[0-9]+\] //' | cut -c1-200
  echo
}

# A. Bearer token, default appspace
M=$(mark); TSD=$(python3 $MINT token sven $DEFAULT)
code=$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TSD" "$B/custom/simpleObjects")
echo "A bearer sven(default) /custom/simpleObjects -> HTTP $code"; sleep 1; segment "A bearer default appspace" "$M"

# B. Bearer token, second appspace
M=$(mark); TSS=$(python3 $MINT token sven $SECOND)
code=$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TSS" "$B/custom/simpleObjects")
echo "B bearer sven(second) /custom/simpleObjects -> HTTP $code"; sleep 1; segment "B bearer second appspace" "$M"

# C. No bearer token: session login as sven, then a Wicket page that reads the database
ACT=$(curl -s -c "$J" -b "$J" "$B/wicket/signin" | grep -o '<form[^>]*signInForm[^>]*>' | head -1 | sed -E 's/.*action="([^"]*)".*/\1/' | sed 's/&amp;/\&/g')
M=$(mark)
login=$(curl -s -o /dev/null -w '%{http_code}' -c "$J" -b "$J" -X POST \
  --data-urlencode "username=sven" --data-urlencode "password=$(cat /tmp/b4/throwaway-login.pw)" \
  --data-urlencode "timezone=599" --data-urlencode "rememberMeContainer:rememberMe=on" "$B/wicket/${ACT#./}")
page=$(curl -s -o /dev/null -w '%{http_code}' -c "$J" -b "$J" "$B/wicket/")
echo "C session sven (no bearer): login -> HTTP $login, /wicket/ -> HTTP $page"; sleep 1; segment "C session, no bearer (default appspace)" "$M"
rm -f "$J"
