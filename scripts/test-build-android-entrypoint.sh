#!/usr/bin/env bash
# Tests Rust crate cwd + 3 ABI outputs + Gradle invocation with stubbed tools.
# Does not require Android SDK, Cargo or Gradle. It does NOT build an APK.
set -euo pipefail
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/project/scripts" "$TMP/project/rust-core" "$TMP/project/android" \
  "$TMP/sdk/platforms/android-37.0" "$TMP/ndk/toolchains/llvm" "$TMP/bin"
cp "$PROJECT_ROOT/scripts/build-android.sh" "$TMP/project/scripts/"
printf '[package]\nname = "test_fixture"\n' > "$TMP/project/rust-core/Cargo.toml"
printf '#!/bin/sh\n' > "$TMP/project/android/gradlew"
: > "$TMP/sdk/platforms/android-37.0/android.jar"
cat > "$TMP/bin/cargo" <<'STUB'
#!/usr/bin/env bash
set -euo pipefail
[[ "$1" == "ndk" ]] || { echo 'unexpected cargo invocation' >&2; exit 1; }
[[ -f Cargo.toml && "$(basename "$PWD")" == 'rust-core' ]] || {
  echo 'cargo ndk must run inside rust-core' >&2; exit 1;
}
printf 'cargo cwd=%s\n' "$PWD" >> "$CAPTURE_LOG"
shift
OUT=''
while (( $# )); do
  if [[ "$1" == '-o' ]]; then OUT="$2"; shift 2; else shift; fi
done
[[ -n "$OUT" ]] || { echo 'missing -o' >&2; exit 1; }
for abi in arm64-v8a armeabi-v7a x86_64; do
  mkdir -p "$OUT/$abi"
  printf 'mock .so' > "$OUT/$abi/libhypercalendar.so"
done
STUB
cat > "$TMP/bin/cargo-ndk" <<'STUB'
#!/bin/sh
exit 0
STUB
cat > "$TMP/bin/rustup" <<'STUB'
#!/bin/sh
exit 0
STUB
cat > "$TMP/bin/sh" <<'STUB'
#!/usr/bin/env bash
set -euo pipefail
[[ "$1" == './gradlew' && "$2" == ':app:assembleDebug' ]] || exit 1
printf 'gradle %s\n' "$2" >> "$CAPTURE_LOG"
STUB
chmod +x "$TMP/bin/"*
export CAPTURE_LOG="$TMP/calls.txt"
export ANDROID_HOME="$TMP/sdk" ANDROID_NDK_HOME="$TMP/ndk"
export PATH="$TMP/bin:$PATH"
bash "$TMP/project/scripts/build-android.sh" debug > "$TMP/output.txt"
grep -q 'cargo cwd=.*/rust-core' "$CAPTURE_LOG"
grep -q 'gradle :app:assembleDebug' "$CAPTURE_LOG"
for abi in arm64-v8a armeabi-v7a x86_64; do
  test -s "$TMP/project/android/app/src/main/jniLibs/$abi/libhypercalendar.so"
done
printf '%s\n' 'PASS: cargo-ndk runs from rust-core, all ABI libraries are checked, Gradle debug invoked.'
