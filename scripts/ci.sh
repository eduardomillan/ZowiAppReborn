#!/usr/bin/env bash
# Comprobaciones de integración de ZowiAppReborn, sin emulador ni dispositivo.
# Es lo mismo que ejecuta el flujo manual de GitHub Actions (.github/workflows/ci.yml),
# así que lo que pasa aquí pasa allí.

set -euo pipefail

usage() {
    cat <<'EOT'
Uso: scripts/ci.sh [opciones]

Ejecuta, en orden:
  1. Tests de la lógica en Kotlin (zowi-core y zowi-cli).
  2. Tests del núcleo C++ de ZowiDesktop en este equipo (cmake + ctest sobre el submódulo).
  3. Compilación del APK de debug (incluye compilar la biblioteca JNI con el NDK).

Opciones:
      --skip-kotlin   No ejecuta el paso 1
      --skip-native   No ejecuta el paso 2
      --skip-apk      No ejecuta el paso 3 (no hace falta el NDK)
  -h, --help          Muestra esta ayuda

Hace falta: JDK 17, cmake y un compilador de C++20 (paso 2), y el SDK de Android con el NDK
y CMake 3.22.1 (paso 3; ver docs/project/SCRIPTS.md). El submódulo se inicializa solo.
Las pruebas en un dispositivo real están en scripts/native-tests-device.sh.
EOT
}

SKIP_KOTLIN=0; SKIP_NATIVE=0; SKIP_APK=0
while [ $# -gt 0 ]; do
    case "$1" in
        -h|--help) usage; exit 0 ;;
        --skip-kotlin) SKIP_KOTLIN=1 ;;
        --skip-native) SKIP_NATIVE=1 ;;
        --skip-apk) SKIP_APK=1 ;;
        *) usage >&2; echo "Error: opción desconocida: $1" >&2; exit 1 ;;
    esac
    shift
done

cd "$(dirname "$0")/.."
say() { echo; echo "==> $*"; }

# En CI no existe la ruta de JDK de gradle.properties: se usa la del entorno.
GRADLE=(./gradlew --console=plain -q)
if [ -n "${CI:-}" ] && [ -n "${JAVA_HOME:-}" ]; then
    GRADLE+=("-Dorg.gradle.java.home=$JAVA_HOME")
fi

say "Submódulo ZowiDesktop"
git submodule update --init --recursive native/ZowiDesktop

if [ "$SKIP_KOTLIN" -eq 0 ]; then
    say "1/3 Tests de zowi-core y zowi-cli"
    "${GRADLE[@]}" :zowi-core:test :zowi-cli:test
fi

if [ "$SKIP_NATIVE" -eq 0 ]; then
    say "2/3 Tests del núcleo C++ (en este equipo)"
    command -v cmake >/dev/null || { echo "Error: falta cmake" >&2; exit 1; }
    cmake -S native -B build/native-host -DZOWI_NATIVE_TESTS=ON -DZOWI_NATIVE_JNI=OFF -DCMAKE_BUILD_TYPE=Release >/dev/null
    cmake --build build/native-host -j"$(nproc)"
    ctest --test-dir build/native-host --output-on-failure
fi

if [ "$SKIP_APK" -eq 0 ]; then
    say "3/3 APK de debug (con la biblioteca JNI)"
    "${GRADLE[@]}" :app:assembleDebug
    ls -la app/build/outputs/apk/debug/app-debug.apk
fi

say "Todo correcto"
