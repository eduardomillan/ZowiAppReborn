# TODO LIST

## Contenido

- [Leyenda](#leyenda)
- [Introducción](#introducción)
- [Errores identificados](#errores-identificados) (TB)
- [Cambios](#cambios) (TC)
- [Funciones nuevas](#funciones-nuevas) (TN)
- [Mejoras](#mejoras) (TM)

## Leyenda

Numeración de los elementos: **TB** = error, **TN** = función nueva, **TC** = cambio, **TM** =
mejora. Cada serie empieza en 1 y los números no se reutilizan (los elementos terminados también
cuentan). `[ ]` pendiente, `[X]` hecho, `[-]` descartado o aplazado (con el motivo).

El seguimiento de la migración a ZowiDesktop **no se hace aquí**, sino en
[`MIGRATION_PLAN.md`](MIGRATION_PLAN.md). Este fichero lleva el resto del trabajo; el elemento **TM1**
solo apunta al plan.

## Introducción

Elementos pendientes (`[ ]`) y el orden recomendado para hacerlos, de más a menos prioridad. Hoy no
hay errores que impidan usar la app; el orden va de lo necesario para publicar con seguridad, a los
cambios de comportamiento.

1. **TB1** — Bugsnag sigue activo con la clave de la empresa original. Los fallos de la app se
   envían a una cuenta ajena; hay que retirarlo antes de cualquier publicación en Google Play.
2. **TN1** — Derechos de autor: la licencia ya está (GPL v3); falta limpiar el código descompilado
   (`PLAY_STORE_HOWTO.md`, sección 3). Es lo que más pesa para publicar.
3. **TC5** — Los enlaces de los proyectos apuntan a `zowi.bq.com`, una web de la empresa original
   que probablemente ya no existe. Apuntarlos a la documentación de ZowiDesktop.
4. **TM1** — Migración a un espejo de ZowiDesktop. Es el trabajo grande; se sigue en
   `MIGRATION_PLAN.md`. En curso: F1.3 (las órdenes del robot ya salen del núcleo); F1.2 y el puente de F1.5 hechos, falta probarlos con el robot real.
5. **TM2** — Probar en un Smart TV real todo el trabajo de foco y de mando a distancia.
6. **TM3** — Comprobar la fila de 9 banderas de la splash en móviles pequeños.
7. **TN4** — Panel DEV (`Ctrl+D` de Desktop), cuando la app use `NativeConnection` (F1.5).
8. **TC4** — Separar «Juegos» de Inicio y de Logros solo si se quiere un texto distinto en cada una.

**Aplazados:** nada por ahora.

## Errores identificados

- [ ]  **TB1.** Bugsnag está activo y usa la clave de la empresa original (`bugsnag_api_key` en
  `values/strings.xml`). Los errores de los usuarios llegarían a una cuenta de terceros. Retirar la
  dependencia y su inicialización (como ya se hizo con las analíticas de Adobe), o sustituir la clave
  por una propia si se quiere conservar el informe de fallos. Documentarlo en `NO_ANALYTICS.md`.

## Cambios

- [X]  **TC1.** El identificador de la app pasa de `com.bq.zowi` (el de la empresa original, con otra
  firma) a `edu.millanet.zowi` (2026-12-08). El `namespace` y los paquetes Java (`com.bq.zowi` → `edu.millanet.zowi`) cambian también; los de BQ `com.bq.robotic`, `com.bq.lib` y `com.bq.error_reporting` no. Es una app
  distinta: se instala al lado de la antigua, pide de nuevo los permisos de Bluetooth y no hereda sus
  datos (robot registrado, logros). Actualizados `run_app.sh`, `.vscode/tasks.json` y la documentación.
  Probado en la tableta: instala y arranca.
- [X]  **TC2.** Catalán y búlgaro: revisadas todas las claves. Las 15 que «faltan» respecto al inglés
  son nombres propios y direcciones web (`app_name`, `zowi_default_name`, `project_*_url`…) que no se
  traducen y que Android toma del texto por defecto. Añadidas las variantes de tableta
  (`values-ca-sw600dp-v13`, `values-bg-sw600dp-v13`) con los 5 textos largos.
- [X]  **TC3.** Portugués y variantes de tableta: `values-pt-rBR` y `values-pt-rPT` solo traen textos de
  los servicios de Google Play (no son textos de la app) y Android usa `values-pt` para el resto, así
  que no hay nada que completar. Las variantes `-sw600dp-v13` de de, it, pt y ru están traducidas.
- [ ]  **TC4.** El título de la caja de juegos de Inicio y de Logros es el mismo texto
  (`games_box_title`, ahora «Juegos»). Si se quiere «Juega» en Logros, separar en dos claves.
- [ ]  **TC5.** Los textos `project_*_url` apuntan a `zowi.bq.com/proyectos/...` (web de la empresa
  original). Sustituirlos por la documentación de ZowiDesktop (`eduardomillan.github.io/ZowiDesktop/docs/projects/<proyecto>/<idioma>/`,
  como ya hace `project_mouth_url`) en los 9 idiomas. Con la migración (proyectos de Desktop) puede
  desaparecer; hacerlo antes solo si hace falta publicar antes.
- [X]  **TC6.** Logo nuevo: elegido el E (cara de Zowi con birrete sobre un cielo con nubes), aplicado al icono del launcher (clásico y adaptativo), y al banner de Smart TV. La splash sigue con el Zowi entero de `hello_image` (lo animan las 15 animaciones de Desktop). Se regenera con `.local/logo_proposals/make_logo_E_assets.py`. Probado en la tableta. Ideas descartadas: cinco ideas a partir del nuevo identificador, el verde, la matriz de LEDs de la
  boca y el «renacer»: A «Z» hecha de LEDs, B robot con sonrisa de matriz y antena-sol, C amanecer
  sobre el horizonte, D robot con birrete («edu»). Están en `.local/logo_proposals/` (SVG y PNG). Al
  elegir hay que generar el icono del launcher (`mipmap-*`, `drawable-*`), el banner de Smart TV
  (`tv_banner`) y el logo de la splash (`zowi_logo`); ahora son el diseño de BQ.
- [X]  **TC7.** `minSdk` de 21 a 23 (Android 6.0); la tableta más antigua de prueba ya es Android 8.
  Quitados los casos de «permisos de instalación» de Bluetooth. Quedan comprobaciones de versión
  antiguas sin efecto (`SDK_INT < 16`, `>= 11`) que se pueden limpiar.
- [X]  **TC8.** `namespace` y paquetes de `app`, `zowi-core` y `zowi-cli`: `com.bq.zowi` →
  `edu.millanet.zowi`. Los datos guardados con nombres de clase antiguos se siguen leyendo
  (`GsonInterfaceAdapter`). Los paquetes `com.bq.robotic`, `com.bq.lib` y `com.bq.error_reporting` no
  se han tocado.

## Funciones nuevas

- [ ]  **TN1.** Derechos de autor del código descompilado (más de 150 ficheros con marcas `JADX INFO`).
  `LICENSE` ya está (GPL v3, la misma que ZowiDesktop; añadido el 2026-12-08, con una sección en el
  README). Falta reescribir o limpiar lo descompilado, y revisar los recursos y textos que sigan siendo
  de la empresa original. Ver la sección «Derechos de autor» de
  `docs/project/PLAY_STORE_HOWTO.md`. Parte de este trabajo se reduce con la migración al núcleo de
  Desktop (`MIGRATION_PLAN.md`, riesgo de copyright). Borrado `com.bq.robotic.protocolSTK500v1` (9 ficheros de BQ sin uso; la app usa `Stk500Uploader`).

- [X]  **TN3.** Opciones de administración como los atajos de ZowiDesktop (2026-12-08): los tres
  interruptores de los logros (`Ctrl+Mayús+L/A/Q` con teclado), 7 toques en la etiqueta de la versión
  (como el «número de compilación» de Android) o ↑ ↑ ↓ ↓ ← → ← → con el mando de la TV; y el truco de Logros
  también con el mando (↓ ← ↑ → ↑ ←). Solo en versiones de depuración o con
  `achievements_allow_shortcuts=true`. Probado en la tableta (toques, mando y diálogo). Ver
  `docs/project/ACHIEVEMENTS.md`.
- [ ]  **TN4.** Panel DEV de Desktop (`Ctrl+D`: conexión, batería, App ID, registro en vivo). Esperar a que
  la app use `NativeConnection` (F1.5), que es de donde saldrían los datos; hacerlo antes sería sobre el
  Bluetooth Kotlin que se va a retirar.

- [X]  **TN2.** CI sin emulador, de dos formas: flujo manual de GitHub Actions (`.github/workflows/ci.yml`,
  `workflow_dispatch`, como los de ZowiDesktop) y el script `scripts/ci.sh`, que hace lo mismo en local
  (tests de `zowi-core` y `zowi-cli`, tests del núcleo C++ en el equipo y APK con NDK). Además,
  `scripts/native-tests-device.sh` ejecuta los tests del núcleo en un dispositivo por adb. El script
  está probado; el flujo de GitHub Actions se ejecutó con éxito desde un clon limpio.

## Mejoras

- [ ]  **TM1.** Migración a un espejo de ZowiDesktop: Fase 1 backend (núcleo C++ por NDK/JNI) y Fase
  2 frontend (mismas pantallas y flujos, interfaz Android nativa). El detalle, las etapas y el
  estado están en [`MIGRATION_PLAN.md`](MIGRATION_PLAN.md); aquí solo se marca como hecho cuando se
  cierre la Fase 2. En curso: F1.3.
- [ ]  **TM2.** Probar en un Smart TV real el foco verde, `TvFocusManager`, el foco dentro de los
  diálogos y las páginas del asistente. Hasta ahora solo se ha probado en el emulador forzando el
  modo televisión (`DeviceUtils.isTelevision()`) y en una tableta.
- [ ]  **TM3.** Comprobar en móviles pequeños la fila de 9 banderas de la splash y la nueva
  separación del título; ajustar si no cabe. Revisar también las 15 animaciones del logo una a una.
