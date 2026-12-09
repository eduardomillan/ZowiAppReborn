# Changelog

## Unreleased

### Added
- Admin options, like Zowi Desktop's shortcuts: turn the achievements locking, the whole achievements layer or the wait after a failed quiz on or off until the app is closed. Ctrl+Shift+L/A/Q on a keyboard, 7 taps on the version label, or ↑ ↑ ↓ ↓ ← → ← → on a TV remote. Only in debug builds or when the app configuration allows it.
- The Achievements easter egg also works with a TV remote: ↓ ← ↑ → ↑ ←.

### Changed
- New app icon and Smart TV banner: Zowi with a graduation cap among the clouds. On Android 8 and later the icon adapts to the launcher's shape.
- The app now needs Android 6.0 or newer (it was Android 5.0).
- Internal: the code packages are now `edu.millanet.zowi`.
- Internal: ZowiDesktop's C++ core is built into the app as a first step of the migration; nothing changes for the user yet.
- The flapping move is a little wider and now matches Zowi Desktop; every command sent to the robot is now the same as Desktop's.
- Gamepad: the crusaito, flapping, bend and shake-leg buttons now work on their own (left or forward), as in Zowi Desktop; with an arrow held they still give the other direction.

## 1.9.10 - 2026-12-08

### Changed
- Smart TV focus is now light green at 20 % opacity (was orange): the rings on tiles, mouth dots, Home icons, arrows and move buttons, and the tint on buttons and rows.
- Action buttons (and the round settings, gamepad and timeline buttons) are green instead of crimson; text links are dark green. On focus, buttons get a perimeter ring like the tiles.
- Welcome: "Letter to parents" is replaced by "Know more", which opens the page set in `know_more` (`app_config.properties`, default https://eduardomillan.github.io/ZowiDesktop). The letter dialog is gone.
- Splash: the Zowi logo now has the same 15 animations as ZowiDesktop (shuffled bag, no repeat in a row, cooldown, "ready" flash with a halo). `splash_anim_enabled`, `splash_anim_delay` and `splash_anim_cooldown` in `app_config.properties`.
- The app now has its own identifier, `edu.millanet.zowi`, and a GPL v3 licence. It installs next to the original BQ app and does not take over its data.
- Catalan and Bulgarian get their own tablet texts for the gamepad, projects, ranking and "Zowi says" help screens.
- The "Play" title of the games box (Home and Achievements) is now "Games": Juegos, Jeux, Giochi, Jogos, Игры (Jocs, Spiele and Игри were already right).
- Splash: flags for all nine languages (es, ca, en, fr, de, it, pt, ru, bg; four new flags drawn as vectors) and more air between the robot, the title and the buttons.
- German, Italian, Portuguese and Russian were missing 54 strings (Bluetooth messages, the "several Zowis" wizard page, the mouth project, language settings, Settings > Exit, pager and timeline labels, splash texts) and showed them in English. They are now complete.
- The "no browser available" message of "Know more" is translated into the nine languages.
- Wizard texts: "Search for Zowi again" is now "Search again" and "OK, I haven't got a Zowi" is "I haven't got a Zowi" (all locales). The "Pair with 1234" page has a smaller image so the button fits.

### Fixed
- Smart TV: the focus is always in the topmost layer. With a dialog open (including the "achievement unlocked" popup) it cannot leave the dialog, and it returns to the previous element when the dialog closes.
- Smart TV: on entering a screen with several options (Home, Settings, Achievements...) the focus goes to the first element.
- Smart TV: every wizard page is reachable with the D-pad, focus starts on the main action of each page, and left/right no longer flip wizard pages by themselves.

## 1.9.8 - 2026-12-07

### Added
- Settings: an "Exit" text link below the last option (Hospital) closes the app after a confirmation dialog ("Do not exit" / "Exit"). Translated to es, ca, fr, bg. Smart TV: reachable with the D-pad like any other option.

## 1.9.7 - 2026-12-07

### Added
- Smart TV: the games and projects icons on Home take the D-pad focus and show an orange border with a faint orange tint (same look as the mouth and gesture pickers).
- Smart TV: the default grey focus highlight on buttons and rows (Settings, round corner buttons, language flags...) is replaced by a translucent orange tint (`TvFocusHighlight`). Components that already draw their own orange border are left as they are. Phones and tablets are unchanged.

## 1.9.6 - 2026-12-07

### Fixed
- The timeline ("3, 2, 1... Action!") closed the app as soon as a command was touched or dragged: the vendored `advrecyclerview` sources were decompiled with empty methods (`Method not decompiled`). They are replaced by the original library `com.h6ah4i.android.widget.advrecyclerview:advrecyclerview:1.0.0`.
- Mouth tiles (gamepad, timeline): the lit dots were white on a light grey panel and were barely visible on a Smart TV. They are now yellow; the panel and the unlit dots are as before (200 PNGs, 5 densities). Stronger yellow `#FFEC00` for the lit dots.
- The app icon did not show in the Smart TV / Android TV app menu: the manifest only declared `LAUNCHER`. Added `LEANBACK_LAUNCHER`, a TV banner, and made touchscreen, location and leanback non-required features.

### Added
- Smart TV (remote or pointer): in the timeline every command has move left / move right buttons instead of long-press and drag, and the mouth editor dots take the D-pad focus (orange ring) and toggle with OK. Phones and tablets keep touch-and-drag unchanged.
- Smart TV: no more swiping between pages. Left/right arrow buttons switch between Play and Projects on Home and between the achievement categories. Pickers (mouth and action grids) get the D-pad focus when they open, keep it inside the dialog, and OK selects. Achievements and Settings scroll with the D-pad. Touch swiping is unchanged on phones and tablets.
- `scripts/release.sh` and `docs/project/SCRIPTS.md`; `docs/project/SMART_TV.md`.

## 1.9.5 - 2026-12-07

First release that runs on current Android (tested on Android 14 and 16, with a real Zowi on Android 16).

### Fixed
- A failed project quiz stayed blocked for ever (the app took the stored timestamp as the time left) and the button could show as free by a race between two loads. The countdown is now the real remaining time of the 10 minutes.
- Startup crash: RxJava 2 does not accept `null` and the code emitted it in many places. Now it uses `Unit` and empty `Maybe`.
- Crashes caused by duplicate classes (28 Java copies of `zowi-core` classes and a hand-kept `R.java`) and by missing resources (12 strings, `Widget.GifView`, `ProgressBarStyle` size).
- Pairing froze the app (ANR) because the blocking connection ran on the main thread.
- Android 13+: Bluetooth is turned on through the system dialog; no crashes when a permission is missing.
- "Forget Zowi" now works even if the robot is off.
- A factory Zowi was reported as "Modified": the app asked for its program with the wrong protocol letters. It now follows the original protocol.
- Opening any project in "Descubre" closed the app (its JSON keys did not match the model). Projects without firmware no longer show the reprogram page.
- Gamepad stopped answering after the first move, and Timeline and the minigames did not advance: the robot's acks (`&&A%%`, `&&F%%`) were never recognised. The gamepad also no longer stays locked if an ack is lost.
- Robot messages are read with the same parser as ZowiDesktop: acks without a line break, messages split between reads and the old line format no longer get lost.
- Layouts: images no longer push buttons off screen; the "letter to parents" link is readable.

### Added
- Bluetooth runtime permissions (Android 6+), requested once per screen.
- Automatic pairing: the app answers the PIN request itself (`1234`, then `0000`, `1111`, `4321`) and remembers the one that worked. No PIN dialog.
- Several Zowis nearby: a list with name and MAC to choose from. The MAC is also shown while pairing.
- Forgetting the Zowi (in Android Bluetooth settings or in the app Settings) returns to the Welcome screen ("Empezar").
- Screen title (`Zowi App - 1.9.5 - Home`) shown on screen and in the recents list, like ZowiDesktop.
- Help windows, including the letter to parents, appear above everything (also above the achievement window), have a close button and close when tapping outside. Achievement windows appear above the rest.
- "Language" option in Settings, like ZowiDesktop: it opens the splash to pick another language and Continue goes back to Home (registered Zowi and connection untouched).
- New splash screen like ZowiDesktop's: Zowi picture with a click animation, Continue / Exit, and round language flags (change the app language) and the registered Zowi's name as title. The classic one is kept in `docs/backup/splash_classic`.
- New project "La boca" (the mouth, from ZowiDesktop) in five languages, with its quiz. Passing it unlocks the Mouths Editor. The Discover projects follow the same order as ZowiDesktop.
- The "Descubre" box of the Home screen is now called "Proyectos" ("Projects", "Projets"... like ZowiDesktop), also in Catalan and Bulgarian, which had no text of their own.
- Project texts follow ZowiDesktop in Spanish, Catalan, English, French and Bulgarian: titles, descriptions and quiz questions of the 11 projects, the labels of the Projects grid (different from the window titles, as in Desktop) and the texts of the project window ("Saber más", "Preguntas", "Instalar programa", installing, installed, low battery, quiz passed, "Incorrecto."). Catalan and Bulgarian used to show English for ten of the projects. Other languages keep their old texts, except for the new grid labels.
- Project screen: the picture and the description share one scrollable screen (before: four swipeable pages), with two buttons under them, the same size as the dialogs' Continue button: "Saber más" (left, the link, no longer a text link) and "Preguntas" (right), which opens the quiz in its own window, one question after another. The tablet layouts, which referenced a class that no longer exists, are gone.
- Quiz: every answer says whether it is right or wrong: the tapped row turns green or red and a dialog follows ("The answer is… Correct." with Continue, or "Incorrect." when it fails). The failure dialog shows a live countdown until the next try is allowed (10 minutes).
- Wizard texts are as large as in the rest of the app.
- Connect/disconnect button in the status bar. After disconnecting by hand the app does not reconnect on its own until you press connect.
- Core logs in logcat (tag `Zowi`) in debug builds.

### Changed
- Version 1.9.5 (`versionCode` stays at 584: it can never go down).

## 1.9.2.1 - 2026-07-12

### Fixed
- Fixed `ZowiRunnerMinigameActivity` crash (NPE) when tapping "Launch Wizard" button in the status bar by providing a proper wireframe instead of null.
- Fixed back stack duplication when navigating Home from Pad or Mouths Editor by adding missing `activity.finish()` calls in their wireframes.

## 1.9.2.0 - 2026-07-12

### Removed
- Removed decompiled Bugsnag SDK sources (24 files) — redundant with Gradle dependency.
- Removed decompiled Retrofit library sources (65 files) — redundant with Gradle dependency.
- Removed JetBrains and IntelliJ annotation stubs (14 files).
- Removed 4 decompiled duplicate `R.java` files (auto-generated by Android build system).
- Removed empty `com/adobe/` directory leftover from Adobe Analytics removal.
- Cleaned up redundant `build.gradle` exclude directives.

### Fixed
- Fixed `droid2ino` Bluetooth library R imports to use `com.bq.zowi.R` after decompiled R.java removal.

## Removed analytics and dead SDKs - 2026-07-12

### Removed
- Removed Adobe Analytics SDK config and stub (`ADBMobileConfig.json`, `Config.java`).
- Removed BQ custom analytics library (10 files).
- Removed Zowi analytics wrappers (2 files).
- Removed decompiled comScore SDK (~100 files + 2 stubs).
- Removed decompiled Google Ads sources (22 files).
- Removed decompiled Google Gson sources (59 files).
- Cleaned analytics references from all activities, presenters, controllers, and dependency injection.
- Removed orphaned resource `rtve_comscore_autoupdate_period`.
- Documented all removals in `docs/project/NO_ANALYTICS.md`.

## 1.9.1.6 - 2026-07-09

### Added
- Added `run_app.sh` to build, install, and launch the app on a connected device or emulator.
- Added `.github/copilot-instructions.md` with repository-specific build, architecture, and validation guidance for future work.

### Changed
- App version updated to `1.9.1.6` (`versionCode` 583).
- `run_emulator.sh` now enforces Spanish locale, landscape orientation, compact UI density, and font scale for app test runs.

### Fixed
- Fixed Discover project cards so the whole tile, including the icon area, consistently opens the selected project.
- Fixed Project detail screen startup and paging so Discover projects render their content pages instead of showing blank screens.
- Fixed dynamic project resource resolution and packaged missing base project strings so descriptions, links, and quiz content load across all Discover projects.
- Fixed project detail layouts and install dialog inflation issues that were preventing content from rendering correctly.
- Fixed invalid `true`/`false` and blank fallback text leaks in interactive status labels and persisted Zowi names.

## 1.9.1.5 - 2026-06-30

### Added
- Added a Bluetooth connection regression checklist in `docs/project/bluetooth-regression-checklist.md`.

### Changed
- App version updated to `1.9.1.5` (`versionCode` 582).

### Fixed
- Reduced noisy Bluetooth discovery diagnostics in production by gating verbose candidate/discovery logs behind `BuildConfig.DEBUG`.

## 1.9.1.4 - 2026-06-29

### Added
- Added global app version visibility in all screens (title includes version and top-right version badge).

### Changed
- App update destination and settings messaging were aligned to GitHub/GitHub Packages distribution flow.
- Release/tag naming was normalized for 1.9.1.3 (`v1.9.1.3` replaced by `1.9.1.3` in remote tags).

### Fixed
- Fixed intermittent black-screen behavior on Huawei Android 8 transitions by replacing static `R.anim` transition references with runtime animation name resolution and guarded application.
- Fixed user-visible `false` text leaks in interactive status and settings flows by resolving critical strings by resource name at runtime with fallback.
- Preserved previous no-Zowi flow/session behavior and runtime stability while applying the above fixes.

## 1.9.1.3 - 2026-06-29

### Added
- Added asset-based app configuration file at app/src/main/assets/app_config.properties for external URL values.
- Added session flag persistence to remember wizard dismissal when user selects "No tengo un Zowi".

### Changed
- Settings URLs for Hospital and Play Store are now loaded from app config instead of hardcoded literals.
- Wizard dismissal now stores user intent and Splash routing respects it to open Home on next launch.
- ProjectViewActivity startup view binding was hardened with resolved IDs and null-guarded listeners.

### Fixed
- Improved resilience of Project screen startup bindings to reduce null reference crashes in legacy/resource-mismatch scenarios.
