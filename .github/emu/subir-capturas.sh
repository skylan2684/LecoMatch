#!/usr/bin/env bash
# Sube capturas/apiNN a la rama «capturas» (carpeta = commit corto).
set -u
API="$1"
[ -d "capturas/api$API" ] || exit 0
SHA="$(git rev-parse --short HEAD)-r${GITHUB_RUN_NUMBER:-0}"
URL="https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git"
rm -rf /tmp/cap
if ! git clone -q --depth 1 --branch capturas "$URL" /tmp/cap 2>/dev/null; then
  mkdir -p /tmp/cap && cd /tmp/cap && git init -q && git checkout -q -b capturas && git remote add origin "$URL" && cd - >/dev/null
fi
mkdir -p "/tmp/cap/$SHA"
rm -rf "/tmp/cap/$SHA/api$API"
cp -r "capturas/api$API" "/tmp/cap/$SHA/"
cd /tmp/cap
git config user.name "github-actions"; git config user.email "github-actions@users.noreply.github.com"
git add -A && git commit -q -m "Capturas $SHA api$API" || exit 0
for i in 1 2 3 4 5; do
  git push -q origin capturas && exit 0
  sleep $((RANDOM % 6 + 2)); git pull -q --rebase origin capturas || true
done
exit 1
