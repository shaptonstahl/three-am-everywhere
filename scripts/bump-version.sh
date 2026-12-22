#!/usr/bin/env bash
#
# Bump VERSION, the README's version line and CHANGELOG.md together, and commit.
# Merging that to main makes CI build, tag and release it.
#
# Usage: scripts/bump-version.sh patch|minor|major "What changed" ["Also this"...]
#
# The notes become the changelog entry and the text of the GitHub release.

set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

if [[ $# -lt 2 ]]; then
    echo "usage: $0 patch|minor|major \"What changed\" [\"Also this\"...]" >&2
    exit 2
fi
if [[ -n "$(git status --porcelain)" ]]; then
    echo "error: commit or stash your other changes first" >&2
    exit 2
fi

IFS=. read -r major minor patch < VERSION
case "$1" in
    major) version="$((major + 1)).0.0" ;;
    minor) version="$major.$((minor + 1)).0" ;;
    patch) version="$major.$minor.$((patch + 1))" ;;
    *) echo "error: expected patch, minor or major, not '$1'" >&2; exit 2 ;;
esac
shift

tmp=$(mktemp)
trap 'rm -f "$tmp"' EXIT

echo "$version" > VERSION
sed "s/^Version: .*/Version: $version/" README.md > "$tmp"
cat "$tmp" > README.md
{
    printf '# Changelog\n\n## %s - %s\n\n' "$version" "$(date +%Y-%m-%d)"
    printf -- '- %s\n' "$@"
    echo
    sed -n '/^## /,$p' CHANGELOG.md
} > "$tmp"
cat "$tmp" > CHANGELOG.md

git add VERSION README.md CHANGELOG.md
git commit -q -m "Release $version"
echo "Committed $version. Merge it to main to release it."
