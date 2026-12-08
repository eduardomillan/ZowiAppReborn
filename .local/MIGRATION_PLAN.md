# MIGRATION_PLAN.md — ZowiAppReborn como espejo de ZowiDesktop

## Contenido

- [Objetivo](#objetivo)
- [Decisiones tomadas](#decisiones-tomadas)
- [Cómo se usa este documento](#cómo-se-usa-este-documento)
- [Punto de partida](#punto-de-partida)
- [Arquitectura objetivo](#arquitectura-objetivo)
- [Fase 1 — Backend](#fase-1--backend)
  - [F1.1 Preparación y prueba de concepto](#f11-preparación-y-prueba-de-concepto)
  - [F1.2 Capa JNI y modelo de hilos](#f12-capa-jni-y-modelo-de-hilos)
  - [F1.3 Módulos puros](#f13-módulos-puros)
  - [F1.4 Datos y persistencia](#f14-datos-y-persistencia)
  - [F1.5 Conexión y comportamiento](#f15-conexión-y-comportamiento)
  - [F1.6 Firmware](#f16-firmware)
  - [F1.7 Retirada del Kotlin y cierre](#f17-retirada-del-kotlin-y-cierre)
- [Fase 2 — Frontend](#fase-2--frontend)
  - [F2.1 Auditoría pantalla a pantalla](#f21-auditoría-pantalla-a-pantalla)
  - [F2.2 Presentadores sobre el núcleo nuevo](#f22-presentadores-sobre-el-núcleo-nuevo)
  - [F2.3 Pantallas](#f23-pantallas)
  - [F2.4 Elementos transversales](#f24-elementos-transversales)
  - [F2.5 Cierre](#f25-cierre)
- [Divergencias entre las dos apps](#divergencias-entre-las-dos-apps)
- [Verificación](#verificación)
- [Riesgos](#riesgos)
- [Versionado](#versionado)
- [Preguntas abiertas](#preguntas-abiertas)
- [Registro de cambios del plan](#registro-de-cambios-del-plan)

## Objetivo

Que ZowiAppReborn (Android) funcione igual que ZowiDesktop: el **mismo núcleo** de lógica, las
**mismas reglas** y las **mismas pantallas y flujos**, con interfaz Android nativa. Se hace de abajo
arriba, en dos fases bien separadas:

| Fase | Qué cambia | Qué ve el usuario |
|---|---|---|
| **1. Backend** | La lógica pasa del Kotlin actual (`zowi-core`) al C++ de ZowiDesktop (`src/core`), llamado por JNI | Nada: la app se ve y se comporta como hoy |
| **2. Frontend** | Las pantallas se alinean con las de Desktop (flujos, reglas, textos) | Una app Android con las mismas pantallas y reglas que Desktop |

La Fase 2 no empieza hasta cerrar la 1. Así, si algo falla, se sabe de qué lado está.

## Decisiones tomadas

Respuestas del propietario del proyecto, 2026-12-08.

| # | Tema | Decisión |
|---|---|---|
| D1 | Backend | **Reutilizar el C++ con NDK/JNI**: se compila `src/core` de ZowiDesktop dentro de la app. No se reescribe en Kotlin. |
| D2 | Cómo llega el código | **Submódulo git** de ZowiDesktop, fijado a un commit. Se compila solo `src/core` (y lo necesario de `src/firmware`), nunca la GUI ni el CLI. |
| D3 | Frontend | **Mismas pantallas y flujos con interfaz Android nativa** (vistas actuales). No se rehace en Compose ni se copia el aspecto QML. |
| D4 | Divergencias | **Caso por caso**: cada diferencia se decide al llegar a ella y se anota en [Divergencias](#divergencias-entre-las-dos-apps). |
| D5 | Kotlin actual (`zowi-core`, `zowi-cli`) | **Se retira por fases**: cada módulo se elimina cuando su equivalente C++ pasa los mismos tests. El CLI de Android pasa a ser el `zowi_cli` de Desktop si encaja. |
| D6 | Datos de usuarios | **Se migran una vez** al actualizar: robot registrado y logros del almacén antiguo al JSON del núcleo. |
| D7 | Seguimiento | La migración se sigue **en este documento**. `TODO.md` lleva el resto del trabajo, con el esquema de Desktop. |
| D8 | Licencia | La misma que ZowiDesktop (GPL v3). `LICENSE` ya está copiado al repo (2026-12-08). |
| D9 | Identificador | `edu.millanet.zowi`. Ya aplicado en `app/build.gradle`; el `namespace` y los paquetes Java de la app, de `zowi-core` y de `zowi-cli` también pasan de `com.bq.zowi` a `edu.millanet.zowi` (2026-12-08). Es una app distinta de la de BQ: se instala al lado y no hereda sus datos. |
| D10 | Proyectos de aprendizaje | **Los de Desktop** (`projects/`, 11 proyectos), tomados del submódulo. |
| D11 | Idiomas | **Se mantienen los 9** en Android. Desktop los añadirá también (de, it, pt, ru), así que el submódulo tendrá los mismos 9 idiomas. |
| D12 | USB | **Sí**: Android también soportará el robot por USB. Entra en el alcance de F1.5 y F1.6. |
| D13 | Logros | **Los 28 de Desktop**, con sus candados. Sustituyen a los actuales. |
| D14 | Capas de configuración | **Se estudia** (auditoría F1.1); sin decidir. |
| D15 | `minSdk` | **23** (Android 6.0), antes 21. Motivo: el dispositivo más antiguo de prueba ya es Android 8. Aplicado en `app/build.gradle` (2026-12-08). |
| D16 | Submódulo | **`native/ZowiDesktop`**, apuntando a la rama `main` de ZowiDesktop, fijado a un commit (hoy `517d168`). Subir el puntero es una decisión explícita. |
| D17 | CI | **Los dos**: flujo manual de GitHub Actions (`.github/workflows/ci.yml`) **y** el mismo trabajo como script local (`scripts/ci.sh`), ambos sin emulador. Más `scripts/native-tests-device.sh` para probar el núcleo en un dispositivo real. |
| D18 | Nombre de paquete | `namespace` y paquetes Java/Kotlin de `app`, `zowi-core` y `zowi-cli`: de `com.bq.zowi` a **`edu.millanet.zowi`**. Los paquetes de BQ `com.bq.robotic`, `com.bq.lib` y `com.bq.error_reporting` no se han tocado. |

## Cómo se usa este documento

- Cada etapa tiene un identificador (`F1.3`, `F2.3`…) y una lista de casillas. Se marca `[X]` al
  terminar, no antes.
- Las tablas de módulos y de pantallas llevan una columna **Estado**: `pendiente`, `en curso` o
  `hecho`.
- Una etapa se da por hecha cuando se cumple su **criterio de salida**. No se pasa a la siguiente
  etapa de la misma fase con la anterior a medias, salvo donde se diga que son paralelas.
- Todo documento `.md` del proyecto lleva índice de contenido.
- Cuando cambie algo de este plan, se añade una línea en [Registro de cambios del plan](#registro-de-cambios-del-plan).
- Los textos de cara al usuario siguen las reglas de Desktop: palabras sencillas para niños de unos
  12 años, sin jerga y sin culpar; las acciones difíciles de deshacer piden confirmación.

## Punto de partida

**ZowiAppReborn hoy.** App Android en Java con módulos Kotlin. `app/` tiene las vistas, los
presentadores (MVP), el Bluetooth SPP (`com.bq.robotic.droid2ino`) y el protocolo STK500v1 antiguo
(`com.bq.robotic.protocolSTK500v1`). `zowi-core` es un módulo JVM puro en Kotlin con Rx; sus
interfaces `api/*Controller` son la **costura** que usa la app. En `app/.../adapters/` están las
implementaciones Android de esas interfaces (`AndroidCore*Controller`, `AndroidKeyValueStore`, etc.).
`zowi-cli` es un CLI JVM. Ya existe `DesktopCommandConformanceTest`, que compara las órdenes del
robot con las de Desktop.

**ZowiDesktop hoy.** Núcleo C++20 sin Qt (`src/core`, 27 módulos `.cpp`), con su suite de tests
(`src/core/tests`, 30 ficheros de test desde `dd7150c`) y dependencia solo de `nlohmann_json`. Lo que depende de la
plataforma está detrás de dos interfaces que el anfitrión implementa: `zowi::BluetoothApi`
(`bluetooth_api.h`) y `zowi::Scheduler` (`scheduler.h`). El flasheo (`src/firmware`, STK500v1)
también es C++ estándar y pide un `BootloaderTransport`. `docs/project/ANDROID_VERSION.md` de
Desktop ya describe esta ruta (NDK + JNI fino) y deja el puerto «sin empezar».

**Correspondencia de módulos (auditada el 2026-12-08).** Comparada contra el código de los dos
lados, no solo por nombres. «Android hoy» es lo que se retirará en F1.7 cuando el módulo C++ pase
los mismos casos.

| Núcleo de Desktop (C++) | Android hoy | Qué hay que saber |
|---|---|---|
| `protocol.h`, `robot_commands` | `models/commands/*`, `DesktopCommandConformanceTest` | Ya hay conformidad de órdenes en Kotlin; por JNI ya se llama a `makeCommand` y `commandMouth` (F1.1) |
| `message_parser` | `protocol/MessageParser.kt` | Port directo; comparten casos de test |
| `robot_state`, `robot_link` | `usecases/MeasureZowiBatteryLevel`, `ChangeZowiName`, `ZowiDataController` | **`robot_link` ya funciona por JNI** (F1.2). Desktop tiene más reglas: nombres con `#` y `$`, longitud 10, batería baja avisada una sola vez |
| `connection_rules`, `transport_manager` | `BTConnectionController`, `ConnectToZowiInteractor`, `FindZowisInteractor` | Desktop tiene la máquina de situaciones (7) y las reglas de transporte y de reconexión; Android no |
| `usb_probe` | — | Sin equivalente; USB decidido que sí (D12) |
| `session_store`, `config_store` | `SessionController`, `KeyValueStore` | Formatos distintos (F1.4). `config_store` trae las capas de configuración (D14) |
| `translation_engine` | `strings.xml` (9 idiomas) | Ver [Preguntas abiertas](#preguntas-abiertas) |
| `projects_store`, `projects_preferences_store`, `projects_progress` | `ProjectController`, `Project.kt`, `assets/projects/*.json` | Android: 11 proyectos (`01_…` a `11_…`). Desktop: 11 carpetas y un `index.json`, con desbloqueo progresivo |
| `achievements` | `AchievementsController`, `assets/achievements/initial_list.json` | **Android: 17 logros; Desktop: 28 y candados** |
| `ranking_store`, `ranking_online` | `RankingController` | Android solo guarda en local. El ranking mundial de Desktop es opcional y la lógica de red la pone el anfitrión: en Android habría que escribirla |
| `zowi_dice`, `mouths_game` | `GameController` | |
| `timeline_command`, `timeline_player`, `timeline_score` | `models/commands/TimelineCommand.kt` y presentadores | La reproducción en Android vive en los presentadores (Java) |
| `calibration_session` | `CalibrationCommand` y presentador | |
| `movement_sequencer` | presentadores de pad y de juegos | Lógica de «mover N ciclos y parar» repartida en Java |
| `key_map` | — | Solo teclado (CLI y escritorio). No se usa en Android |
| `app_logs` | `Logger` (`zowi-core/api`) | Hay que enrutar el registro del núcleo al fichero de log de la app (F1.2) |
| `diagnostics` | — | Es el `doctor` del CLI de Desktop. No se usa en Android salvo que se quiera una pantalla de diagnóstico |
| `scheduler.h`, `bluetooth_api.h`, `device_info.h` | `AndroidBtAdapterController`, `Handler`/RxJava | Interfaces que el anfitrión implementa. En Android: `SppTransport` y `NativeRobotLink` (F1.2) |
| `firmware_restore` + `src/firmware` (`stk500v1`, `firmware_installer`) | `protocol/Stk500Uploader.kt`, `IntelHex.kt` | **La app solo usa `Stk500Uploader`**. `com.bq.robotic.protocolSTK500v1` (9 ficheros, de BQ) **no lo llama nadie**: se puede borrar ya, sin esperar al núcleo (ayuda con el copyright, TN1) |

**Sin equivalente en Desktop** (se decide caso por caso al llegar a su etapa):
`KitonNetworkController` y `CheckInstalledZowiAppInteractor` (aviso de «sigo vivo» a un servidor de BQ y
detección de la app antigua), y la capa Rx de `zowi-core` (`rx/RetryWithDelay`).

**Hallazgos que cambian el plan:**

1. **Resuelto el 2026-12-08:** `robot_link` y `transport_manager` no eran una máquina completa: la que
   unía todo era el `RobotController` de la interfaz de Desktop (1131 líneas, con Qt). Desktop lo ha
   movido al núcleo como `zowi::ConnectionController` (`dd7150c`). Texto original: **esa parte no
   estaba en el núcleo.** En Android habrá que escribir el equivalente, y con la regla 2 (la fachada no decide)
   esto es lo que más pesa de F1.5: o se mueve ese cableado a C++ dentro de ZowiDesktop (preferible: lo
   aprovecharían los dos) o se reescribe en Kotlin con riesgo de que diverja.
2. El núcleo cuenta 27 módulos, no 26; el plan lo corrige.
3. La divergencia de logros (17 frente a 28) y de ranking mundial es de contenido, no de código:
   ya está en [Divergencias](#divergencias-entre-las-dos-apps).

## Arquitectura objetivo

```
Vistas Android (Java/XML)        ← Fase 2
Presentadores (MVP)
─────────────────────────────── costura (interfaces api/*Controller, o su sucesora)
Fachada Kotlin fina              ← sin lógica: traduce tipos y hilos
JNI (extern "C")                 ← Fase 1
zowi_core + firmware (C++20)     ← submódulo de ZowiDesktop, mismo código que Desktop
─────────────────────────────── implementadas en el lado Android
BluetoothApi  ← Bluetooth Classic SPP (BluetoothSocket)
Scheduler     ← Handler / Looper
BootloaderTransport ← el mismo socket SPP
Ficheros      ← directorio de datos de la app (getDataDir/getFilesDir)
```

Reglas de la arquitectura:

1. **La lógica de negocio no se escribe dos veces.** Si una regla falta en el núcleo, se arregla en
   ZowiDesktop (PR o commit allí) y se sube el puntero del submódulo. Nunca se parchea la copia.
2. **La fachada Kotlin no decide nada.** Convierte tipos, mueve las llamadas al hilo correcto y
   publica eventos; no tiene `if` de negocio.
3. **El Bluetooth sigue siendo Android.** `BluetoothApi` y los permisos (`BluetoothPermissions`) se
   quedan en el lado Android; el núcleo solo ve la interfaz.
4. **Cada eliminación de Kotlin va detrás de un test.** No se borra un módulo hasta que su
   equivalente C++ pasa los mismos casos.

## Fase 1 — Backend

Todo lo que no se ve: lógica, protocolo, datos y conexión. Orden: de lo más puro a lo más ligado al
hardware. Esta fase **no cambia ninguna pantalla**.

### F1.1 Preparación y prueba de concepto

Objetivo: demostrar que el núcleo C++ compila, carga y habla con el robot desde Android antes de
portar nada más.

- [X] Auditar la tabla de correspondencia (2026-12-08): comparada módulo a módulo con el código; la
      tabla corregida y los hallazgos están en [Punto de partida](#punto-de-partida).
- [X] Submódulo `native/ZowiDesktop`, rama `main`, fijado al commit `517d168` (2026-12-08).
- [X] `nlohmann_json` 3.11.3 como copia fija en `native/third_party/nlohmann_json` (la misma versión
      que Desktop descarga; sin red al compilar).
- [X] `native/CMakeLists.txt` propio: incluye solo `src/core` y `src/firmware`, la biblioteca JNI y,
      con `-DZOWI_NATIVE_TESTS=ON`, los tests del núcleo. Enlazado desde `app/build.gradle`.
- [X] Versiones: NDK `29.0.14206865`, CMake `3.22.1`, ABIs `arm64-v8a`, `armeabi-v7a`, `x86_64`,
      STL estática (`c++_static`), `minSdk 23`.
- [X] **C++20 y `std::filesystem` con `minSdk 23`: funcionan.** El núcleo compila con el NDK 29 y sus
      26 tests pasan en la tableta (Android 8, arm64): `scripts/native-tests-device.sh`. Una
      salvedad, ya resuelta en nuestro `CMakeLists`: los tests de Desktop usan `std::tmpnam`, que en
      Android devuelve `/tmp` (de solo lectura); se redirige a `$TMPDIR`.
- [X] **Prueba de concepto:** `NativeCore.makeCommand`, `commandMouth` y `buildInfo` por JNI
      (`native/jni/zowi_jni.cpp`, `app/.../nativecore/NativeCore.kt`). Los 3 tests de
      `app/src/androidTest/.../NativeCoreTest.kt` pasan en la tableta con los valores de
      `test_robot_commands.cpp` de Desktop. La biblioteca se compiló para las tres ABIs; solo se
      ejecutó en arm64 (falta `armeabi-v7a` y `x86_64` en emulador).
- [ ] Hacer que `DesktopCommandConformanceTest` (Kotlin) llame al núcleo por JNI en vez de comparar con
      valores copiados.
- [X] Medida: el APK de debug pasa de 29,4 MB (1.9.10) a 31,2 MB (+1,8 MB con las tres ABIs). La
      primera compilación completa con NDK tardó unos 3,5 min.
- [X] CI: `scripts/ci.sh` y `.github/workflows/ci.yml` (D17).
- [X] `scripts/release.sh` y `run_app.sh` inicializan el submódulo; documentado en `SCRIPTS.md`.
- [X] Flujo de GitHub Actions probado desde un clon limpio (submódulo, NDK, 26 tests, APK): pasa.
      Hizo falta quitar `android-actions/setup-android` (falla con el SDK del runner) y localizar
      `sdkmanager` en `$ANDROID_HOME`. La corrección ya está en `master`.

**Criterio de salida:** la prueba de concepto pasa en las tres ABIs y la compilación completa del
APK sigue funcionando desde cero con `./run_app.sh`. *Estado: cumplido en arm64 y con Gradle, y el
clon limpio compila en la CI; faltan las otras dos ABIs (`armeabi-v7a` y `x86_64`) ejecutadas.*

### F1.2 Capa JNI y modelo de hilos

Objetivo: decidir una vez cómo se cruza la frontera, para no improvisarlo en cada módulo.

- [X] **Estilo de la API JNI.** Hecho en `NativeRobotLink` (ejemplo). Propuesta: un identificador opaco (`long`) por objeto del núcleo,
      clases Kotlin finas con `close()` explícito, y cadenas/JSON para los datos compuestos (el
      núcleo ya usa JSON en sus almacenes). Evitar generar decenas de clases espejo.
- [X] **Hilos.** Hecho: `CoreThread` (`HandlerThread`; `call` espera el resultado, `post` no; los avisos llegan por ese hilo). Propuesta: todo el núcleo corre en **un solo hilo** (`HandlerThread`) y nunca se
      llama desde otro. Los eventos vuelven al hilo principal por `Handler`. Así se evitan bloqueos
      y condiciones de carrera, y el núcleo (que no es multihilo) queda como está.
- [X] `Scheduler` con `Handler.postDelayed` (`JniScheduler` + `NativeRobotLink.schedule/cancel`). El reloj es `steady_clock` de C++ (monótono, **no cuenta el tiempo con el móvil dormido**; no importa para sondeos de 1,2 s, pero hay que recordarlo para los tiempos de espera largos).
- [~] `BluetoothApi` en Kotlin sobre `BluetoothSocket` (`SppTransport`, compila; **sin probar con un robot**; el descubrimiento y la reconexión están escritos, no verificados). Original: Implementar `BluetoothApi` en Kotlin sobre `BluetoothSocket` (RFCOMM, UUID SPP
      `00001101-0000-1000-8000-00805F9B34FB`), reutilizando lo que sirva de `BluetoothConnection`.
      Debe cubrir descubrimiento, conexión, envío, desconexión, reconexión automática y `unpair`.
- [X] Puente de callbacks nativo → Kotlin hecho para `RobotLink` (referencias globales con RAII, excepciones de Java registradas y limpiadas). Los eventos del transporte hacia el núcleo (`onDataReceived`…) los reenvía quien posee el transporte; en Desktop los cablea el `RobotController`, ver hallazgo 1. Original: Puente de callbacks nativo → Kotlin (`onDeviceFound`, `onDataReceived`, `onConnectionChanged`,
      `onError`, `onScanFinished`) con gestión correcta de referencias JNI globales.
- [X] Gestión de errores: las excepciones de Java no cruzan (se registran y se limpian) y cada punto de entrada al núcleo va envuelto en `ZOWI_GUARD` (`try/catch` de C++ que registra y devuelve un valor neutro). **Decisión:** los datos del cable (bytes del robot) viajan como Latin-1, un carácter por byte, para no alterarlos; los JSON de los almacenes irán en UTF-8. Original: Gestión de errores: ninguna excepción C++ cruza la frontera; se convierten en códigos o en
      excepciones Kotlin controladas. Los `std::string` se tratan como UTF-8 (cuidado con las
      cadenas modificadas de JNI).
- [~] Registrar el registro del núcleo en el fichero de log de la app: el controlador ya entrega sus líneas por `ConnectionEvents.onLog`; falta escribirlas en el fichero de log de la app (cuando la app use `NativeConnection`).
- [X] Patrón documentado en el encabezado de `native/jni/robot_link_jni.cpp` y en `NativeRobotLink.kt`.
- [X] **Bucle nativo (`CoreLoop`, 2026-12-08).** Para `ConnectionController` el `Scheduler` y la cola de
      `post()` son nativos y el `Handler` de `CoreThread` solo los despierta. Motivo: durante la subida del
      firmware el núcleo bloquea su hilo y llama a `pumpEvents()`, que debe seguir procesando los bytes del
      robot; un `Looper` de Android no se puede vaciar desde dentro. `NativeRobotLink` sigue con el
      temporizador por `Handler` (es el ejemplo de F1.2; lo sustituye `NativeConnection` y se retira en F1.7).
- [X] **Eventos del transporte hacia el núcleo** (`Transport.emit*`, desde cualquier hilo) por un «peer» con
      cerrojo: si el backend ya se destruyó, el evento se descarta sin tocar memoria liberada.
- [X] **Textos:** los bytes del cable (`sendData`, `onDataReceived`, nombre y programa del robot) en Latin-1;
      el resto (direcciones, registro, JSON, registros) en UTF-8 de verdad, con conversión propia (no
      `NewStringUTF`, que espera UTF-8 modificado). Probado con acentos, griego, cirílico, emoji y
      sustitutos sueltos.

**Criterio de salida:** un módulo de ejemplo con estado y temporizadores (propuesta: `robot_link`)
funciona de extremo a extremo con el robot real, sin fugas de referencias ni bloqueos tras 50
conexiones y desconexiones seguidas. *Estado: cumplido con transporte simulado (`NativeRobotLinkTest`,
`NativeConnectionTest`: 50 ciclos desde otro hilo, sin avisos de JNI en el logcat); falta el robot real.*

### F1.3 Módulos puros

Sin disco, sin hilos y sin Bluetooth: son los más fáciles y dan confianza. Para cada módulo:
exponerlo por JNI, hacer que los tests de conformidad de Android lo usen, y comprobar que el
resultado es idéntico al Kotlin actual antes de retirarlo.

| Módulo | Estado | Notas |
|---|---|---|
| `protocol`, `robot_commands` | **en la app** (2026-12-08), falta robot real | `NativeWireEncoder` (costura `WireEncoder` en `zowi-core`; el CLI sigue con el Kotlin). `NativeWireEncoderTest` compara todas las órdenes del modelo con el Kotlin. Ver «Órdenes: divergencias» |
| `message_parser` | **va con F1.5** | Lo usa solo `AndroidBtConnectionController`, que se sustituye entero por `NativeConnection` (su `RobotLink` ya lleva el parser). Puentearlo aparte sería trabajo para tirar |
| `key_map` | pendiente | Solo se usa si hay teclado (Smart TV, teclado Bluetooth) |
| `robot_state` | pendiente | |
| `movement_sequencer` | pendiente | |
| `zowi_dice`, `mouths_game` | pendiente | Lógica de los dos minijuegos |
| `timeline_command`, `timeline_score` | pendiente | |
| `calibration_session` | pendiente | |

**Criterio de salida:** los tests de cada módulo pasan sobre el núcleo C++ y el Kotlin equivalente
queda sin usos.

**Órdenes: divergencias con Desktop (2026-12-08, decisión D4 caso por caso):**

| Orden | Android antes | Desktop | Decisión |
|---|---|---|---|
| Fin de línea | `\r\n` (y un espacio final si no hay tamaño) | `\r` | Se usa el de Desktop; el firmware lee hasta cualquiera de los dos |
| UpDown, Swing, TipToe, Jitter, AscendingTurn | sin tamaño | tamaño 15 | El de Desktop. El firmware original usa 15 si falta (de memoria; **comprobar con el robot**) |
| Aleteo (Flapping) | tamaño 10 | 30 | **12 en las dos apps**, elegido con el robot real (Desktop `f4d3a3d`, `kFlappingSize`; submódulo en `33d4758`) |
| FALL (moonwalker derecha, tamaño 65) | sí | no | Se decidió añadirlo a Desktop, pero **ninguna pantalla de Android lo usa** (código muerto): pendiente de confirmar si se añade o se borra |
| Bocas EMPTY, WALRUS, CONCENTRATED, BIG_OPEN, TEETH | sí | no | Se añaden a Desktop. Cuidado: las cuatro últimas solo las usa el minijuego de bocas de Android, que Desktop simplificó a 20 bocas; si Android adopta `mouths_game` y Desktop no las mete en sus niveles, quedan sin uso. EMPTY ya no se usa |
| Nombres | Crusaito y Bend izquierda/derecha; Flapping adelante/atrás | adelante/atrás; izquierda/derecha | Solo nombres: mismo MoveID (comprobado en el test) |

Mientras el núcleo no tenga una orden, `NativeWireEncoder.PENDING_IN_DESKTOP` la manda con el Kotlin.

### F1.4 Datos y persistencia

Aquí aparecen ficheros, formatos y el riesgo de perder datos de usuarios.

| Módulo | Estado | Notas |
|---|---|---|
| `config_store` | pendiente | Ver pregunta sobre capas de configuración en Android |
| `session_store` | pendiente | Robot registrado y claves de sesión |
| `app_logs` | pendiente | |
| `projects_store`, `projects_preferences_store`, `projects_progress` | pendiente | Los proyectos son los de Desktop (D10): `projects/` del submódulo empaquetado como asset; `assets/projects/*.json` desaparece |
| `achievements` | pendiente | Los 28 de Desktop (D13); `initial_list.json` y sus textos se sustituyen. Hay que mapear los logros ya ganados (migrador) |
| `ranking_store`, `ranking_online` | pendiente | La red la pone el anfitrión; el núcleo solo valida |
| `translation_engine` | pendiente | Los textos se quedan en `strings.xml` (D11). Si Desktop llega a los 9 idiomas, se puede reconsiderar un JSON común |

Tareas de migración de datos (decisión D6):

- [ ] Inventariar todo lo que la app guarda hoy (`SharedPreferences` y ficheros): robot registrado,
      nombre, logros, estrellas, bloqueos de cuestionarios, ranking, idioma, preferencias.
- [ ] Definir la correspondencia de cada dato con el formato del núcleo (`ZowiSession`,
      `ZowiAchievements.json`, `ZowiRanking.json`, preferencias de proyectos).
- [ ] Escribir un **migrador de una sola vez** que se ejecute en el primer arranque tras actualizar,
      marque que ya se hizo y **no borre** el almacén antiguo hasta una versión posterior.
- [ ] Tests del migrador con almacenes reales de versiones anteriores (1.9.x), incluidos casos
      incompletos o dañados.
- [ ] Probar la actualización sobre la tablet: instalar 1.9.8, registrar el robot, ganar un logro,
      actualizar y comprobar que todo sigue.

**Criterio de salida:** una instalación con datos de 1.9.x se actualiza sin perder el robot ni los
logros; los tests del migrador pasan.

### F1.5 Conexión y comportamiento

Lo más delicado: depende del hardware y del estado.

| Módulo | Estado | Notas |
|---|---|---|
| `robot_link` | pendiente | Sondeo de identidad, nombre, batería |
| `connection_controller` | **puente JNI hecho**, sin robot real | Une `RobotLink`, `TransportManager`, `UsbProbe` y `FirmwareRestore`: es el cableado que hallazgo 1 echaba en falta. Docs: `native/ZowiDesktop/docs/project/CONNECTION_CONTROLLER.md` |
| `connection_rules` | pendiente | Situaciones: demo, sin registrar, conectando, conectado, desconectado |
| `transport_manager` | pendiente | Solo Bluetooth al principio |
| `usb_probe` | pendiente | USB OTG (D12): hace falta un controlador de puerto serie USB para Android y una `BluetoothApi`-equivalente para el transporte USB |
| `timeline_player` | pendiente | Reproducción pautada por los acuses del robot |

- [X] Puente JNI de `ConnectionController` (2026-12-08): `NativeConnection` (fachada), `ConnectionPlatformHost` / `AndroidConnectionPlatform` (Bluetooth SPP; sin USB todavía), `ConnectionEvents` (los 29 avisos) y el registro con `SessionRegistrationStore` en la carpeta de datos de la app. 7 tests instrumentados con plataforma simulada (situación, conexión e identidad, registro en la sesión, tiempo de espera a Demo, búsqueda, 50 ciclos, cierre). **Sin probar:** la restauración del firmware (`pumpEvents` con el hilo bloqueado) y todo con robot real. Era: Notas de Desktop: entregar los callbacks del backend con `ConnectionPlatform::post()` en el hilo del `Scheduler` (aquí, el `Handler` de `CoreThread`); `SessionRegistrationStore` acepta un `configDir` (el directorio de datos de la app); `zowi_core` ahora enlaza con `zowi_firmware` (ya compila bien con nuestro CMake).
- [ ] Mapear las situaciones de Desktop a los estados que hoy maneja la app y listar qué cambia de
      comportamiento (por ejemplo, el tiempo de espera de conexión).
- [ ] Probar con el robot real: registro, conexión, pérdida de enlace, reconexión, batería baja,
      nombre `#` y `$`.
- [ ] Revisar los permisos de Bluetooth por versión de Android (12+, 6-11, 5) con el nuevo flujo.
- [ ] USB (D12): elegir la biblioteca de puerto serie USB para Android, declarar el permiso y el filtro de dispositivos, y probar con el robot por cable en la tablet (necesita OTG).

**Criterio de salida:** el flujo completo con robot real (buscar, registrar, conectar, mover,
desconectar) funciona sobre el núcleo C++ en la tablet Android 8 y en un móvil con Android 12 o
superior.

### F1.6 Firmware

- [X] Auditar las dos implementaciones de STK500 de Android y la de Desktop: la app solo usa
      `Stk500Uploader` (Kotlin); `com.bq.robotic.protocolSTK500v1` no la llama nadie. Se usará la de
      Desktop (`src/firmware`). La de BQ se borró el 2026-12-08.
- [ ] Implementar `BootloaderTransport` sobre el socket SPP, con el cambio de modo (comandos de
      Zowi a bootloader) que haga falta, y sobre USB (D12).
- [ ] Portar `firmware_restore` (confirmación de batería, entrada al bootloader, subida,
      reconexión) y los tres ficheros `.hex` (`ZOWI_BASE_v2`, `ZOWI_Alarm_v2`, `ZOWI_Adivinawi_v2`).
- [ ] Probar la restauración de fábrica y la instalación de los proyectos (Alarma, Adivinawi) con el
      robot real, incluida la interrupción a medias.

**Criterio de salida:** restaurar y reprogramar funcionan con el robot real, con progreso y
confirmación de batería baja. Es la única parte que puede dejar un robot inutilizable: no se da por
hecha sin prueba física.

### F1.7 Retirada del Kotlin y cierre

- [ ] Eliminar de `zowi-core` cada módulo ya sustituido (decisión D5), un commit por módulo.
- [ ] Eliminar el STK500 antiguo de `com.bq.robotic.protocolSTK500v1` y las dependencias que queden
      sin uso (Rx si ya no hace falta).
- [ ] Decidir el destino de `zowi-cli`: adoptar el `zowi_cli` de Desktop (si compila para Android o
      se usa desde Linux) o retirarlo. Actualizar `ZOWI_CLI_ANDROID_HOWTO.md` y `scripts/pair_zowi.sh`.
- [ ] Actualizar `docs/project/ARCHITECTURE.md`, `IMPLEMENTATION.md` y `SCRIPTS.md`.
- [ ] Documentar en `CHANGELOG.md` (en lenguaje de usuario) lo que cambia de cara al usuario, que
      debería ser poco.

**Criterio de salida de la Fase 1:** no queda lógica de negocio en Kotlin; la app se comporta como
antes; los tests del núcleo corren en CI y en local; hay una versión publicada y probada en la tablet
y en el emulador.

## Fase 2 — Frontend

Con el núcleo ya compartido, se alinean las pantallas. La referencia son las fichas de
`ZowiDesktop/docs/project/screens/` (`SCREEN_*.md`), una por pantalla.

### F2.1 Auditoría pantalla a pantalla

- [ ] Para cada pantalla, rellenar una tabla *Android hoy / Desktop / qué cambia* con: flujo,
      reglas, textos, estados vacíos y de error, y lo que depende del robot.
- [ ] Clasificar cada diferencia: **alinear**, **conservar** (se anota en
      [Divergencias](#divergencias-entre-las-dos-apps)) o **decidir** (va a preguntas abiertas).
- [ ] Ordenar el trabajo por impacto y dependencias.

**Criterio de salida:** cada pantalla tiene su tabla y ninguna diferencia queda sin clasificar.

### F2.2 Presentadores sobre el núcleo nuevo

- [ ] Sustituir las interfaces `api/*Controller` y sus adaptadores `AndroidCore*` por la fachada del
      núcleo, presentador a presentador.
- [ ] Mover a la fachada o al núcleo cualquier regla que hoy viva en un presentador o una vista.
- [ ] Hacer que los presentadores reciban eventos del núcleo (situación, batería, nombre) en vez de
      consultarlos.

**Criterio de salida:** ningún presentador contiene reglas de negocio ni habla ya con el Bluetooth
directamente.

### F2.3 Pantallas

Orden propuesto: de la entrada a los juegos. Se puede cambiar al terminar F2.1.

| Pantalla (ficha de Desktop) | Android hoy | Estado |
|---|---|---|
| Splash (`SCREEN_SPLASH`) | `views/splash` | pendiente |
| Bienvenida (`SCREEN_WELCOME`) | `views/welcome` | pendiente |
| Asistente: buscar, encontrado, renombrar (`SCREEN_WIZARD*`, `SCREEN_SCAN`) | `views/wizard` | pendiente |
| Inicio (`SCREEN_HOME`) | `views/interactive/home` | pendiente |
| Mando (`SCREEN_PAD`) | `views/interactive/pad` | pendiente |
| Gestos, bocas y sonidos (`SCREEN_GESTURE`, `SCREEN_MOUTH`, `SCREEN_SOUNDS`) | `views/interactive/pad` y relacionadas | pendiente |
| Editor de bocas (`SCREEN_MOUTH_EDITOR`) | por localizar | pendiente |
| Calibración (`SCREEN_CALIBRATION`, `SCREEN_CALIBRATED`) | por localizar | pendiente |
| Ajustes (`SCREEN_SETTINGS`) | `views/interactive/settings` | pendiente |
| Proyectos (`SCREEN_PROJECTS`) | `views/interactive/projects` | pendiente |
| Logros (`SCREEN_ACHIEVEMENTS`) | `views/interactive/achievements` | pendiente |
| Juego de memoria (`SCREEN_GAME_MEMORY`) | `views/interactive/zowiapps` | pendiente |
| Juego de las bocas (`SCREEN_GAME_MOUTHS`) | `views/interactive/zowiapps` | pendiente |
| Línea de tiempo (`SCREEN_GAME_TIMELINE`) | `views/interactive/timeline` | pendiente |

Para cada pantalla, antes de darla por hecha:

- [ ] Flujo y reglas iguales a las de la ficha de Desktop (o la diferencia está anotada).
- [ ] Textos iguales o equivalentes en los idiomas que compartan las dos apps.
- [ ] Funciona con el robot y sin él (modo demo), con los estados atenuados donde Desktop los atenúa.
- [ ] Sigue funcionando con D-pad en Smart TV (`docs/project/SMART_TV.md`).
- [ ] Probada en la tablet y, si afecta a la disposición, en un móvil pequeño.
- [ ] Ficha de la pantalla anotada en la documentación de Android.

### F2.4 Elementos transversales

Cosas que no pertenecen a una sola pantalla. Cada una requiere su decisión (caso por caso).

| Elemento | En Desktop | Estado |
|---|---|---|
| Barra de estado (cara de Zowi, batería, MAC, transporte, firmware) | `StatusBar` | pendiente |
| Candados de logros y desbloqueo progresivo de proyectos | `Achievements.locking` | pendiente |
| Bloqueo de cuestionarios por tiempo | `projects_progress` | pendiente |
| Ranking global y diálogo | `RankingDialog` | pendiente |
| Efecto de pulsación y atenuado de controles sin robot | `PressEffect`, `disabled_opacity` | pendiente |
| Control con teclado desde cualquier pantalla | `GlobalKeyControl` | pendiente |
| Avisos: confirmaciones, batería baja, otro robot por USB | `ConfirmOverlay`, `main.qml` | pendiente |
| Colores y temas | `Theme`, claves `color_*` | pendiente |
| Capas de configuración (sistema, entorno, usuario) | `config_store` | pendiente |
| Mensajes para niños (texto sencillo, sin jerga) | revisión TC14 de Desktop | pendiente |

### F2.5 Cierre

- [ ] Recorrido completo de la app con un robot real y con una checklist por pantalla.
- [ ] Revisar `docs/project/SMART_TV.md`, `DESIGN.md` y la documentación de pantallas.
- [ ] Actualizar la ficha de Google Play (capturas, descripción) si cambia la apariencia.
- [ ] `CHANGELOG.md` en lenguaje de usuario.

**Criterio de salida de la Fase 2:** todas las filas de F2.3 y F2.4 están `hecho` o tienen su
divergencia documentada; el recorrido con robot real pasa.

## Divergencias entre las dos apps

Lo que Android tiene y Desktop no (o al revés). Cada fila se decide al llegar a ella (D4); la
columna **Decisión** se rellena entonces.

| Tema | Android | Desktop | Decisión |
|---|---|---|---|
| Idiomas | 9 (es, ca, en, fr, de, it, pt, ru, bg) | 5 hoy; los 9 cuando se añadan (D11) | se mantienen los 9; Desktop los añadirá |
| Sistema de textos | `strings.xml` | JSON propio por contexto de pantalla | pendiente |
| Smart TV (mando D-pad, foco verde, `TvFocusManager`) | sí | no aplica | conservar (propio de la plataforma) |
| Banderas de idioma en la splash | 9 | fila de banderas redondas | pendiente |
| Botón «Saber más» configurable (`know_more`) | sí | — | pendiente |
| Animaciones del logo en la splash | 15, ya alineadas con Desktop | 15 | alineadas |
| Marca (verde en lugar de granate) | verde | tema por `color_*` | pendiente |
| Bugsnag | activo con la clave de la empresa original | no | retirar (`TODO.md`, TB1) |
| Identificador de la app | `edu.millanet.zowi` | — | hecho (D9) |
| USB | no | sí | sí, en Android también (D12) |
| Configuración por capas (sistema, entorno, usuario) | `app_config.properties` | `config.json` en capas | se estudia (D14) |
| Proyectos de aprendizaje | `assets/projects/*.json` | `projects/` (11 proyectos) | los de Desktop (D10) |
| Logros | `initial_list.json` | 28 logros con candados | los 28 de Desktop (D13) |
| Atajos de administración (`Ctrl+Shift+L/A/Q`) | también 7 toques en la versión y ↑ ↑ ↓ ↓ ← → ← → con el mando; permitidos en las versiones de depuración o con `achievements_allow_shortcuts=true` en `app_config.properties` | solo teclado; los permite el fichero del sistema | hecho (2026-12-08, TN3). Cuando se decidan las capas (D14) el permiso saldrá de ahí. Falta el panel DEV (`Ctrl+D`, TN4) |
| Truco de Logros (esquinas) | también ↓ ← ↑ → ↑ ← con el mando | solo esquinas | Android lo amplía por la TV (`achievements_easter_egg` en las dos) |

## Verificación

Cómo se sabe que cada paso no ha roto nada:

1. **Tests del núcleo.** Los de ZowiDesktop (`src/core/tests`) se ejecutan en CI del submódulo.
   Además, los tests de Android que hoy comprueban el Kotlin se convierten en pruebas de la capa JNI
   (mismos casos, mismo resultado esperado).
2. **Conformidad.** `DesktopCommandConformanceTest` y otras equivalentes dejan de comparar con
   «valores copiados» y llaman al núcleo; así no puede haber deriva.
3. **Comparación en paralelo** durante la Fase 1: mientras el Kotlin viva, un test ejecuta el mismo
   caso por los dos caminos y exige el mismo resultado.
4. **Pruebas con robot real.** Obligatorias para F1.2, F1.5 y F1.6, y para el cierre de la Fase 2.
5. **Dispositivos.** Tablet Android 8 (conectada por USB), emulador y, si es posible, un móvil con
   Android 12 o superior y un Smart TV.
6. **Datos.** Prueba de actualización desde 1.9.x con datos reales (F1.4).

## Riesgos

| Riesgo | Efecto | Qué se hace |
|---|---|---|
| C++20 o `std::filesystem` no funcionan bien con `minSdk 23` | No compila o falla en Android 6 | Comprobado en F1.1 con NDK 29 en Android 8 (26/26 tests); no probado en Android 6 ni 7 |
| Tamaño del APK por las ABIs | APK mayor | Medirlo en F1.1; valorar APK por ABI o bundle |
| Hilos y callbacks JNI | Bloqueos, fugas de referencias | Un solo hilo para el núcleo (F1.2) y prueba de estrés |
| Pérdida de datos al migrar | Usuarios sin robot ni logros | Migrador probado y almacén antiguo conservado (F1.4) |
| Fallo al reflashear | Robot inservible | Prueba física obligatoria antes de cerrar F1.6 |
| El núcleo de Desktop cambia mientras se migra | Deriva o roturas | Submódulo fijado a un commit; se sube el puntero a propósito, con los tests |
| Doble mantenimiento si se arregla en Android y no en Desktop | Dos versiones de una regla | Regla 1 de la arquitectura: se arregla en Desktop |
| Permisos de Bluetooth por versión de Android | La app no conecta en algunas versiones | Matriz de pruebas en F1.5; hay una checklist en `docs/project/bluetooth-regression-checklist.md` |
| Copyright del código descompilado (ver `PLAY_STORE_HOWTO.md`) | Riesgo legal | Al retirar el Kotlin y el Java descompilado, el riesgo baja; anotar el progreso |

## Versionado

Siguiendo `docs/project/SCRIPTS.md`:

- Fase 1 entera: serie `1.10.x`, porque no cambia nada de cara al usuario. Cada etapa grande puede
  publicarse como `1.10.x` para probarla en dispositivos.
- Fase 2: serie `1.11.x` mientras se alinean las pantallas.
- `2.0.0`: cuando el reflasheo y la conexión estén verificados con el robot real y las dos apps
  queden alineadas (el criterio que ya figura en `SCRIPTS.md`).

No se publica `2.0.0` hasta que el propietario lo decida.

## Preguntas abiertas

Ninguna bloquea el trabajo. Las decididas están en [Decisiones tomadas](#decisiones-tomadas).

1. **Capas de configuración (D14):** ¿hacen falta en Android (por ejemplo, para Smart TV o centros
   educativos) o basta `app_config.properties`? Se estudia en la auditoría F1.1.
2. **Paquetes de BQ que quedan:** `com.bq.robotic` (Bluetooth y STK500 antiguos), `com.bq.lib` y
   `com.bq.error_reporting` (Bugsnag). Desaparecerán con la migración (F1.6, F1.7) y con TB1; ¿se
   renombran antes?
3. **Logo de la splash:** el icono y el banner ya son el logo E; la splash conserva el Zowi entero animado (`hello_image`). ¿Se quiere sustituir?
4. **CI en cada cambio:** el flujo es manual; ¿se quiere que corra también en los pull requests?
5. ~~**Para ZowiDesktop:** `json::dump()` estricto lanzaba con nombres que no son UTF-8.~~ **Resuelta**
   en Desktop `5110349` (`stateJson()`, `diagnostics::toJson()` y `SessionStore` usan
   `error_handler_t::replace`); el submódulo ya lo incluye (`33d4758`). El `ZOWI_GUARD` del puente se queda
   como protección general de la frontera.

## Registro de cambios del plan

| Fecha | Cambio |
|---|---|
| 2026-12-08 | Primera versión, con las decisiones D1 a D7 |
| 2026-12-08 | Decisiones D8 a D14 (licencia, identificador, proyectos y logros de Desktop, 9 idiomas, USB, configuración en estudio); preguntas abiertas reducidas a cuatro |
| 2026-12-08 | Decisiones D15 a D18 (`minSdk` 23, submódulo, CI doble, paquetes `edu.millanet.zowi`); F1.1 casi cerrada: núcleo C++ compilado con NDK 29 y 26/26 tests en la tableta, prueba de concepto JNI |
| 2026-12-08 | Auditoría de la tabla de módulos (27 módulos, no 26; `app_logs`, `diagnostics`, `key_map`, `movement_sequencer` añadidos; logros 17 frente a 28; STK500 de BQ sin uso); F1.2: `CoreThread`, `NativeRobotLink` y `SppTransport`, con 6 tests en la tableta |
| 2026-12-08 | Submódulo subido a `dd7150c` (Desktop movió la orquestación a `ConnectionController`); 30 tests del núcleo pasan en el equipo y en la tableta; F1.5 pasa a tener un puente JNI pendiente en lugar de una reescritura |
| 2026-12-08 | F1.5: puente JNI de `ConnectionController` con bucle nativo (`CoreLoop`), transporte con «peer» y conversión UTF-8; F1.2: errores de C++ contenidos (`ZOWI_GUARD`). 17 tests instrumentados en la tableta |
| 2026-12-08 | F1.3: órdenes del robot desde el núcleo (`NativeWireEncoder`, costura `WireEncoder`); tabla de divergencias de las órdenes; aleteo a 12 en las dos apps; submódulo a `33d4758`; pregunta 5 resuelta; `message_parser` se retira con F1.5 |
| 2026-12-08 | Divergencias: atajos de administración y truco de Logros con el mando (TODO TN3; panel DEV pendiente, TN4) |
