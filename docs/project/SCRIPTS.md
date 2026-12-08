# Scripts

Scripts de apoyo del proyecto. Todos son `bash` y se ejecutan desde la raíz del repositorio.

| Script | Dónde | Para qué |
|---|---|---|
| [`run_emulator.sh`](#run_emulatorsh) | raíz | Arranca un emulador con español, horizontal y densidad compacta |
| [`run_app.sh`](#run_appsh) | raíz | Compila, instala y lanza la app en un móvil o emulador |
| [`scripts/release.sh`](#scriptsreleasesh) | `scripts/` | Publica una versión: sube la versión, compila el APK, crea commit y etiqueta, y la release en GitHub |
| [`scripts/ci.sh`](#scriptscish) | `scripts/` | Comprobaciones sin emulador: tests Kotlin, tests del núcleo C++ y APK de debug |
| [`scripts/native-tests-device.sh`](#scriptsnative-tests-devicesh) | `scripts/` | Compila los tests del núcleo C++ con el NDK y los ejecuta en un móvil por adb |
| [`scripts/pair_zowi.sh`](#scriptspair_zowish) | `scripts/` | Empareja un Zowi por Bluetooth en Linux (para el CLI) |

Los dos `run_*` están en la raíz a propósito: se usan constantemente y así se escriben cortos
(`./run_app.sh`). Los demás van en `scripts/`.

## `run_emulator.sh`

Arranca un emulador de Android listo para probar la app: idioma español, pantalla horizontal,
densidad 350 y escala de fuente 1.0 (la escala de fuente no es un recurso de la app, por eso se
fija aquí en tiempo de ejecución).

```
./run_emulator.sh [NOMBRE_AVD]
```

- Sin argumento usa el primer AVD que encuentre. Si no hay ninguno, avisa y termina.
- Si ya hay un emulador en marcha, no lanza otro: solo aplica los ajustes.
- Sin entorno gráfico (`DISPLAY` o `WAYLAND_DISPLAY` vacíos) arranca sin ventana (`-no-window`).
- Espera a que el sistema termine de arrancar antes de aplicar los ajustes.

Variables de entorno (todas opcionales):

| Variable | Por defecto | Efecto |
|---|---|---|
| `EMULATOR_LOCALE` | `es-ES` | Idioma y país del emulador |
| `EMULATOR_SKIN` | `1920x1080` | Tamaño de la ventana |
| `EMULATOR_SCALE` | `0.9` | Escala de la ventana |
| `EMULATOR_ROTATION` | `1` | Rotación fijada (1 = horizontal) |
| `EMULATOR_DENSITY` | `350` | Densidad de píxeles (`wm density`) |
| `EMULATOR_FONT_SCALE` | `1.0` | Escala de fuente |
| `EMULATOR_LOG_FILE` | `/tmp/zowi-emulator.log` | Dónde se guarda la salida del emulador |

Encuentra el SDK de Android con `ANDROID_SDK_ROOT`, `ANDROID_HOME`, `sdk.dir` de
`local.properties` o las rutas habituales (`~/Android/Sdk`, `~/Android`, `/opt/android-sdk`).

## `run_app.sh`

Compila la app (`:app:installDebug`), la instala en el dispositivo conectado y la lanza.

```
./run_app.sh [NOMBRE_AVD]
```

- Si ya hay un móvil o emulador conectado por `adb`, lo usa y no arranca ninguno.
- Si no hay ninguno, arranca un emulador con `run_emulator.sh` (el `NOMBRE_AVD` que le pases, o el
  primero que haya) y espera a que esté listo.
- Compila con `./gradlew --no-daemon`, así que tarda algo más que una compilación desde el IDE.
- Antes de compilar inicializa el submódulo `native/ZowiDesktop` (núcleo C++), así que funciona también en un clon recién hecho.
- Lanza la pantalla de inicio (`SplashViewActivity`).

Variables de entorno (opcionales):

| Variable | Por defecto | Efecto |
|---|---|---|
| `APP_ID` | `edu.millanet.zowi` | Identificador de la app a lanzar |
| `RUN_APP_GRADLE_TASK` | `:app:installDebug` | Tarea de Gradle que compila e instala |

## `scripts/release.sh`

Publica una versión de **ZowiApp** en GitHub con su APK. Usa tres números: `version.major.minor`
(por ejemplo `1.9.6`). Las etiquetas llevan prefijo `v` (`v1.9.6`).

```
scripts/release.sh <version> [opciones]
scripts/release.sh --help
```

| Opción | Efecto |
|---|---|
| `-n`, `--dry-run` | Muestra lo que haría y no cambia nada |
| `--no-push` | Hace el commit y la etiqueta en local; no empuja ni crea la release |
| `--skip-tests` | No ejecuta los tests de `zowi-core` antes de compilar |
| `--keep-code` | No sube el `versionCode` |
| `--prefix <p>` | Prefijo de la etiqueta (por defecto `v`; `""` para ninguno) |
| `--any-branch` | Permite publicar desde una rama que no sea `master` |

### Antes de publicar

1. Termina y confirma el trabajo en `master`. El árbol debe estar limpio; solo se admite
   `CHANGELOG.md` modificado.
2. Escribe en `CHANGELOG.md` la sección `## <version> - AAAA-MM-DD`. El script la usa como notas de
   la release y se niega a seguir si falta o está vacía.
3. Ten `gh` instalado y autenticado (`gh auth login`).

### Qué hace, en orden

1. **Comprueba**: formato de la versión, rama, árbol limpio, que la etiqueta no exista (ni en local
   ni en origin), la sección del `CHANGELOG` y `gh`.
2. **Inicializa el submódulo** `native/ZowiDesktop` (si falta) y **sube la versión** en `app/build.gradle` y `app/src/main/AndroidManifest.xml`. El `versionCode`
   sube 1 (no puede bajar nunca una vez publicado), salvo con `--keep-code` o si la versión no cambia.
3. **Prueba y compila**: `./gradlew :zowi-core:test` y `./gradlew :app:assembleDebug`.
4. **Confirma**: commit `Version <version>` y etiqueta anotada `v<version>`.
5. **Publica**: empuja el commit y la etiqueta, y crea la release **ZowiApp `<version>`** con el APK
   `zowiapp-debug-<version>.apk` y las notas del `CHANGELOG`.

### Ejemplos

```
scripts/release.sh 1.9.6 --dry-run     # ensayo: no cambia nada
scripts/release.sh 1.9.6               # publica
scripts/release.sh 1.9.6 --no-push     # prepara el commit y la etiqueta sin publicar
```

### Qué versión poner

- `1.9.x` (el último número): correcciones y textos, sin funciones nuevas.
- `1.10.0`: una función nueva importante.
- `2.0.0`: cuando el reflasheo y la conexión estén verificados con el robot real y las dos apps
  (Android y escritorio) queden alineadas.

### Notas

- El APK es de **debug** (firma de depuración): sirve para probar en móviles, no para Google Play.
  Si el móvil ya tiene una versión firmada con otra clave, hay que desinstalarla primero (se pierden
  sus datos: robot registrado y logros).
- No existe configuración de firma de release en el proyecto.
- Si el script falla a medias, mira `git status` y `git tag -l`: lo único que cambia antes de empujar
  son `build.gradle`, el manifiesto, el commit y la etiqueta locales. Para deshacerlo:
  `git reset --hard HEAD~1 && git tag -d v<version>` (solo si todavía no has empujado).

## `scripts/ci.sh`

Las comprobaciones de integración, **sin emulador ni dispositivo**. Es lo mismo que ejecuta el flujo
manual de GitHub Actions (`.github/workflows/ci.yml`, solo `workflow_dispatch`: nunca se lanza al
hacer push), así que lo que pasa aquí pasa allí.

```
scripts/ci.sh [--skip-kotlin] [--skip-native] [--skip-apk]
```

1. **Kotlin:** `./gradlew :zowi-core:test :zowi-cli:test`.
2. **Núcleo C++ en este equipo:** compila `native/` con `cmake` y pasa `ctest` sobre los 26 tests de
   ZowiDesktop (necesita `cmake` y un compilador de C++20).
3. **APK de debug:** `./gradlew :app:assembleDebug`, que compila también la biblioteca JNI con el NDK.

Hace falta el submódulo (`git submodule update --init`; el script lo hace solo) y, para el paso 3, el
NDK y CMake de Android:

```
sdkmanager "ndk;29.0.14206865" "cmake;3.22.1"
```

`--skip-apk` evita necesitar el NDK. En CI se usa el JDK del entorno en lugar del fijado en
`gradle.properties`.

## `scripts/native-tests-device.sh`

Compila los tests del núcleo C++ de ZowiDesktop con el NDK para la ABI del dispositivo conectado,
los copia a `/data/local/tmp/zowi_tests` y los ejecuta uno a uno. Sirve para comprobar C++20 y
`std::filesystem` en un Android real (la tableta Android 8 pasa los 26).

```
scripts/native-tests-device.sh [-s SERIE] [--api N]
```

`-s` elige dispositivo si hay varios; `--api` cambia el nivel de API mínimo (23 por defecto, el
`minSdk` de la app). Devuelve un código distinto de cero si algún test falla.

## `scripts/pair_zowi.sh`

Escanea, empareja y enlaza un Zowi por Bluetooth en Linux, para usar el CLI (`zowi-cli`) con el
puerto serie `/dev/rfcomm0`. Probado en Lliurex 23 y Ubuntu 22.04 (bluez 5.66 o superior).

```
sudo ./scripts/pair_zowi.sh
```

- Necesita permisos de root (para `rfcomm bind`) y `bluetoothctl`, `rfcomm` y `hcitool`
  (`sudo apt install bluez bluez-tools`).
- Enciende el Bluetooth, escanea unos 10 segundos y lista los dispositivos. El Zowi debe estar
  encendido y en modo de emparejamiento (botón de encendido pulsado).
- Te pide la dirección MAC del Zowi de la lista, lo empareja, lo marca como de confianza y lo enlaza
  a `/dev/rfcomm0`.
- Si el emparejamiento falla: `bluetoothctl remove <MAC>` y reinicia el Zowi (botón de encendido 5 s).

Más contexto en [`ZOWI_CLI_ANDROID_HOWTO.md`](ZOWI_CLI_ANDROID_HOWTO.md).
