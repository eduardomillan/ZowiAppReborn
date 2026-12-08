# Smart TV / Android TV

La app funciona en televisores con Android TV usando el mando a distancia (cruceta + OK). En móviles
y tablets no cambia nada: el modo TV solo se activa cuando `DeviceUtils.isTelevision()` es cierto
(`UiModeManager` en modo televisión o característica `leanback`).

## Contenido

- [Instalación y lanzador](#instalación-y-lanzador)
- [Qué cambia en modo TV](#qué-cambia-en-modo-tv)
- [Detalles de implementación](#detalles-de-implementación)
- [Resalte de foco](#resalte-de-foco)
- [Dónde está el foco (`TvFocusManager`)](#dónde-está-el-foco-tvfocusmanager)
- [Asistente (wizard) y bienvenida](#asistente-wizard-y-bienvenida)
- [Cómo probarlo](#cómo-probarlo)
- [Atajos de administración y truco de Logros](#atajos-de-administración-y-truco-de-logros)
- [Pendiente](#pendiente)

## Instalación y lanzador

- El manifiesto declara `LEANBACK_LAUNCHER` y `android:banner` (`tv_banner.png`, 640x360 en xhdpi y 960x540 en xxhdpi, con el logo y el nombre),
  para que el icono salga en el menú de aplicaciones de la tele.
- Pantalla táctil, localización y leanback están declaradas como **no obligatorias**
  (`<uses-feature ... android:required="false"/>`). Así Google Play y el instalador no descartan el
  dispositivo por no tenerlas; en móviles no cambia nada.

## Qué cambia en modo TV

| Pantalla | Móvil / tablet | Smart TV |
|---|---|---|
| Inicio (Juega ↔ Proyectos) | Deslizar | Flechas a los lados (`TvPagerNavigation`); los iconos de juegos y proyectos toman el foco con borde naranja |
| Logros (categorías) | Deslizar | Flechas a los lados; la cruceta desplaza la lista |
| Ajustes | Desplazar | La cruceta desplaza la lista; el enlace «Salir» del final se alcanza con la cruceta y pide confirmación |
| Línea de tiempo: reordenar | Mantener pulsado y arrastrar | Botones «mover izquierda / derecha» en cada comando |
| Editor de bocas | Tocar puntos | La cruceta recorre los puntos (anillo naranja), OK conmuta |
| Selector de bocas / acciones | Tocar | Al abrir, el foco va al primer tile; la cruceta no sale del diálogo; OK elige |

## Detalles de implementación

- `components/TvPagerNavigation`: añade las flechas sobre un `ViewPager` (se ocultan en los extremos).
- `components/makerboxdialogs/MakerBoxDialogScrollable`: en TV quita el bloqueo de foco del contenedor
  (el layout lo declara `blocksDescendants`), enfoca la primera opción cuando la rejilla ya está
  rellena (reintenta unos segundos) y mantiene el foco dentro del diálogo (`focusSearch`).
- `components/timeline/CommandTileView`: enfocable en TV, con anillo de foco.
- `components/games/MouthGridLayout` / `MouthGridItemView`: puntos enfocables y anillo de foco.
- `views/interactive/timeline/*`: botones de mover y arrastre largo solo fuera de TV
  (`setInitiateOnLongPress(false)` en TV).
- Los puntos encendidos de las bocas son amarillos (`#FFEC00`) para que se vean en pantallas grandes.

## Resalte de foco

Todo se marca en verde claro (`#66D17A`) con un 20 % de opacidad (`@color/tv_focus_green`,
`TvFocusHighlight.TINT`):

- **Anillo de 4 dp:** tiles de bocas y gestos (`CommandTileView`), puntos del editor de bocas
  (`MouthGridItemView`), iconos de juegos y proyectos (`ZowiAppView`, con relleno del mismo verde),
  y los botones de mover del timeline y las flechas de página.
- **Botones (`Button`):** tinte y reborde perimetral del mismo verde, como los tiles. Los botones de
  acción de la app son verdes en todos los dispositivos (antes granates; los PNG se recolorearon).
- **Filas y el resto:** solo el tinte. Sustituye al resalte gris que Android pone por defecto
  (`setDefaultFocusHighlightEnabled(false)`). Se instala desde `BaseActivity` y solo actúa en TV.
- Para cambiar la intensidad, ajusta el canal alfa de `TINT` y de `tv_focus_green` (`0x33` = 20 %).

## Dónde está el foco (`TvFocusManager`)

- **Siempre en la capa que ve el usuario.** Con un diálogo abierto (`MakerBoxDialog` o
  `MakerBoxDialogScrollable`, incluido el de logros desbloqueados) el foco pasa a su primer elemento y no
  puede salir de él; al cerrarlo, vuelve a lo que tenía antes. Se toma como capa superior el último
  diálogo visible del árbol.
- **Al entrar en una pantalla** (Inicio, Ajustes, Logros...) el foco pasa al primer elemento
  seleccionable. Se saltan las imágenes decorativas y los contenedores de desplazamiento.
- Las `MakerBox` dejan de bloquear el foco en TV.

## Asistente (wizard) y bienvenida

Todas las páginas se manejan con la cruceta (`WizardViewActivity.setUpTelevisionNavigation`, `TvFocus`):

- Las cajas (`MakerBox`) llevaban `blocksDescendants` y dejaban la cruceta sin destino; en TV pasan a `FOCUS_AFTER_DESCENDANTS`.
- Los enlaces de texto («NO TENGO UN ZOWI», «Saber más») reciben foco en TV.
- Cada página da el foco a su acción al aparecer: empezar, «Buscar de nuevo», primer Zowi de la lista o «Emparejar», y el nombre.
- `NonSwipeableViewPager.arrowScroll` no hace nada: izquierda/derecha ya no cambian de página solas.

## Cómo probarlo

Sin tele, en el emulador. El AVD debe tener `hw.keyboard = yes` y `hw.dPad = yes` en
`~/.android/avd/<nombre>.avd/config.ini`; así las flechas del PC, Enter y Esc hacen de cruceta, OK y
Atrás. También se puede con `adb`:

```
adb shell input keyevent KEYCODE_DPAD_RIGHT   # también DOWN, LEFT, UP, CENTER
```

Para forzar el modo TV en un móvil o emulador, devuelve `true` al principio de
`DeviceUtils.isTelevision()` mientras pruebas (no lo dejes confirmado).

## Atajos de administración y truco de Logros

Con el mando no se puede tocar la etiqueta de la versión ni las esquinas invisibles, así que hay secuencias de
flechas (detalle en [`ACHIEVEMENTS.md`](ACHIEVEMENTS.md#admin-options-and-shortcuts)):

- **↑ ↑ ↓ ↓ ← → ← →** en cualquier pantalla: opciones de administración (bloqueo por logros, capa de logros,
  espera tras suspender un cuestionario). Solo en versiones de depuración o con
  `achievements_allow_shortcuts=true`.
- **↓ ← ↑ → ↑ ←** en la pantalla de Logros: el truco que lo desbloquea todo (las mismas esquinas).

Probado en la tableta con `adb shell input keyevent 19 19 20 20 21 22 21 22`: el diálogo se abre y se maneja
con la cruceta.

## Pendiente

- No probado en una tele real; la cruceta y el anillo de foco están verificados solo en el emulador.
- Enviar una boca o una acción desde el mando no se pudo comprobar sin el robot conectado.
