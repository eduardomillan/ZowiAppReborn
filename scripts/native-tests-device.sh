#!/usr/bin/env bash
# Compila los tests del núcleo C++ de ZowiDesktop con el NDK y los ejecuta en el móvil o la tableta
# conectados por adb. Sirve para comprobar C++20 y std::filesystem en el Android real.

set -euo pipefail

usage() {
    cat <<'EOT'
Uso: scripts/native-tests-device.sh [-s SERIE] [--api N]

Compila los 26 tests de src/core (submódulo native/ZowiDesktop) para la ABI del dispositivo,
los copia a /data/local/tmp/zowi_tests y los ejecuta uno a uno.

  -s SERIE   Número de serie de adb (si hay más de un dispositivo)
  --api N    Nivel de API mínimo con el que compilar (por defecto 23, el minSdk de la app)

Variables: ANDROID_NDK (por defecto, el más reciente de <sdk>/ndk), ANDROID_SDK_ROOT.
EOT
}

SERIAL=""; API=23
while [ $# -gt 0 ]; do
    case "$1" in
        -h|--help) usage; exit 0 ;;
        -s) SERIAL="$2"; shift ;;
        --api) API="$2"; shift ;;
        *) usage >&2; exit 1 ;;
    esac
    shift
done

cd "$(dirname "$0")/.."
ADB=(adb); [ -n "$SERIAL" ] && ADB=(adb -s "$SERIAL")

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$(sed -n 's/^sdk.dir=//p' local.properties 2>/dev/null || true)}}"
SDK="${SDK:-$HOME/Android}"
NDK="${ANDROID_NDK:-$(ls -d "$SDK"/ndk/* 2>/dev/null | sort -V | tail -1)}"
[ -d "$NDK" ] || { echo "Error: no encuentro el NDK (instálalo con sdkmanager 'ndk;29.0.14206865')" >&2; exit 1; }
CMAKE="$(ls -d "$SDK"/cmake/*/bin/cmake 2>/dev/null | sort -V | tail -1 || true)"; CMAKE="${CMAKE:-cmake}"
NINJA="$(dirname "$CMAKE")/ninja"; [ -x "$NINJA" ] || NINJA="$(command -v ninja || true)"

ABI="$("${ADB[@]}" shell getprop ro.product.cpu.abi | tr -d '\r')"
[ -n "$ABI" ] || { echo "Error: no hay dispositivo conectado por adb" >&2; exit 1; }
echo "==> Dispositivo: $ABI, Android $("${ADB[@]}" shell getprop ro.build.version.release | tr -d '\r'); NDK: $NDK; API $API"

git submodule update --init native/ZowiDesktop
OUT="build/native-$ABI"
"$CMAKE" -S native -B "$OUT" ${NINJA:+-G Ninja -DCMAKE_MAKE_PROGRAM="$NINJA"} \
    -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" -DANDROID_ABI="$ABI" \
    -DANDROID_PLATFORM="android-$API" -DANDROID_STL=c++_static -DCMAKE_BUILD_TYPE=Release \
    -DZOWI_NATIVE_TESTS=ON -DZOWI_NATIVE_JNI=OFF >/dev/null
"$CMAKE" --build "$OUT" -j"$(nproc)" >/dev/null

DIR=/data/local/tmp/zowi_tests
"${ADB[@]}" shell "rm -rf $DIR; mkdir -p $DIR/tmp"
for t in "$OUT"/core_tests/test_*; do "${ADB[@]}" push "$t" "$DIR/" >/dev/null; done
"${ADB[@]}" shell "chmod 755 $DIR/test_*"

pass=0; fail=0; failed=()
for t in $("${ADB[@]}" shell "cd $DIR && ls test_*" | tr -d '\r'); do
    code="$("${ADB[@]}" shell "mkdir -p $DIR/w_$t && cd $DIR/w_$t && TMPDIR=$DIR/tmp HOME=$DIR/w_$t ../$t >/dev/null 2>&1; echo \$?" | tr -d '\r')"
    if [ "$code" = "0" ]; then pass=$((pass+1)); else fail=$((fail+1)); failed+=("$t($code)"); fi
done
echo "==> Correctos: $pass; fallidos: $fail ${failed[*]:-}"
[ "$fail" -eq 0 ]
