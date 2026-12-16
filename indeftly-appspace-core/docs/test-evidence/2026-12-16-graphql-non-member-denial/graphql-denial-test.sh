#!/usr/bin/env bash
# Live check: GraphQL refuses a bearer token whose subject is not a member of the bound appspace
# (plan phase 4B step 5 gap; the 15 Dec bearer-cookie script covered /custom and /restful only).
# Test fixture (not part of the repository). Uses the JWKS fixture in /tmp/b4 (mk.py).
# usage: graphql-denial-test.sh PORT
set -u
PORT=${1:-38080}
B=http://127.0.0.1:$PORT
DEFAULT=00000000-0000-0000-0000-000000000001
SECOND=00000000-0000-0000-0000-000000000002
ACME=$(cat /tmp/jwt-verify/acme.uuid)
MINT=/tmp/b4/mk.py
BODY=$(mktemp)
PASS=0; FAIL=0
GQL='{"query":"{ __typename }"}'

check() { # name expected observed
  if [[ "$2" == "$3" ]]; then PASS=$((PASS+1)); r=PASS; else FAIL=$((FAIL+1)); r=FAIL; fi
  printf '%-4s | %-62s | %-5s | %s\n' "$r" "$1" "$2" "$3"
}
gql() { # bearer -> http code; body in $BODY
  curl -s -o "$BODY" -w '%{http_code}' -H "Authorization: Bearer $1" \
    -H 'Content-Type: application/json' -X POST -d "$GQL" "$B/graphql"
}
has_data() { grep -q '"data"' "$BODY" && echo 1 || echo 0; }

# Controls: members get data (proves the token and the endpoint work)
check "/graphql: sven, default (member) control" 200 "$(gql "$(python3 $MINT token sven $DEFAULT)")"
check "  body has data" 1 "$(has_data)"
check "/graphql: sven, second (member) control" 200 "$(gql "$(python3 $MINT token sven $SECOND)")"
check "  body has data" 1 "$(has_data)"

# Denials: no membership on the bound appspace
check "/graphql: sven, acme (non-member appspace)" 403 "$(gql "$(python3 $MINT token sven $ACME)")"
check "  body has no data" 0 "$(has_data)"
check "/graphql: alice, default (no membership)" 403 "$(gql "$(python3 $MINT token alice $DEFAULT)")"
check "  body has no data" 0 "$(has_data)"
check "/graphql: secman-admin, second (no membership)" 403 "$(gql "$(python3 $MINT token secman-admin $SECOND)")"
check "  body has no data" 0 "$(has_data)"

# Unauthenticated
check "/graphql: no bearer" 401 "$(curl -s -o "$BODY" -w '%{http_code}' -H 'Content-Type: application/json' -X POST -d "$GQL" "$B/graphql")"

echo
echo "PASS=$PASS FAIL=$FAIL"
rm -f "$BODY"
