#!/usr/bin/env bash
# 出包 + 核验版本号：带超时与自动重试
set -uo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
if [ -d "$ROOT/../.build/jdk" ]; then
  export JAVA_HOME="$ROOT/../.build/jdk"
fi
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$ROOT/../.build/sdk}}"
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
BT="${BUILD_TOOLS_DIR:-$SDK/build-tools/37.0.0}"
KS="${KEYSTORE_PATH:-$ROOT/../.build/gamemale.keystore}"
KEY_ALIAS="${KEY_ALIAS:-gamemale}"
OUT="${OUT_DIR:-$ROOT/../}"
GRADLE="$ROOT/gradlew"
TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-900}"
MAX_ATTEMPTS="${MAX_ATTEMPTS:-3}"

if [ -z "${KEYSTORE_PASSWORD:-}" ]; then
  echo "!! 未设置 KEYSTORE_PASSWORD（签名口令请通过环境变量提供）"
  exit 1
fi
export KEY_PASSWORD="${KEY_PASSWORD:-$KEYSTORE_PASSWORD}"

VC=$(grep -oP 'versionCode\s*=\s*\K[0-9]+' app/build.gradle.kts | head -1)
VN=$(grep -oP 'versionName\s*=\s*"\K[^"]+' app/build.gradle.kts | head -1)
echo "==> target: name=$VN code=$VC"

attempt=1
while [ "$attempt" -le "$MAX_ATTEMPTS" ]; do
  echo "==> assemble attempt $attempt/$MAX_ATTEMPTS"
  timeout "$TIMEOUT_SECONDS" "$GRADLE" :app:assembleRelease --console=plain
  rc=$?
  APK="$ROOT/app/build/outputs/apk/release/app-release-unsigned.apk"
  if [ $rc -eq 0 ] && [ -f "$APK" ]; then
    BADGE=$("$BT/aapt2" dump badging "$APK" 2>/dev/null | head -1)
    if echo "$BADGE" | grep -q "versionCode='$VC'" && echo "$BADGE" | grep -q "versionName='$VN'"; then
      echo "==> gradle ok and version matches"
      break
    else
      echo "!! 编译产物版本不符：$BADGE"
    fi
  else
    echo "!! 编译失败 rc=$rc (可能超时或环境繁忙)"
  fi
  attempt=$((attempt+1))
  sleep 10
done

if [ "$attempt" -gt "$MAX_ATTEMPTS" ]; then
  echo "!! 多次重试仍失败，放弃出包"
  exit 1
fi

ZIP="$ROOT/app/build/outputs/apk/release/app-release-unsigned.apk"
TMP="/tmp/gamemale-unsigned-$VC.apk"
FINAL="$OUT/Gamemale-$VN.apk"
mkdir -p "$OUT"

"$BT/zipalign" -f -p 4 "$ZIP" "$TMP" || exit 1
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$KEY_ALIAS" \
  --ks-pass env:KEYSTORE_PASSWORD --key-pass env:KEY_PASSWORD \
  --v1-signing-enabled true --v2-signing-enabled true --out "$FINAL" "$TMP" || exit 1

BADGE=$("$BT/aapt2" dump badging "$FINAL" | head -1)
if ! echo "$BADGE" | grep -q "versionCode='$VC'" || ! echo "$BADGE" | grep -q "versionName='$VN'"; then
  echo "!! 签名产物版本核验失败：$BADGE"
  exit 1
fi
echo "==> OK: $FINAL"
echo "==> $BADGE"
