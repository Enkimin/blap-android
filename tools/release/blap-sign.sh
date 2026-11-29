#!/usr/bin/env bash
#
# Copyright (c) 2026 Blap
#
# SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
# Please see LICENSE files in the repository root for full details.
#
# Sign a Blap release APK with Blap's private key, rotated from the shared debug key.
#
# `./gradlew assembleFdroidRelease` signs with app/signature/debug.keystore, which is
# public (it comes from Element X). Releases up to 1.2.0 shipped like that. From 1.2.1
# the APK is re-signed here with both keys plus the rotation record ("lineage"):
#   - Android 9+ (API 28) verifies the new private key and, once it has installed a
#     rotated build, refuses updates signed with only the old key.
#   - Android 7 and 8 cannot rotate and keep verifying the old key.
#
# The private key, its password file and the lineage live OUTSIDE the repository:
#   BLAP_SIGNING_DIR (default ~/.blap-signing) holding
#     blap-release.jks   keystore, key alias "blap"
#     keystore.pass      keystore password
#     lineage.bin        made once with `apksigner rotate`
# Lose them and existing installs can never be updated again. Keep a backup.
#
# Usage: tools/release/blap-sign.sh <input.apk> <output.apk>
set -euo pipefail

in="${1:?input apk}"
out="${2:?output apk}"
dir="${BLAP_SIGNING_DIR:-$HOME/.blap-signing}"
sdk="${ANDROID_HOME:-$HOME/Android/Sdk}"
apksigner="$(ls "$sdk"/build-tools/*/apksigner | sort -V | tail -1)"
repo="$(cd "$(dirname "$0")/../.." && pwd)"

"$apksigner" sign \
    --ks "$repo/app/signature/debug.keystore" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android \
    --next-signer \
    --ks "$dir/blap-release.jks" --ks-key-alias blap --ks-pass "file:$dir/keystore.pass" \
    --lineage "$dir/lineage.bin" \
    --rotation-min-sdk-version 28 \
    --out "$out" "$in"

"$apksigner" verify --verbose --print-certs "$out" | grep -E "Verified using|certificate DN|certificate SHA-256"
