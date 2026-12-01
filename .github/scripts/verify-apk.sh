#!/usr/bin/env bash
set -euo pipefail
apk="$1"
export EXPECTED_APPLICATION_ID="$2"
"$ANDROID_SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION/apksigner" verify --verbose --print-certs "$apk" > "$RUNNER_TEMP/mesh-signature.txt"
# Build Tools 37 uses "V2 Signer:"; older versions use "Signer #1".
signer="$(awk '/^(V[0-9.]+ Signer:|Signer #[0-9]+) certificate SHA-256 digest:/ {print tolower($NF)}' "$RUNNER_TEMP/mesh-signature.txt" | sort -u)"
if [[ "$signer" != "$RELEASE_CERT_SHA256" ]]; then
  echo "::error::Сертификат APK отличается от опубликованной версии MESHFOSS"
  exit 1
fi
apkanalyzer manifest print "$apk" > "$RUNNER_TEMP/mesh-manifest.xml"
python3 - "$RUNNER_TEMP/mesh-manifest.xml" <<'PYTHON'
import os
import sys
import xml.etree.ElementTree as ET

manifest = ET.parse(sys.argv[1]).getroot()
android = "{http://schemas.android.com/apk/res/android}"
if manifest.get("package") != os.environ["EXPECTED_APPLICATION_ID"]:
    sys.exit("Unexpected release application ID")
if (manifest.get(android + "versionName"), manifest.get(android + "versionCode")) != (
    os.environ["VERSION_NAME"], os.environ["VERSION_CODE"]
):
    sys.exit("Unexpected release version")
app = manifest.find("application")
if app is None:
    sys.exit("Missing application in release manifest")
for flag in ("debuggable", "testOnly"):
    if app.get(android + flag, "false").lower() != "false":
        sys.exit(f"Release APK enables android:{flag}")
PYTHON
