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
| Inicio (Juega ↔ Proyectos) | Deslizar | Flechas a los lados (`TvPagerNavigation`) |
| Logros (categorías) | Deslizar | Flechas a los lados; la cruceta desplaza la lista |
| Ajustes | Desplazar | La cruceta desplaza la lista |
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

## Cómo probarlo

Sin tele, en el emulador con la cruceta por `adb`:

```
adb shell input keyevent KEYCODE_DPAD_RIGHT   # también DOWN, LEFT, UP, CENTER
```

Para forzar el modo TV en un móvil o emulador, devuelve `true` al principio de
`DeviceUtils.isTelevision()` mientras pruebas (no lo dejes confirmado).

## Pendiente

- No probado en una tele real; la cruceta y el anillo de foco están verificados solo en el emulador.
- Enviar una boca o una acción desde el mando no se pudo comprobar sin el robot conectado.
