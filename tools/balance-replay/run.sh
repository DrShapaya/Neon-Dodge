#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
: "${ANDROID_HOME:?`ANDROID_HOME` must point to a local Android SDK}"
tools_dir="tools/balance-replay"
: "${ANDROID_PLATFORM:=android-36}"
: "${ANDROID_BUILD_TOOLS:=36.1.0}"
jar="$ANDROID_HOME/platforms/$ANDROID_PLATFORM/android.jar"
aapt="$ANDROID_HOME/build-tools/$ANDROID_BUILD_TOOLS/aapt2"
if [[ ! -f "$jar" || ! -x "$aapt" ]]; then
  echo "Missing SDK platform $ANDROID_PLATFORM or Build Tools $ANDROID_BUILD_TOOLS" >&2
  exit 1
fi
temp_dir="$(mktemp -d)"
trap 'rm -rf "$temp_dir"' EXIT
mkdir -p "$temp_dir/gen" "$temp_dir/prod" "$temp_dir/mocks"
sed 's/<manifest /<manifest package="com.isaev.neondodge" /' app/src/main/AndroidManifest.xml >"$temp_dir/AndroidManifest.xml"
"$aapt" compile --dir app/src/main/res -o "$temp_dir/resources.zip"
"$aapt" link -I "$jar" --manifest "$temp_dir/AndroidManifest.xml" --java "$temp_dir/gen" \
  --min-sdk-version 26 --target-sdk-version 36 "$temp_dir/resources.zip" -o "$temp_dir/resources.apk"
find app/src/main/java "$temp_dir/gen" -name '*.java' ! -name MainActivity.java >"$temp_dir/sources"
javac --release 17 -cp "$jar" -d "$temp_dir/prod" @"$temp_dir/sources" "$tools_dir/src/MainActivity.java"
find "$tools_dir/stubs" -name '*.java' >"$temp_dir/stubs"
javac --release 17 -cp "$temp_dir/prod:$jar" -d "$temp_dir/mocks" @"$temp_dir/stubs" "$tools_dir/src/BalanceReplay.java"
exec_path="$temp_dir/mocks:$temp_dir/prod:$jar"
java -Xmx512m -cp "$exec_path" com.isaev.neondodge.BalanceReplay "$@"
