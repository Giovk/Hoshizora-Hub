#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"; PROJECT_DIR="$PWD"; SDK="$PROJECT_DIR/../android-sdk"; BT="$SDK/build-tools/34.0.0"; AJ="$SDK/platforms/android-34/android.jar"
export JAVA_HOME="$PROJECT_DIR/../jdk17"; export PATH="$JAVA_HOME/bin:$PATH"
OUT_ARG="${1:-}"
KEYSTORE="$PROJECT_DIR/../checklist-arcani/checklist-arcani.keystore"; PASS_FILE="$PROJECT_DIR/../checklist-arcani/keystore-password.txt"; ALIAS="checklist-arcani"
if [ ! -f "$KEYSTORE" ]; then
  if [ ! -f "$PASS_FILE" ]; then openssl rand -base64 24 > "$PASS_FILE"; chmod 600 "$PASS_FILE"; fi
  keytool -genkeypair -keystore "$KEYSTORE" -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Giovk, O=Hoshizora, C=IT" -storepass "$(cat "$PASS_FILE")" -keypass "$(cat "$PASS_FILE")"
  chmod 600 "$KEYSTORE"
fi
# Aggiornabile: ogni APK compilata usa un versionCode piu alto della precedente (stesso package e stessa firma).
VERSION_CODE_FILE="$PROJECT_DIR/version-code.txt"
if [ ! -f "$VERSION_CODE_FILE" ]; then echo 10 > "$VERSION_CODE_FILE"; fi
VERSION_CODE="$(tr -dc '0-9' < "$VERSION_CODE_FILE")"
if [ -z "$VERSION_CODE" ]; then echo "version-code.txt non valido" >&2; exit 1; fi
# Versioni branch c crescenti: 1.0.0-c, 1.0.1-c, 1.0.2-c, ... a ogni APK compilata.
VERSION_NAME_FILE="$PROJECT_DIR/version-name.txt"
if [ ! -f "$VERSION_NAME_FILE" ]; then echo "1.0.0-c" > "$VERSION_NAME_FILE"; fi
VERSION_NAME="$(tr -d ' \n\r' < "$VERSION_NAME_FILE")"
if [[ "$VERSION_NAME" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)-c$ ]]; then
  NEXT_VERSION_NAME="${BASH_REMATCH[1]}.${BASH_REMATCH[2]}.$((BASH_REMATCH[3]+1))-c"
else
  echo "version-name.txt non valido: $VERSION_NAME" >&2; exit 1
fi
OUT_APK="${OUT_ARG:-$HOME/workspace/your_files/hoshizora-hub-branch-c/Hoshizora v$VERSION_NAME.apk}"
sed -i "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VERSION_CODE\"/; s/android:versionName=\"[^\"]*\"/android:versionName=\"$VERSION_NAME\"/" AndroidManifest.xml
rm -rf build; mkdir -p build/classes build/dex build/gen
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk -I "$AJ" --manifest AndroidManifest.xml --min-sdk-version 24 --target-sdk-version 34 --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" -A assets --java build/gen build/res.zip
find src build/gen -name '*.java' > build/sources.txt
javac -source 8 -target 8 -encoding UTF-8 -bootclasspath "$AJ" -d build/classes @build/sources.txt
"$BT/d8" --release --min-api 24 --lib "$AJ" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
mkdir -p "$(dirname "$OUT_APK")"
KS_PASS="$(cat "$PASS_FILE")" "$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$ALIAS" --ks-pass env:KS_PASS --key-pass env:KS_PASS --v4-signing-enabled false --out "$OUT_APK" build/aligned.apk
if [ "${KEEP_VERSION:-0}" != "1" ]; then
  echo $((VERSION_CODE+1)) > "$VERSION_CODE_FILE"
  echo "$NEXT_VERSION_NAME" > "$VERSION_NAME_FILE"
fi
echo "APK creato: $OUT_APK (v$VERSION_NAME, versionCode $VERSION_CODE; prossima v$NEXT_VERSION_NAME, versionCode $((VERSION_CODE+1)))"; ls -lh "$OUT_APK"
