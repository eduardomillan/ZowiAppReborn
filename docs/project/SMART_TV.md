# Smart TV / Android TV

La app funciona en televisores con Android TV usando el mando a distancia (cruceta + OK). En móviles
y tablets no cambia nada: el modo TV solo se activa cuando `DeviceUtils.isTelevision()` es cierto
(`UiModeManager` en modo televisión o característica `leanback`).

## Instalación y lanzador

- El manifiesto declara `LEANBACK_LAUNCHER` y `android:banner` (`tv_banner.png`, 320x180 y 480x270),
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

Todo lo que recibe el foco de la cruceta se ve en naranja:

- Borde naranja de 4 dp: tiles de bocas y gestos (`CommandTileView`), puntos del editor de bocas
  (`MouthGridItemView`), iconos de juegos y proyectos (`ZowiAppView`, con un tinte naranja muy suave).
- Tinte naranja translúcido (~18 %, `TvFocusHighlight.TINT`): el resto de botones y filas
  (ajustes, botones redondos de las esquinas, banderas de idioma...). Sustituye al resalte gris que
  Android pone por defecto. Se instala desde `BaseActivity` y solo actúa en TV.
- Para cambiar la intensidad del tinte, ajusta el canal alfa de `TINT` (`0x2E` ≈ 18 %).

## Cómo probarlo

Sin tele, en el emulador. El AVD debe tener `hw.keyboard = yes` y `hw.dPad = yes` en
`~/.android/avd/<nombre>.avd/config.ini`; así las flechas del PC, Enter y Esc hacen de cruceta, OK y
Atrás. También se puede con `adb`:

```
adb shell input keyevent KEYCODE_DPAD_RIGHT   # también DOWN, LEFT, UP, CENTER
```

Para forzar el modo TV en un móvil o emulador, devuelve `true` al principio de
`DeviceUtils.isTelevision()` mientras pruebas (no lo dejes confirmado).

## Pendiente

- No probado en una tele real; la cruceta y el anillo de foco están verificados solo en el emulador.
- Enviar una boca o una acción desde el mando no se pudo comprobar sin el robot conectado.
