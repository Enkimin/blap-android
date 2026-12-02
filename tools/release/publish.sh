#!/usr/bin/env bash
#
# Copyright (c) 2026 Blap
#
# SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
# Please see LICENSE files in the repository root for full details.
#
# Publish a signed Blap APK as the release of a tag: on git.utn.lol first, then on GitHub.
#
# Usage: tools/release/publish.sh <tag> <signed.apk>
#   FORGE_TOKEN   Gitea token that may write releases on enki/blap-android
#   GITHUB_TOKEN  GitHub token that may write releases on Enkimin/blap-android
#   FORGE_API     Gitea API base (default: its LAN address; the public one is slow for uploads)
#
# - The release notes are the message of the annotated tag (`git tag -a vX.Y.Z -F notes.md`).
#   Blap shows them in its update prompt, so the tag must have a message.
# - A version with a pre-release part (1.2.6-dev.1) is published as a prerelease and never
#   marked latest: only apps set to "Get dev builds" are offered it.
# - Listing a full release on Zapstore is a separate, manual step (`zsp publish`): it needs
#   the publisher's Nostr signer, which does not live on a build machine.
set -euo pipefail

tag="${1:?tag, e.g. v1.2.6-dev.1}"
apk="${2:?path of the signed apk}"
: "${FORGE_TOKEN:?set FORGE_TOKEN}" "${GITHUB_TOKEN:?set GITHUB_TOKEN}"
forge="${FORGE_API:-http://10.0.50.15:8086/api/v1}/repos/enki/blap-android"
github="https://api.github.com/repos/Enkimin/blap-android"
version="${tag#v}"
name="blap-android-${version}-universal-release.apk"
sdk="${ANDROID_HOME:-$HOME/Android/Sdk}"

# The APK must be the version the tag names, or updaters would offer a file that is not it.
aapt="$(ls "$sdk"/build-tools/*/aapt2 | sort -V | tail -1)"
built="$("$aapt" dump badging "$apk" | sed -n "s/^package:.* versionName='\([^']*\)'.*/\1/p")"
[ "$built" = "$version" ] || { echo "The APK is version '$built' but the tag is $tag. Set Versions.kt to match the tag." >&2; exit 1; }

notes="$(git tag -l --format='%(contents)' "$tag")"
[ -n "${notes//[[:space:]]/}" ] || { echo "Tag $tag has no message; the release notes come from it." >&2; exit 1; }
case "$version" in *-*) pre=true ;; *) pre=false ;; esac

work="$(mktemp -d)"; trap 'rm -rf "$work"' EXIT
# Tokens go to curl through a config file, never on the command line (which `ps` shows).
printf 'header = "Authorization: token %s"\n' "$FORGE_TOKEN" > "$work/forge.curl"
printf 'header = "Authorization: Bearer %s"\nheader = "Accept: application/vnd.github+json"\n' "$GITHUB_TOKEN" > "$work/github.curl"
json() { python3 -c 'import json,sys; print(json.dumps(dict(tag_name=sys.argv[1], name=sys.argv[1], body=sys.argv[2], draft=sys.argv[3]=="true", prerelease=sys.argv[4]=="true")))' "$tag" "$notes" "$1" "$pre"; }
field() { python3 -c 'import json,sys; print(json.load(sys.stdin)[sys.argv[1]])' "$1"; }

echo "== git.utn.lol"
json false > "$work/release.json"
id="$(curl -sS --fail-with-body -K "$work/forge.curl" -X POST -H 'Content-Type: application/json' -d @"$work/release.json" "$forge/releases" | field id)"
curl -sS --fail-with-body --retry 4 --retry-all-errors -o /dev/null -K "$work/forge.curl" -X POST -F "attachment=@$apk" "$forge/releases/$id/assets?name=$name"
echo "published $tag with $name"

echo "== mirror"
curl -sS -o /dev/null -K "$work/forge.curl" -X POST "$forge/push_mirrors-sync" || true
for _ in $(seq 1 120); do
    code="$(curl -sS -o /dev/null -w '%{http_code}' -K "$work/github.curl" "$github/git/ref/tags/$tag")"
    [ "$code" = 200 ] && break
    sleep 5
done
[ "$code" = 200 ] || { echo "Tag $tag did not reach GitHub within 10 minutes; publish there once the mirror has caught up." >&2; exit 1; }

echo "== GitHub"
# Draft first, so no updater sees the release before its file is there.
json true > "$work/release.json"
id="$(curl -sS --fail-with-body -K "$work/github.curl" -X POST -H 'Content-Type: application/json' -d @"$work/release.json" "$github/releases" | field id)"
curl -sS --fail-with-body --retry 4 --retry-all-errors -o /dev/null -K "$work/github.curl" -X POST -H 'Content-Type: application/octet-stream' --data-binary @"$apk" "https://uploads.github.com/repos/Enkimin/blap-android/releases/$id/assets?name=$name"
latest="$([ "$pre" = true ] && echo false || echo true)"
curl -sS --fail-with-body -K "$work/github.curl" -X PATCH -H 'Content-Type: application/json' -d "{\"draft\":false,\"prerelease\":$pre,\"make_latest\":\"$latest\"}" "$github/releases/$id" | field html_url
