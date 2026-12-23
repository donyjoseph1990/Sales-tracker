#!/usr/bin/env bash
set -euo pipefail

MODE="${1:-release}"
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
API_LEVEL="36"
BUILD_TOOLS_VER="${BUILD_TOOLS_VER:-36.0.0}"

VER_CODE="${VER_CODE:-1}"
VER_NAME="${VER_NAME:-1.0.0}"

ANDROID_JAR="$SDK_ROOT/platforms/android-$API_LEVEL/android.jar"
BT_DIR="$SDK_ROOT/build-tools/$BUILD_TOOLS_VER"
AAPT2="$BT_DIR/aapt2"
D8="$BT_DIR/d8"
ZIPALIGN="$BT_DIR/zipalign"
APKSIGNER="$BT_DIR/apksigner"

for tool in "$ANDROID_JAR" "$AAPT2" "$D8" "$ZIPALIGN" "$APKSIGNER"; do
  if [ ! -e "$tool" ]; then
    echo "ERROR: Missing $tool"
    exit 1
  fi
done

BUILD_DIR="build_cli"
OUT_DIR="dist"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled_res" "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$OUT_DIR"

echo "[1/6] Compiling resources with aapt2..."
"$AAPT2" compile --dir app/src/main/res -o "$BUILD_DIR/compiled_res.zip"

echo "[2/6] Linking resources & manifest..."
"$AAPT2" link \
  -o "$BUILD_DIR/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --java "$BUILD_DIR/gen" \
  --min-sdk-version 26 \
  --target-sdk-version "$API_LEVEL" \
  --version-code "$VER_CODE" \
  --version-name "$VER_NAME" \
  --auto-add-overlay \
  "$BUILD_DIR/compiled_res.zip"

echo "[3/6] Compiling pure Java sources (Java 17 -> API 36)..."
find app/src/main/java "$BUILD_DIR/gen" -name "*.java" > "$BUILD_DIR/sources.txt"
javac -source 17 -target 17 -encoding UTF-8 -cp "$ANDROID_JAR" -d "$BUILD_DIR/classes" @"$BUILD_DIR/sources.txt"

echo "[4/6] Converting bytecode to DEX with d8..."
mapfile -d '' CLASS_FILES < <(find "$BUILD_DIR/classes" -name "*.class" -print0)
if [ "${#CLASS_FILES[@]}" -eq 0 ]; then
  echo "ERROR: No .class files compiled"
  exit 1
fi
"$D8" --release --min-api 26 --lib "$ANDROID_JAR" --output "$BUILD_DIR/dex" "${CLASS_FILES[@]}"

echo "[5/6] Packaging classes.dex & zipalign..."
(cd "$BUILD_DIR/dex" && zip -q -u "../unsigned.apk" classes*.dex)
"$ZIPALIGN" -f -p 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

KEYSTORE="${KEYSTORE_PATH:-keystore/sales-tracker-release.jks}"
KEY_ALIAS="${KEY_ALIAS:-salestracker}"
KEY_PASS="${KEYSTORE_PASS:-salestracker2026}"

if [ "$MODE" = "debug" ]; then
  mkdir -p keystore
  KEYSTORE="keystore/debug.jks"
  KEY_ALIAS="androiddebugkey"
  KEY_PASS="android"
  if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -v -keystore "$KEYSTORE" -storepass "$KEY_PASS" -keypass "$KEY_PASS" \
      -alias "$KEY_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
      -dname "CN=Sales Tracker Debug,O=SalesTracker,C=IN" >/dev/null 2>&1
  fi
  OUT_APK="$OUT_DIR/Sales-Tracker-debug.apk"
else
  if [ ! -f "$KEYSTORE" ]; then
    mkdir -p "$(dirname "$KEYSTORE")"
    keytool -genkeypair -v -keystore "$KEYSTORE" -storepass "$KEY_PASS" -keypass "$KEY_PASS" \
      -alias "$KEY_ALIAS" -keyalg RSA -keysize 4096 -validity 10950 \
      -dname "CN=Sales Tracker,O=SalesTracker,C=IN"
  fi
  OUT_APK="$OUT_DIR/Sales-Tracker-release.apk"
fi

echo "[6/6] Signing & verifying APK..."
"$APKSIGNER" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEY_PASS" \
  --key-pass "pass:$KEY_PASS" \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "$OUT_APK" \
  "$BUILD_DIR/aligned.apk"

"$APKSIGNER" verify --verbose "$OUT_APK"
echo "SUCCESS! Built APK: $OUT_APK (versionCode=$VER_CODE, versionName=$VER_NAME)"
