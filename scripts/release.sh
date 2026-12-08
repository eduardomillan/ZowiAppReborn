#!/usr/bin/env bash
# Publica una versión de ZowiApp: sube la versión, compila el APK, crea el commit y la
# etiqueta, los empuja y crea la release en GitHub con el APK adjunto.

set -euo pipefail

TAG_PREFIX="v"
DRY_RUN=0
NO_PUSH=0
SKIP_TESTS=0
KEEP_CODE=0
ANY_BRANCH=0

usage() {
    cat <<'EOF'
Uso: scripts/release.sh <version> [opciones]

Publica una release de ZowiApp en GitHub.

  <version>   Tres números: version.major.minor (por ejemplo 1.9.6)

Opciones:
  -n, --dry-run        Muestra lo que haría y no cambia nada
      --no-push        Hace el commit y la etiqueta en local, sin empujar ni crear la release
      --skip-tests     No ejecuta los tests de zowi-core antes de compilar
      --keep-code      No sube el versionCode (por defecto sube 1 si cambia la versión)
      --prefix <p>     Prefijo de la etiqueta (por defecto "v"; usa "" para no poner ninguno)
      --any-branch     Permite publicar desde una rama distinta de master
  -h, --help           Muestra esta ayuda

Qué hace, en orden:
  1. Comprueba: formato de la versión, rama master, árbol limpio (solo se admite
     CHANGELOG.md modificado), que la etiqueta no exista, que haya una sección
     "## <version>" en CHANGELOG.md y que `gh` esté autenticado.
  2. Pone <version> en app/build.gradle y app/src/main/AndroidManifest.xml y sube el
     versionCode (la versión nunca puede bajar una vez publicada).
  3. Ejecuta los tests de zowi-core y compila el APK de debug.
  4. Hace el commit "Version <version>" y crea la etiqueta <prefijo><version>.
  5. Empuja el commit y la etiqueta, y crea la release "ZowiApp <version>" con el
     APK zowiapp-debug-<version>.apk y como notas la sección del CHANGELOG.

Antes de ejecutarlo, escribe en CHANGELOG.md la sección "## <version> - AAAA-MM-DD".
El APK es de debug (firma de depuración): sirve para probar, no para Google Play.

Ejemplos:
  scripts/release.sh 1.9.6 --dry-run
  scripts/release.sh 1.9.6
  scripts/release.sh 1.9.6 --no-push --skip-tests
EOF
}

die() { echo "Error: $*" >&2; exit 1; }
say() { echo "==> $*"; }
run() {
    if [ "$DRY_RUN" -eq 1 ]; then echo "[dry-run] $*"; else "$@"; fi
}

VERSION=""
while [ $# -gt 0 ]; do
    case "$1" in
        -h|--help) usage; exit 0 ;;
        -n|--dry-run) DRY_RUN=1 ;;
        --no-push) NO_PUSH=1 ;;
        --skip-tests) SKIP_TESTS=1 ;;
        --keep-code) KEEP_CODE=1 ;;
        --any-branch) ANY_BRANCH=1 ;;
        --prefix) [ $# -ge 2 ] || die "--prefix necesita un valor"; TAG_PREFIX="$2"; shift ;;
        -*) usage >&2; die "opción desconocida: $1" ;;
        *) [ -z "$VERSION" ] || die "solo se admite una versión"; VERSION="$1" ;;
    esac
    shift
done

