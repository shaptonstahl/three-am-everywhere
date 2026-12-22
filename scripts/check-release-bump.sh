#!/usr/bin/env bash
#
# Fail when something that ships has changed since the last release tag but
# VERSION has not. CI only releases a new VERSION, so such a change would sit on
# main and never reach a phone.
#
# Usage: scripts/check-release-bump.sh
#
# Compares commits, so uncommitted work does not count. Needs the release tags;
# with none (before the first release) there is nothing to compare and it passes.

set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

shipped=(app/src/main app/build.gradle.kts build.gradle.kts gradle.properties)

if ! latest=$(git describe --tags --abbrev=0 --match 'v[0-9]*' 2>/dev/null); then
    echo "OK: no release tag yet"
    exit 0
fi

version=$(git show HEAD:VERSION)
if [[ "v$version" != "$latest" ]]; then
    echo "OK: VERSION is $version and the last release is $latest"
elif git diff --quiet "$latest" HEAD -- "${shipped[@]}"; then
    echo "OK: nothing that ships has changed since $latest"
else
    echo "error: shipped files changed since $latest, but VERSION is still $version." >&2
    echo "Run: scripts/bump-version.sh patch \"What changed\"   # or minor, major" >&2
    git diff --stat "$latest" HEAD -- "${shipped[@]}" >&2
    exit 1
fi
