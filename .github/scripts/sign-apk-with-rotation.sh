#!/usr/bin/env bash
# Signs the release APK so that installs signed with either of the app's two keys can update
# in place, without uninstalling.
#
# v1.2 and older were signed with an old key (OLD_KEY_SHA256), v1.4.x with the upload key
# (NEW_KEY_SHA256). The APK is signed with both through APK Signature Scheme v3 key rotation:
#   - Android 9 and newer (API 28+) see the upload key and accept the old key as its
#     predecessor, so installs signed with either key update.
#   - Android 7 and 8 (API 24-27) have no v3 and see only the old key, so v1.2 installs
#     update there and v1.4.x installs cannot.
#
# Usage: sign-apk-with-rotation.sh BUILD_TOOLS_DIR UNSIGNED_APK SIGNED_APK
#
# Environment:
#   LEGACY_KEYSTORE_BASE64   old keystore (alias androiddebugkey, password "android")
#   KEYSTORE_FILE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD   upload key
#   OLD_KEY_SHA256, NEW_KEY_SHA256   expected certificate digests (AA:BB:... form); the
#                                    script fails if the signed APK shows anything else
set -euo pipefail

BUILD_TOOLS=$1
IN=$2
OUT=$3
: "${LEGACY_KEYSTORE_BASE64:?}" "${KEYSTORE_FILE_BASE64:?}" "${KEY_ALIAS:?}"
: "${KEYSTORE_PASSWORD:?}" "${KEY_PASSWORD:?}" "${OLD_KEY_SHA256:?}" "${NEW_KEY_SHA256:?}"
export KEYSTORE_PASSWORD KEY_PASSWORD

APKSIGNER="$BUILD_TOOLS/apksigner"
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

printf '%s' "$LEGACY_KEYSTORE_BASE64" | base64 --decode > "$WORK/old.keystore"
printf '%s' "$KEYSTORE_FILE_BASE64" | base64 --decode > "$WORK/upload.keystore"

OLD_SIGNER=(--ks "$WORK/old.keystore" --ks-key-alias androiddebugkey
  --ks-pass pass:android --key-pass pass:android)
NEW_SIGNER=(--ks "$WORK/upload.keystore" --ks-key-alias "$KEY_ALIAS"
  --ks-pass env:KEYSTORE_PASSWORD --key-pass env:KEY_PASSWORD)

# The lineage records that the old key hands over to the upload key.
"$APKSIGNER" rotate --out "$WORK/lineage" \
  --old-signer "${OLD_SIGNER[@]}" --new-signer "${NEW_SIGNER[@]}"

"$BUILD_TOOLS/zipalign" -f -p 4 "$IN" "$WORK/aligned.apk"

# By default the rotated key applies from API 33 (v3.1); 28 makes it apply from Android 9.
"$APKSIGNER" sign --in "$WORK/aligned.apk" --out "$OUT" \
  "${OLD_SIGNER[@]}" --next-signer "${NEW_SIGNER[@]}" \
  --lineage "$WORK/lineage" --rotation-min-sdk-version 28

# Prints the certificate digest Android sees on API levels $1 to $2.
signer_for() {
  "$APKSIGNER" verify --print-certs --min-sdk-version "$1" --max-sdk-version "$2" "$OUT" \
    | grep -m1 'certificate SHA-256 digest' | awk '{print $NF}' \
    | tr 'a-f' 'A-F' | sed 's/../&:/g; s/:$//'
}

check() {
  local actual
  actual=$(signer_for "$1" "$2")
  echo "API $1-$2 sees $actual"
  if [ "$actual" != "$3" ]; then
    echo "::error::On API $1-$2 the APK is signed with ${actual:-nothing}, expected $3."
    exit 1
  fi
}

check 24 27 "$OLD_KEY_SHA256"
check 28 36 "$NEW_KEY_SHA256"
