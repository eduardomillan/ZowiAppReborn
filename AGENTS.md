# AGENTS.md — ZowiAppReborn

Android app that revives the original 2016 BQ Zowi robot experience. A Gradle multi-module project, not a single module.

## Direction of the project

- **The project and its code development must follow what is set out in `.local/MIGRATION_PLAN.md` (migration to a mirror of ZowiDesktop, Phase 1 backend and Phase 2 frontend) and in `.local/TODO.md`** (planned features, priorities and decisions). Read both before planning or starting non-trivial work, and do not take the project in a direction that contradicts them. If a request seems to conflict with them, say so before acting.
- **Any change to `.local/TODO.md` (adding, completing, discarding or editing items) must also update its `## Introducción`** (the list of pending items and their recommended implementation order, most to least priority) so it stays in sync. Edits to the Introduction itself do not trigger this.
- Migration progress is tracked in `.local/MIGRATION_PLAN.md` (checkboxes and status columns), not in `TODO.md`. Tick a step only when its exit criterion is met, and add a line to the plan's change log when the plan itself changes.
- Every `.md` file of the project has a table of contents.

## Modules (this is a 3-module repo, not one)

- `app` — `com.android.application`, the Android UI (MVP). `minSdk 23`, `targetSdk 34`, Java/Kotlin 11. Depends on `:zowi-core`.
- `zowi-core` — `java-library` + Kotlin, platform-agnostic domain (`api/`, `usecases/`, `models/`). No Android deps; has JUnit+Mockito tests.
- `zowi-cli` — standalone JVM `application` (`edu.millanet.zowi.cli.ZowiCliKt`) that drives the robot over serial/BT without Android. Depends on `:zowi-core`, jSerialComm.

## Native core (ZowiDesktop as a submodule)

