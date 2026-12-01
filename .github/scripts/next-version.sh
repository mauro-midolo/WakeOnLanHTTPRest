#!/usr/bin/env bash
#
# Prints the version of the next release, given the current pom version (e.g. 2.4.1-SNAPSHOT):
# - the pom version without -SNAPSHOT, if it is greater than the latest released version;
# - otherwise the latest released version with the patch number increased.
# To release a new minor/major version, set it in the pom (e.g. 2.5.0-SNAPSHOT).
#
# Released versions are read from the git tags: vX.Y.Z and WakeOnLanHTTPRest-X.Y.Z (old format).

set -euo pipefail

if [ $# -ne 1 ]; then
    echo "Usage: $0 <pom version>" >&2
    exit 2
fi

base=${1%-SNAPSHOT}
if ! [[ $base =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
    echo "Unsupported pom version: $1 (expected X.Y.Z or X.Y.Z-SNAPSHOT)" >&2
    exit 1
fi

latest=$(git tag --list 'v*' 'WakeOnLanHTTPRest-*' \
    | sed -E 's/^(v|WakeOnLanHTTPRest-)//' \
    | grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' \
    | sort -V | tail -n 1 || true)

if [ -z "$latest" ]; then
    echo "$base"
elif [ "$base" != "$latest" ] && [ "$(printf '%s\n%s\n' "$base" "$latest" | sort -V | tail -n 1)" = "$base" ]; then
    echo "$base"
else
    IFS=. read -r major minor patch <<< "$latest"
    echo "$major.$minor.$((patch + 1))"
fi