[ -n "$VERSION" ] || { usage >&2; die "falta la versión"; }
[[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "la versión debe ser version.major.minor (por ejemplo 1.9.6), no '$VERSION'"

cd "$(dirname "$0")/.."
GRADLE="app/build.gradle"
MANIFEST="app/src/main/AndroidManifest.xml"
TAG="${TAG_PREFIX}${VERSION}"
APK_NAME="zowiapp-debug-${VERSION}.apk"

# --- Comprobaciones ---------------------------------------------------------
command -v gh >/dev/null || die "falta 'gh' (GitHub CLI)"
gh auth status >/dev/null 2>&1 || die "'gh' no está autenticado (gh auth login)"

BRANCH="$(git rev-parse --abbrev-ref HEAD)"
if [ "$BRANCH" != "master" ] && [ "$ANY_BRANCH" -eq 0 ]; then
    die "estás en '$BRANCH'; publica desde master (o usa --any-branch)"
fi

DIRTY="$(git status --porcelain | grep -v '^.. CHANGELOG.md$' || true)"
[ -z "$DIRTY" ] || die "hay cambios sin confirmar además de CHANGELOG.md:
$DIRTY"

if git rev-parse -q --verify "refs/tags/$TAG" >/dev/null; then die "la etiqueta $TAG ya existe"; fi
if git ls-remote --exit-code --tags origin "refs/tags/$TAG" >/dev/null 2>&1; then die "la etiqueta $TAG ya existe en origin"; fi

grep -q "^## ${VERSION}\b" CHANGELOG.md || die "CHANGELOG.md no tiene la sección '## ${VERSION} - fecha'"

CURRENT_NAME="$(sed -n 's/^ *versionName "\(.*\)"/\1/p' "$GRADLE")"
CURRENT_CODE="$(sed -n 's/^ *versionCode \([0-9]*\)/\1/p' "$GRADLE")"
[ -n "$CURRENT_NAME" ] && [ -n "$CURRENT_CODE" ] || die "no encuentro versionName/versionCode en $GRADLE"

if [ "$KEEP_CODE" -eq 1 ] || [ "$CURRENT_NAME" = "$VERSION" ]; then
    NEW_CODE="$CURRENT_CODE"
else
    NEW_CODE=$((CURRENT_CODE + 1))
fi

say "Versión: $CURRENT_NAME ($CURRENT_CODE) -> $VERSION ($NEW_CODE); etiqueta $TAG; rama $BRANCH"

# El núcleo C++ de ZowiDesktop es un submódulo: sin él no compila la biblioteca nativa.
run git submodule update --init native/ZowiDesktop

# --- Notas de la release ----------------------------------------------------
NOTES="$(mktemp)"
trap 'rm -f "$NOTES"' EXIT
awk -v v="$VERSION" '
    $0 ~ "^## " v "([^0-9.]|$)" { on=1; next }
    on && /^## / { exit }
    on { print }
' CHANGELOG.md | sed -e '/./,$!d' > "$NOTES"
[ -s "$NOTES" ] || die "la sección $VERSION del CHANGELOG está vacía"
printf '\nDebug-signed APK for testing (Android 5.0+). If the phone has a version signed with another key, uninstall it first.\n' >> "$NOTES"

# --- Versión ----------------------------------------------------------------
say "Actualizando versión en $GRADLE y $MANIFEST"
if [ "$DRY_RUN" -eq 0 ]; then
    sed -i "s/^\( *versionName \)\".*\"/\1\"${VERSION}\"/; s/^\( *versionCode \)[0-9]*/\1${NEW_CODE}/" "$GRADLE"
    sed -i "s/android:versionName=\"[^\"]*\"/android:versionName=\"${VERSION}\"/; s/android:versionCode=\"[0-9]*\"/android:versionCode=\"${NEW_CODE}\"/" "$MANIFEST"
else
    echo "[dry-run] versionName=$VERSION versionCode=$NEW_CODE"
fi

# --- Compilación ------------------------------------------------------------
if [ "$SKIP_TESTS" -eq 0 ]; then
    say "Tests de zowi-core"
    run ./gradlew :zowi-core:test -q --console=plain
fi
say "Compilando el APK de debug"
run ./gradlew :app:assembleDebug -q --console=plain
APK_SRC="app/build/outputs/apk/debug/app-debug.apk"
if [ "$DRY_RUN" -eq 0 ]; then
    [ -f "$APK_SRC" ] || die "no se generó $APK_SRC"
    APK_TMP="$(mktemp -d)/$APK_NAME"
    cp "$APK_SRC" "$APK_TMP"
else
    APK_TMP="/tmp/$APK_NAME"
fi

# --- Commit y etiqueta ------------------------------------------------------
say "Commit y etiqueta $TAG"
run git add "$GRADLE" "$MANIFEST" CHANGELOG.md
run git commit -m "Version ${VERSION}"
run git tag -a "$TAG" -m "ZowiApp ${VERSION}"

# --- Publicación ------------------------------------------------------------
if [ "$NO_PUSH" -eq 1 ]; then
    say "Sin empujar (--no-push). Para terminar a mano:"
    echo "  git push origin $BRANCH $TAG"
    echo "  gh release create $TAG $APK_TMP --title \"ZowiApp ${VERSION}\" --notes-file <notas>"
    exit 0
fi
say "Empujando"
run git push origin "$BRANCH"
run git push origin "$TAG"
say "Creando la release en GitHub"
run gh release create "$TAG" "$APK_TMP" --target "$BRANCH" --title "ZowiApp ${VERSION}" --notes-file "$NOTES"

say "Listo: ZowiApp ${VERSION} (${TAG})"