- `native/ZowiDesktop` is a **git submodule** (ZowiDesktop, branch `main`, pinned to a commit). Clone with `--recurse-submodules` or run `git submodule update --init`. Never edit files inside it from here: fix them in ZowiDesktop and bump the pointer on purpose.
- `native/CMakeLists.txt` builds only `src/core` and `src/firmware` plus our JNI library (`native/jni/`); `app/build.gradle` calls it through `externalNativeBuild`. Needs NDK `29.0.14206865` and CMake `3.22.1` (`sdkmanager "ndk;29.0.14206865" "cmake;3.22.1"`). `nlohmann_json` is vendored in `native/third_party`.
- No-emulator checks: `scripts/ci.sh` (also run by the manual `ci.yml` workflow). Core tests on a connected device: `scripts/native-tests-device.sh`. Details: [`docs/project/SCRIPTS.md`](docs/project/SCRIPTS.md).
- JNI pattern (see `native/jni/connection_jni.cpp`, `nativecore/NativeConnection.kt`): one opaque `long` per core object, **every** core call goes through `CoreThread` (a single `HandlerThread`), Java refs are global and RAII-managed, every entry point is wrapped in `ZOWI_GUARD` (no C++ exception crosses). Never call the core's stateful objects from another thread (the pure `robot_commands` functions in `NativeCore` are the exception). For `ConnectionController` the timers and the `post()` queue are native (`CoreLoop`; the `Handler` only wakes it) because `pumpEvents()` must keep working while a firmware upload blocks the thread. Transport events go through `Transport.emit*` from any thread. Wire bytes are Latin-1 strings; everything else is real UTF-8 (never `NewStringUTF`). Methods called from JNI are public and prefixed `jni` (JNI does not reliably find private methods of a superclass).
- Robot commands go through `WireEncoder` (`zowi-core`): the app injects `NativeWireEncoder` (ZowiDesktop's `robot_commands`), the JVM CLI keeps the Kotlin encoding. Commands the core lacks are listed in `NativeWireEncoder.PENDING_IN_DESKTOP`.
- Packages are `edu.millanet.zowi` (namespace and `applicationId`). The BQ packages `com.bq.robotic`, `com.bq.lib` and `com.bq.error_reporting` are still there.

## Build & verify commands

- Build debug APK: `./gradlew :app:assembleDebug`
- Run app unit tests (none committed yet under `app/src/test`): `./gradlew :app:testDebugUnitTest`
- Run domain/CLI unit tests (these DO exist): `./gradlew :zowi-core:test` and `./gradlew :zowi-cli:test`
- Build + test the CLI: `./gradlew :zowi-cli:build`
- Run the CLI: `./gradlew :zowi-cli:run --args="help"` (commands: `scan`, `connect <port>`, `send ...`, `battery`, `achievements`, `rankings <game>`, etc.)
- Lint: `./gradlew :app:lintDebug` (note: `lintOptions.abortOnError = false`, lint does not fail the build)
- Install/launch on device/emulator: `./run_app.sh [AVD]` (starts emulator if needed); `./run_emulator.sh [AVD]` boots an emulator in Spanish, landscape, density 350.
- Publish a version: `scripts/release.sh <version> [--dry-run]` (tag `v<version>`, GitHub release with the debug APK). Details of every script: [`docs/project/SCRIPTS.md`](docs/project/SCRIPTS.md).
- Smart TV (remote/D-pad, no dragging; only active when `DeviceUtils.isTelevision()`): [`docs/project/SMART_TV.md`](docs/project/SMART_TV.md).

JDK is pinned in `gradle.properties` to `org.gradle.java.home` (JDK 17). AVDs and the Android SDK are auto-discovered by the shell scripts (`ANDROID_SDK_ROOT`/`ANDROID_HOME`/`local.properties`).

## Architecture conventions (non-obvious)

- Android UI follows **Activity + Presenter + Wireframe**. Keep screen logic in `presenters/`, navigation in `wireframes/` (do not start activities directly from presenters/controllers).
- Dependency creation is centralized in `DependencyInjector` / `AndroidDependencyInjector`. Reuse it; do not hand-construct controllers/interactors.
- Interactive robot screens should extend `InteractiveBaseActivity` / `InteractiveBasePresenterImpl` (owns connection banner, reconnect, battery, firmware, pairing wizard).
- Robot communication is layered in `app/adapters/`: `BTAdapterController*`, `BTConnectionController*`, `ZowiDataController*`, and the `ConnectToZowi* / SendCommandToZowi* / SendAppToZowi*` interactors. The CLI mirrors these as `zowi-cli/adapters/Cli*` over serial.
- App content is **asset-driven**: `app/src/main/assets/projects/*.json`, `assets/achievements/initial_list.json`, `.hex` firmware payloads, `assets/app_config.properties`. Static game/project content belongs in assets + resource IDs, not hardcoded objects.
- Persistent state uses `SharedPreferences` only (no Room/SQLite), via `*ControllerImpl` classes; keys use `_progress`, `_ranking`, `_project_completeness`, `_project_quiz_blockade` suffixes.
- UI frequently resolves layouts/view IDs by **resource name first** (`setResolvedContentView`, `findResolvedView`, `resolveViewId`) before falling back to generated `R` IDs. Preserve that pattern.

## Source-set gotcha

`app/build.gradle` compiles `src/main/java` plus `src/main/stubs` and excludes bundled third-party source trees kept in-repo for compatibility. Be careful moving source files or changing source sets.

## Bluetooth / hardware

- The robot requires **Bluetooth Classic SPP** at 115200 baud, 8N1. No BLE.
- For Bluetooth changes, use `docs/project/bluetooth-regression-checklist.md` as the validation checklist (Android 12+ permissions, pairing, regression).
- CLI serial pairing on Linux: `sudo ./scripts/pair_zowi.sh` (binds `/dev/rfcomm0`).

## Docs

Detailed design lives in `docs/project/` (start with `ARCHITECTURE.md`, `IMPLEMENTATION.md`, `DESIGN.md`). Copilot-specific guidance is in `.github/copilot-instructions.md`. CLI usage: `docs/project/ZOWI_CLI_ANDROID_HOWTO.md`.

## Changelog

`CHANGELOG.md` entries are **summarized**: one short line per change, grouped under Fixed / Added / Changed. State what the user notices, not the internal detail (no file names, line numbers or step-by-step causes; those belong in `docs/project/` or the commit message). Bump `versionName`/`versionCode` in `app/build.gradle` and keep `AndroidManifest.xml` in step.

## Protocol conformance with ZowiDesktop
- `zowi-core/.../protocol/MessageParser.kt` is a port of ZowiDesktop's `src/core/src/message_parser.cpp`;
  `MessageParserTest` and `DesktopCommandConformanceTest` copy cases from its `src/core/tests`
  (`test_message_parser.cpp`, `test_robot_commands.cpp`) and the `kMouthPatterns` table.
- When the commands or the parsing change, compare with ZowiDesktop (read only, never modify it) and keep those tests passing.
