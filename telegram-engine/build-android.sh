#!/usr/bin/env bash
set -euo pipefail

# Cross-compiles the Tygram gotd/td MTProto engine into libtygram_gotd.so
# for arm64-v8a, armeabi-v7a, and x86_64 using Android NDK r26+.
#
# Prerequisites:
#   - Go 1.23+
#   - ANDROID_NDK_HOME pointing to Android NDK (r26+ recommended)
#   - Run `go mod tidy` inside telegram-engine/ on a machine with Go access

if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
  echo "ERROR: ANDROID_NDK_HOME is not set." >&2
  exit 1
fi

HOST_TAG="$(uname -s | tr '[:upper:]' '[:lower:]')-$(uname -m)"
TOOLCHAIN="${ANDROID_NDK_HOME}/toolchains/llvm/prebuilt/${HOST_TAG}/bin"
API_LEVEL="${ANDROID_API_LEVEL:-24}"
OUT_BASE="../app/src/main/jniLibs"

build_abi() {
  local ABI="$1"
  local GOARCH="$2"
  local GOARM="${3:-}"
  local CC_PREFIX="$4"

  echo "==> Building ${ABI} (GOARCH=${GOARCH})"
  mkdir -p "${OUT_BASE}/${ABI}"

  local CC="${TOOLCHAIN}/${CC_PREFIX}${API_LEVEL}-clang"
  if [[ ! -x "${CC}" ]]; then
    echo "ERROR: Compiler not found at ${CC}" >&2
    exit 1
  fi

  local SO_PATH="${OUT_BASE}/${ABI}/libtygram_gotd.so"
  local H_PATH="${OUT_BASE}/${ABI}/libtygram_gotd.h"

  GOOS=android \
  GOARCH="${GOARCH}" \
  GOARM="${GOARM}" \
  CGO_ENABLED=1 \
  CC="${CC}" \
  go build \
    -trimpath \
    -ldflags="-s -w" \
    -buildmode=c-shared \
    -o "${SO_PATH}" \
    ./cmd/jni

  # Keep only .so libraries inside jniLibs/
  rm -f "${H_PATH}"
  ls -lh "${SO_PATH}"
}

build_abi "arm64-v8a"   "arm64" ""  "aarch64-linux-android"
build_abi "armeabi-v7a" "arm"   "7" "armv7a-linux-androideabi"
build_abi "x86_64"      "amd64" ""  "x86_64-linux-android"

echo "Done. Native libraries installed to ${OUT_BASE}/"
