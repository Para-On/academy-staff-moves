#!/bin/sh
set -eu
base=http://127.0.0.1:8112/api
cookie=$(mktemp)
trap 'rm -f "$cookie"' EXIT
for tenant in acacia bamboo cedar; do
  curl -fsS -c "$cookie" -H 'Content-Type: application/json' -d "{\"company\":\"$tenant\",\"id\":31}" "$base/session" >/dev/null
  curl -fsS -b "$cookie" "$base/example" | grep -qi "$tenant"
  curl -fsS -b "$cookie" "$base/teams" >/dev/null
  curl -fsS -b "$cookie" "$base/teams/101" >/dev/null
  echo "Verified $tenant"
done
curl -fsS http://127.0.0.1:8112/actuator/health | grep -q UP && echo "Health UP"
