#!/usr/bin/env bash
# Usage: bash scripts/build-android.sh debug|release
# Invoke using bash so repository uploads need not preserve executable mode.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VARIANT="${1:-debug}"
if [[ "$VARIANT" != "debug" && "$VARIANT" != "release" ]]; then
  echo 'Usage: scripts/build-android.sh [debug|release]' >&2; exit 2
fi
if [[ -z "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}" ]]; then
  echo 'ANDROID_HOME or ANDROID_SDK_ROOT is required (Android SDK API 37).' >&2; exit 2
fi
command -v cargo >/dev/null || { echo 'Install Rust stable via rustup.' >&2; exit 2; }
command -v cargo-ndk >/dev/null || { echo 'Install cargo-ndk: cargo install cargo-ndk --locked' >&2; exit 2; }
export ANDROID_HOME="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
if [[ ! -f "$ANDROID_HOME/platforms/android-37.0/android.jar" ]]; then
  echo 'Missing Android 17 platform: install with sdkmanager --channel=3 "platforms;android-37.0"' >&2
  exit 2
fi
if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
  for candidate in "$ANDROID_HOME"/ndk/*; do
    if [[ -d "$candidate/toolchains/llvm" ]]; then export ANDROID_NDK_HOME="$candidate"; fi
  done
fi
if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then echo 'NDK is missing (SDK Manager > NDK side by side).' >&2; exit 2; fi
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
RUST_CRATE="$ROOT/rust-core"
JNI_LIBS="$ROOT/android/app/src/main/jniLibs"
if [[ ! -f "$RUST_CRATE/Cargo.toml" ]]; then
  echo "Missing Rust manifest: $RUST_CRATE/Cargo.toml" >&2; exit 2
fi
mkdir -p "$JNI_LIBS"
# Rust linked with the Android NDK linker must support 16 KiB ELF pages.
# These arguments are restricted to Android Rust targets (not host cargo tests).
export CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS="${CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS:-} -C link-arg=-Wl,-z,max-page-size=16384 -C link-arg=-Wl,-soname,libhypercalendar.so"
export CARGO_TARGET_X86_64_LINUX_ANDROID_RUSTFLAGS="${CARGO_TARGET_X86_64_LINUX_ANDROID_RUSTFLAGS:-} -C link-arg=-Wl,-z,max-page-size=16384 -C link-arg=-Wl,-soname,libhypercalendar.so"
export CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_RUSTFLAGS="${CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_RUSTFLAGS:-} -C link-arg=-Wl,-soname,libhypercalendar.so"
# cargo-ndk first calls `cargo metadata` from the CURRENT directory.
# Passing --manifest-path through to `cargo build` is insufficient for metadata.
(
  cd "$RUST_CRATE"
  cargo ndk -t arm64-v8a -t armeabi-v7a -t x86_64 \
    -o "$JNI_LIBS" build --release
)
# A missing native library would otherwise produce an obscure CMake/linker error.
for abi in arm64-v8a armeabi-v7a x86_64; do
  so="$JNI_LIBS/$abi/libhypercalendar.so"
  if [[ ! -s "$so" ]]; then
    echo "Rust build did not produce $so" >&2; exit 1
  fi
done
if [[ "$VARIANT" == "debug" ]]; then
  (cd "$ROOT/android" && sh ./gradlew :app:assembleDebug)
  echo "APK: $ROOT/android/app/build/outputs/apk/debug/app-debug.apk"
else
  (cd "$ROOT/android" && sh ./gradlew :app:assembleRelease)
  echo "Unsigned APK: $ROOT/android/app/build/outputs/apk/release/app-release-unsigned.apk"
  echo 'Release MUST be signed with your own private production keystore before distribution.'
fi
