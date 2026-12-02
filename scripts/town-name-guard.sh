#!/usr/bin/env bash
set -euo pipefail

# Fails the build if a configured town name or code appears anywhere outside deployments/ and
# docs/ (Section 13.1 of docs/system-design.md: "A build check fails if any configured town
# name or code ... appears anywhere outside deployments/ and docs/").

cd "$(dirname "$0")/.."

# "maichew" is an unmistakable word, matched case-insensitively. "MCW" is a short code that can
# collide by chance with base64/hex in lock files, so it is matched case-sensitively and only as
# a whole token (not as a substring of an unrelated string).
COMMON_EXCLUDES=(
  --exclude-dir=.git
  --exclude-dir=node_modules
  --exclude-dir=target
  --exclude-dir=dist
  --exclude-dir=build
  --exclude-dir=deployments
  --exclude-dir=docs
  --exclude=town-name-guard.sh
  --exclude=package-lock.json
  --exclude=yarn.lock
  --exclude=pnpm-lock.yaml
)

MATCHES=$( {
  grep -rni 'maichew' "${COMMON_EXCLUDES[@]}" . || true
  grep -rnE '\bMCW\b' "${COMMON_EXCLUDES[@]}" . || true
} )

if [ -n "$MATCHES" ]; then
  echo "Town-name guard failed: found a town name/code outside deployments/ and docs/:" >&2
  echo "$MATCHES" >&2
  exit 1
fi

echo "Town-name guard passed: no town name/code found outside deployments/ and docs/."
