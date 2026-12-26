#!/usr/bin/env bash
# 从 Android Release 构建和 iOS 未签名设备包生成 GitHub Release 附件。
# 在项目根目录执行 bash tools/package-release.sh [--version 2.0]。
set -euo pipefail

cd "$(dirname "$0")/.."
ROOT="$PWD"
VER="2.0"
if [[ "${1:-}" == "--version" && -n "${2:-}" ]]; then
  VER="$2"
fi

[[ "$VER" =~ ^[0-9]+(\.[0-9]+)+$ ]] || { echo "无效版本号：$VER" >&2; exit 1; }
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
BUILD_TOOLS="$SDK/build-tools/37.0.0"
APK_SRC="app/build/outputs/apk/release/app-release.apk"
IPA_SRC="dist/BeanBook-${VER}-unsigned.ipa"
DIST="$ROOT/dist"
OUT="$DIST/YIBEI-$VER"

fail() { echo "❌ $*" >&2; exit 1; }
ok()   { echo "✅ $*"; }

echo "==> 忆杯手记发行打包 v${VER}"
echo "    仓库: $ROOT"
[ -f "$IPA_SRC" ] || fail "缺少 iOS IPA: $IPA_SRC（先跑 ios/scripts/build-device-unsigned.sh 与 package-ipa.sh）"
[ -f "$APK_SRC" ] || fail "缺少 Android APK: $APK_SRC（先跑 ./gradlew :app:assembleRelease）"

# ---------- 1. Android APK：版本/签名校验 + 复制 ----------
if [ -x "$BUILD_TOOLS/aapt2" ]; then
  BADGING="$("$BUILD_TOOLS/aapt2" dump badging "$APK_SRC" 2>/dev/null | head -1 || true)"
  echo "    APK badging: $BADGING"
  [[ "$BADGING" == *"versionName='${VER}'"* ]] || fail "APK versionName 不是 ${VER}: $BADGING"
else
  echo "⚠️  未找到 aapt2（$BUILD_TOOLS），跳过 versionName 校验"
fi
if [ -x "$BUILD_TOOLS/apksigner" ]; then
  "$BUILD_TOOLS/apksigner" verify --print-certs "$APK_SRC" >/dev/null 2>&1 \
    || fail "APK 签名校验失败（apksigner verify）"
  ok "APK 签名校验通过"
fi

# Validate the unmodified device archive before copying either installer.
IPA_INFO="$(mktemp)"
trap 'rm -f "$IPA_INFO"' EXIT
unzip -p "$IPA_SRC" Payload/BeanBook.app/Info.plist > "$IPA_INFO" || fail "无法读取 IPA 信息"
IPA_VER="$(plutil -extract CFBundleShortVersionString raw -o - "$IPA_INFO")"
[ "$IPA_VER" = "$VER" ] || fail "IPA 版本与发布版本不匹配"

cp -f "$APK_SRC" "$OUT.apk"
cp -f "$IPA_SRC" "$OUT.ipa"
bash tools/package-github.sh "$OUT-source.zip"
(
  cd "$DIST"
  files=("YIBEI-$VER.apk" "YIBEI-$VER.ipa" "YIBEI-$VER-source.zip")
  if command -v shasum >/dev/null 2>&1; then
    shasum -a 256 "${files[@]}" > SHA256SUMS.txt
  else
    sha256sum "${files[@]}" > SHA256SUMS.txt
  fi
)
ok "发布文件已生成：$DIST"
