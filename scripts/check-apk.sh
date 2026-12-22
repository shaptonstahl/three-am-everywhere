#!/usr/bin/env bash
#
# Check a built APK: its version, its permissions, that it is not debuggable, and
# that it is signed with our key.
#
# Usage: scripts/check-apk.sh [--unsigned] file.apk
#
# --unsigned skips the signature check, for builds made without the key.
# Needs ANDROID_HOME.

set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

# Fingerprint of the signing certificate, which is public. Android refuses an
# update signed with any other key.
signer=3d24e489b9dfc2a964f0cc121c771b3de37edfe337e7263e1f9f5eefcec0991d

# Everything the app may ask for. The README promises no network or location.
allowed="android.permission.POST_NOTIFICATIONS
android.permission.RECEIVE_BOOT_COMPLETED
android.permission.SCHEDULE_EXACT_ALARM
android.permission.USE_EXACT_ALARM
android.permission.VIBRATE"

signed=true
if [[ "${1:-}" == --unsigned ]]; then
    signed=false
    shift
fi
apk=${1:?usage: $0 [--unsigned] file.apk}
tools="$ANDROID_HOME/build-tools/36.0.0"

fail() {
    echo "error: $apk: $1" >&2
    exit 1
}

badging=$("$tools/aapt2" dump badging "$apk")

version=$(sed -n "s/^package:.* versionName='\([^']*\)'.*/\1/p" <<<"$badging")
[[ "$version" == "$(cat VERSION)" ]] || fail "its version is '$version', but VERSION says $(cat VERSION)"

permissions=$(sed -n "s/^uses-permission: name='\([^']*\)'.*/\1/p" <<<"$badging" | LC_ALL=C sort)
[[ "$permissions" == "$allowed" ]] || fail "unexpected permissions:
$(diff <(echo "$allowed") <(echo "$permissions") || true)"

if grep -q '^application-debuggable' <<<"$badging"; then
    fail "it is debuggable"
fi

if "$signed"; then
    certs=$("$tools/apksigner" verify --print-certs "$apk") || fail "its signature does not verify"
    actual=$(sed -n 's/.*certificate SHA-256 digest: //p' <<<"$certs")
    [[ "$actual" == "$signer" ]] || fail "it is signed with a different key: $actual"
fi

echo "OK: $apk is $version"
