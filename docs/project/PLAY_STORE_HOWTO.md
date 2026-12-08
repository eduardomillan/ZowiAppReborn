# Cómo registrar la app en Google Play

Guía para publicar **ZowiApp** en Google Play. Recoge lo que hay que hacer en la cuenta, en el
proyecto y en Play Console, y lo que hoy le falta a este repositorio para poder hacerlo.

> Los requisitos de Google cambian a menudo (nivel de API mínimo, pruebas previas, declaraciones).
> Las cifras de esta guía son las vigentes cuando se escribió; compruébalas en la
> [ayuda de Play Console](https://support.google.com/googleplay/android-developer) antes de empezar.

## Índice

1. [Estado actual del proyecto](#1-estado-actual-del-proyecto)
2. [Antes de empezar: decisiones que no se pueden deshacer](#2-antes-de-empezar-decisiones-que-no-se-pueden-deshacer)
3. [Derechos de autor: código decompilado y empresa desaparecida](#3-derechos-de-autor-código-decompilado-y-empresa-desaparecida)
4. [Cuenta de desarrollador](#4-cuenta-de-desarrollador)
5. [Preparar el proyecto](#5-preparar-el-proyecto)
6. [Firma de la app](#6-firma-de-la-app)
7. [Generar el paquete (AAB)](#7-generar-el-paquete-aab)
8. [Crear la app en Play Console](#8-crear-la-app-en-play-console)
9. [Contenido de la app (declaraciones)](#9-contenido-de-la-app-declaraciones)
10. [Ficha de Play Store](#10-ficha-de-play-store)
11. [Soporte para Android TV](#11-soporte-para-android-tv)
12. [Pruebas y publicación](#12-pruebas-y-publicación)
13. [Actualizaciones posteriores](#13-actualizaciones-posteriores)
14. [Lista de comprobación](#14-lista-de-comprobación)

## 1. Estado actual del proyecto

| Aspecto | Hoy | Para Google Play |
|---|---|---|
| Identificador (`applicationId`) | `edu.millanet.zowi` | Ya es propio (antes `com.bq.zowi`); ver [sección 2](#2-antes-de-empezar-decisiones-que-no-se-pueden-deshacer) |
| `versionCode` / `versionName` | 587 / 1.9.x | Vale; el `versionCode` solo puede subir |
| `minSdkVersion` | 23 (Android 6.0; antes 21) | Vale |
| `targetSdkVersion` | 34 | Google exige un nivel reciente a las apps nuevas (35 desde el 31 de agosto de 2025; puede haber subido). Hay que subirlo y probar |
| Firma | Solo firma de depuración | Falta una clave de subida y la configuración de firma de release |
| Formato | APK de debug (`scripts/release.sh`) | Google Play exige **AAB** (Android App Bundle) en apps nuevas |
| Analíticas | Adobe Analytics eliminado (`NO_ANALYTICS.md`) | Bien |
| Informes de fallos | **Bugsnag sigue activo con la clave de la empresa original** (`bugsnag_api_key`) | Quitarlo o sustituirlo por una cuenta propia; ver [sección 3](#3-derechos-de-autor-código-decompilado-y-empresa-desaparecida) |
| Código fuente | Procede de **decompilar** el APK original (152 archivos con marcas `JADX`) | Es el mayor riesgo legal; ver [sección 3](#3-derechos-de-autor-código-decompilado-y-empresa-desaparecida) |
| Licencia | No hay archivo `LICENSE` | Hay que decidirla (sección 3) |
| Android TV | Icono, banner y navegación con cruceta (`SMART_TV.md`) | Falta revisar los requisitos de calidad de TV |
| Política de privacidad | No hay | Obligatoria |

## 2. Antes de empezar: decisiones que no se pueden deshacer

**El identificador de la app.** El identificador `com.bq.zowi` es el de la app original de BQ. Este
proyecto es un fork mantenido por otra persona, así que **no puede publicarse con ese identificador**:
pertenece a otra cuenta de desarrollador y Play no permite repetirlo. **Ya está cambiado a `edu.millanet.zowi`** (2026-12-08). Una vez publicada la app, el identificador no se puede cambiar nunca.

Cambiarlo toca:

- `applicationId` en `app/build.gradle`. El `namespace` y los paquetes Java también pasaron de `com.bq.zowi` a
  `edu.millanet.zowi` (aunque `applicationId` y paquete son independientes).
- Cualquier sitio que lo use por nombre: `APP_ID` en `run_app.sh`, los comandos `adb` de esta
  documentación y los `FileProvider`/`authorities` del manifiesto, si los hay.
- Los datos de quien ya tenga instalada la versión actual: es otra app distinta, no una actualización.

**Nombre y marca.** «Zowi» es un robot de BQ, y el código y los gráficos son de ese proyecto. Antes de
publicar, confirma que la licencia de los recursos (`ZOWI_ROBOTICS.md`) permite distribuirlos, que el
nombre de la ficha no hace pensar que la app es oficial de BQ y que los iconos, imágenes y textos
son redistribuibles (ver [sección 3](#3-derechos-de-autor-código-decompilado-y-empresa-desaparecida)).
Google retira apps por suplantación de marca y por infracción de copyright.

**Público infantil.** La app está pensada para niños. Si el público objetivo incluye menores de 13
años, se aplica la política de **Familias** de Google Play (anuncios, datos, permisos y contenido más
restringidos). Es mejor decidirlo ahora: cambiarlo después obliga a revisar toda la ficha.

## 3. Derechos de autor: código decompilado y empresa desaparecida

> Esto es una guía técnica, no asesoramiento legal. Antes de publicar, consulta con un abogado de
> propiedad intelectual: cuesta mucho menos que perder la cuenta de desarrollador.

### 3.1. La situación

- **El código no es el original.** 152 archivos llevan la marca `JADX INFO`: salen de decompilar el APK
  publicado de la app original, no de su código fuente. Decompilar no cambia quién es el titular: el
  resultado sigue siendo una obra derivada de la original y la licencia de uso del APK no autoriza a
  redistribuirlo ni a publicarlo con otro nombre.
- **No hay licencia.** El repositorio no tiene `LICENSE`. Sin licencia, el código no es abierto: nadie
  (tampoco el propio proyecto) tiene derecho a copiarlo o redistribuirlo.
- **Pueden existir varios titulares.** El paquete es `com.bq...` (BQ), y el código eliminado de
  analíticas apuntaba a servidores de RTVE (`NO_ANALYTICS.md`). Hay que averiguar quién encargó,
  desarrolló y posee la app, los gráficos, los sonidos y los textos.
- **Que la empresa quebrara no extingue los derechos.** Los derechos de autor son parte de su
  patrimonio: los gestiona la administración concursal o pasan a quien compró los activos de la
  empresa. Un comprador o un cesionario puede reclamar años después. Los derechos patrimoniales
  duran décadas (en la UE, la vida del autor más 70 años, o 70 años desde la publicación para obras
  de personas jurídicas; confírmalo para el caso concreto). No existe el abandono legal de una obra.
- **Cómo llegaría una reclamación.** No hace falta que la empresa original la presente. Cualquiera que
  se diga titular puede enviar una denuncia por copyright a Google (DMCA o formulario de la política de
  propiedad intelectual). Play retira la app y, si se repite, suspende la cuenta de desarrollador, con
  todas sus apps. Es el riesgo real para este proyecto.
- **La decompilación no te ampara.** La Directiva europea de programas de ordenador (2009/24/CE, art. 6)
  solo permite decompilar para lograr la interoperabilidad con otro programa independiente, y no
  permite crear ni distribuir un programa sustancialmente similar al decompilado.

### 3.2. Qué corregir

De más a menos importante:

| # | Qué | Cómo |
|---|---|---|
| 1 | **Titulares y permiso** | Averigua quién tiene hoy los derechos de BQ (Mundo Reader, S.L.), de RTVE y de otros que participaran: Registro Mercantil, administración concursal, comprador de los activos. Pide una licencia o cesión **por escrito** que cubra código, gráficos, sonidos y textos. Es la vía más sólida y evita reescribirlo todo. |
| 2 | **Código fuente** | Si no hay permiso, reescribe la app en limpio (*clean room*): quien escribe no copia el código decompilado, solo parte de una descripción del comportamiento (`VIEWS.md`, `ARCHITECTURE.md`). Hazlo por módulos y lleva un registro de qué es nuevo. `zowi-core` (Kotlin), `zowi-cli` y las clases de Smart TV ya son trabajo propio: documéntalo con el historial de git. Quitar las marcas `JADX` no arregla nada ni debe usarse para ocultar el origen. |
| 3 | **Gráficos, sonidos, animaciones y textos** | Son lo más fácil de reconocer y reclamar (imágenes de Zowi, iconos de proyectos, mejillas y bocas, logros, voz, traducciones, `assets/projects/*.json`). Haz un inventario con la autoría y sustitúyelos por obra propia o con licencia libre compatible (CC0, CC BY), conservando la prueba de la licencia. |
| 4 | **Marcas y nombre** | «Zowi», «bq» y «Bitbloq» son marcas de terceros. Usa un nombre propio para la app y para el paquete (sección 2), sin logos de BQ, y di en la ficha que es una app independiente, no oficial, «compatible con el robot Zowi». Eso es un uso descriptivo, no una afiliación. |
| 5 | **Firmware (`.hex`)** | Los `ZOWI_*_v2.hex` de `assets/` son binarios de firmware. BQ publicó el firmware y las librerías de Zowi como código abierto en GitHub; confirma qué licencia tiene cada pieza y cúmplela (avisos, y el código fuente si es GPL). Si no puedes acreditar la licencia de un `.hex`, no lo incluyas. |
| 6 | **Servicios del titular** | **Bugsnag** envía hoy los fallos a la cuenta de la empresa original (`bugsnag_api_key` en `strings.xml`): es un servicio ajeno y además un tratamiento de datos de niños. Quítalo, o usa una cuenta propia y decláralo. Revisa que no queden más direcciones ni claves de la empresa (`gtm_analytics`, `AndroidCoreKitonNetworkController`). |
| 7 | **Licencias de terceros** | Las dependencias (androidx, Material, advrecyclerview, Retrofit, RxJava, Gson, Kotlin) tienen licencias que exigen conservar sus avisos. Añade un `NOTICE` y una pantalla de «Licencias de código abierto» con ellos. |
| 8 | **Licencia propia y avisos** | Añade `LICENSE` para lo que sea realmente tuyo, y un `NOTICE` o apartado del `README` que diga qué partes son derivadas, de dónde vienen y que no hay afiliación con BQ ni RTVE. No te atribuyas autoría de lo ajeno. |
| 9 | **Procedencia** | Deja por escrito de qué APK y versión se decompiló, cuándo y quién. Si hay una disputa, demuestra buena fe. |
| 10 | **Respuesta a denuncias** | Ten un correo de contacto que se lea, y un plan: retirar rápido lo reclamado, responder a Google y, si es injusta, presentar una contranotificación. No ignores un aviso: el plazo es de pocos días. |

### 3.3. Opciones realistas

| Opción | Riesgo | Esfuerzo |
|---|---|---|
| A. Licencia o cesión del titular, más avisos y marca propia | Bajo | Medio (el trámite) |
| B. Reescritura limpia, recursos propios o libres, marca propia | Bajo | Alto |
| C. Publicar solo en GitHub, sin Play | Medio: el titular también puede reclamar ahí, pero no se pone en juego una cuenta | Ninguno |
| D. Publicar en Play tal cual está hoy | **Alto**: retirada y suspensión de la cuenta | Ninguno |

Lo recomendable es C mientras se hace A o B, y subir a Play solo cuando el inventario de código,
recursos y marcas esté limpio.

## 4. Cuenta de desarrollador

1. Entra en [play.google.com/console](https://play.google.com/console) con una cuenta de Google. Mejor
   una dedicada al proyecto que la personal.
2. Paga la cuota de registro (única, 25 USD).
3. Elige el tipo de cuenta:
   - **Personal**: la más sencilla. Pide verificar la identidad con un documento oficial y un
     teléfono y correo de contacto. Muestra públicamente el nombre del desarrollador y, en muchos
     casos, la dirección de contacto.
   - **Organización** (asociación, centro, empresa): exige un número D-U-N-S y una web de la
     organización. Oculta los datos personales del responsable.
4. Verifica el correo y el teléfono de contacto, y la identidad. Puede tardar varios días.
5. Si la cuenta es personal y se creó después de noviembre de 2023, Google exige una **prueba cerrada**
   con un mínimo de testers (12 en el momento de escribir esto) durante 14 días seguidos antes de pedir
   el acceso a producción. Las cuentas de organización no tienen esta condición.

## 5. Preparar el proyecto

### 5.1. Nivel de API

Sube `targetSdkVersion` y `compileSdkVersion` al que pida Google (35 o superior). Después prueba el
Bluetooth, los permisos y la vista en Android 15 y 16, porque cada nivel cambia comportamientos
(permisos de Bluetooth, pantalla completa, tamaño de página de memoria de 16 KB).

Si el proyecto lleva bibliotecas nativas (`.so`), han de estar alineadas a 16 KB y existir para
`arm64-v8a`. Revisa el resultado de `./gradlew :app:bundleRelease` y el informe de Play Console.

### 5.2. Permisos

Play pide justificar cada permiso sensible. Revisa `AndroidManifest.xml`:

- `BLUETOOTH_SCAN`: añade `android:usesPermissionFlags="neverForLocation"` si la app no deduce la
  ubicación a partir de los dispositivos encontrados. Así no hace falta declarar ubicación en Android 12+.
- `BLUETOOTH_CONNECT`: necesario para hablar con Zowi.
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`: limítalos con `android:maxSdkVersion="30"`. Solo
  hacen falta para buscar Bluetooth en Android 11 y anteriores.
- `BLUETOOTH_ADVERTISE`: la app no anuncia nada; quítalo si no se usa.
- `INTERNET` y `ACCESS_NETWORK_STATE`: comprueba para qué se usan (enlaces, descarga de proyectos).
  Si no hay tráfico de red propio, quítalos.

Cuantos menos permisos, menos formularios y menos riesgo de rechazo.

### 5.3. Política de privacidad

Es obligatoria aunque la app no recoja nada. Publícala en una URL pública y estable, por ejemplo una
página de GitHub Pages del repositorio. Debe decir, como mínimo:

- Qué datos se tratan. Los logros y el robot registrado se guardan en local. Los informes de fallos
  (Bugsnag, hoy activo) sí envían datos del dispositivo a un tercero: si se mantienen hay que
  declararlo; si se quitan, no.
- Para qué se piden Bluetooth y ubicación (buscar y conectar con el robot).
- Que no hay analíticas ni anuncios (y, si se mantienen, qué informes de fallos se envían y a quién).
- Cómo contactar con el responsable.

### 5.4. Ofuscación

`minifyEnabled` está en `false`. Para producción conviene activar R8 y probar a fondo (la app usa Gson
y reflexión, así que hacen falta reglas de conservación en `proguard-rules.pro`). Si no hay tiempo de
probarlo, déjalo desactivado: es válido.

## 6. Firma de la app

Play usa dos claves:

- **Clave de subida** (*upload key*): la tuya. Firma el AAB que subes.
- **Clave de firma de la app**: la custodia Google (*Play App Signing*, obligatorio en apps nuevas) y
  es la que firma el APK final que reciben los usuarios.

Crea la clave de subida y **guárdala fuera del repositorio**, con una copia de seguridad cifrada:

```
keytool -genkeypair -v -keystore ~/zowi-upload.jks -alias upload \
        -keyalg RSA -keysize 4096 -validity 10000
```

Si pierdes la clave de subida se puede restablecer pidiéndoselo a Google, pero tarda días.

Configúrala en `app/build.gradle` sin escribir contraseñas en el archivo:

```groovy
android {
    signingConfigs {
        release {
            storeFile file(System.getenv("ZOWI_KEYSTORE") ?: "release.jks")
            storePassword System.getenv("ZOWI_KEYSTORE_PASSWORD")
            keyAlias System.getenv("ZOWI_KEY_ALIAS") ?: "upload"
            keyPassword System.getenv("ZOWI_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
        }
    }
}
```

Añade `*.jks` y `*.keystore` a `.gitignore`. No subas nunca la clave ni sus contraseñas.

## 7. Generar el paquete (AAB)

```
export ZOWI_KEYSTORE=~/zowi-upload.jks
export ZOWI_KEYSTORE_PASSWORD=...
export ZOWI_KEY_PASSWORD=...
./gradlew :app:bundleRelease
```

El resultado queda en `app/build/outputs/bundle/release/app-release.aab`. Para probarlo en un móvil
antes de subirlo, genera los APK con `bundletool`:

```
bundletool build-apks --bundle=app-release.aab --output=zowi.apks --ks=~/zowi-upload.jks --ks-key-alias=upload
bundletool install-apks --apks=zowi.apks
```

`scripts/release.sh` sigue generando el APK de debug para pruebas en GitHub. Para Play, añade un paso
(o un script aparte) que ejecute `bundleRelease` y copie el AAB; el `versionCode` ya lo gestiona el script.

## 8. Crear la app en Play Console

1. **Crear app**: nombre, idioma predeterminado, tipo (**App**), gratuita o de pago (una app gratuita
   no puede pasar a ser de pago más adelante), y aceptar las declaraciones de política y de
   exportación.
2. En **Panel** aparece la lista de tareas pendientes. Hay que completarlas todas antes de publicar:
   las secciones 9 y 10 de esta guía las recorren.
3. En **Integridad de la app → Firma de la app**, acepta *Play App Signing* en la primera subida.
4. Sube el AAB en la pista de pruebas internas, cerradas o producción (sección 12).

## 9. Contenido de la app (declaraciones)

En **Política → Contenido de la app** hay que rellenar:

| Declaración | Qué poner en ZowiApp |
|---|---|
| Política de privacidad | URL pública (sección 5.3) |
| Anuncios | No contiene anuncios |
| Acceso a la app | Acceso libre: no hay cuentas ni inicio de sesión. Se puede abrir sin robot (modo demostración) |
| Clasificación de contenido | Cuestionario IARC: educativa, sin violencia, sin compras ni contenido de usuarios |
| Público objetivo y contenido | Rango de edades. Si incluye menores de 13, aplica la política de Familias |
| Seguridad de los datos | Sin Bugsnag ni red propia: «No se recopila ningún dato». Con Bugsnag: declara los registros de fallos y datos de diagnóstico del dispositivo, enviados a un tercero |
| Aplicaciones de noticias, COVID-19, gobierno, finanzas, salud | No aplican |
| ID de publicidad | La app no lo usa |
| Funciones de ubicación y Bluetooth | Si queda algún permiso de ubicación, explica que solo sirve para buscar el robot |

Si se marca el público infantil, Google comprueba que no haya SDK no autorizados (analíticas,
publicidad). Esta app no incluye publicidad, pero sí Bugsnag (informes de fallos): hay que quitarlo o comprobar que Google lo admite para público infantil.

## 10. Ficha de Play Store

Se prepara en **Crecer → Presencia en Play Store → Ficha principal**, una por idioma. La app está
traducida a es, ca, en, fr, bg, de, it, pt y ru; basta con empezar por los idiomas que se vayan a
mantener.

| Elemento | Requisito |
|---|---|
| Título | Hasta 30 caracteres, sin palabras que suplanten marcas |
| Descripción breve | Hasta 80 caracteres |
| Descripción completa | Hasta 4000 caracteres: qué hace, que requiere un robot Zowi, que funciona sin él en modo demostración |
| Icono | PNG de 512 × 512 px, hasta 1 MB |
| Gráfico de funciones | JPG o PNG de 1024 × 500 px |
| Capturas de móvil | Mínimo 2, relación 16:9 o 9:16, lado entre 320 y 3840 px |
| Capturas de tablet de 7 y 10 pulgadas | Recomendadas |
| Capturas y banner de TV | 1920 × 1080 px y un banner de 1280 × 720 px, si se publica para Android TV |
| Categoría | Educación (o Educación → Robótica/Programación si se ofrece) |
| Contacto | Correo público, web y teléfono opcional |

Las capturas deben mostrar la app real; no se admiten imágenes engañosas.

## 11. Soporte para Android TV

Para que Play enseñe la app en televisores, el manifiesto ya declara el actor `LEANBACK_LAUNCHER`, el
banner y que la pantalla táctil no es obligatoria (`SMART_TV.md`). Además:

- Marca la casilla de **factor de forma de TV** en *Presentación → Factores de forma* y sube las
  capturas y el banner de TV.
- Cumple los [requisitos de calidad de apps para TV](https://developer.android.com/docs/quality-guidelines/tv-app-quality):
  se maneja entera con el mando, no se queda sin foco en ninguna pantalla y respeta la seguridad de
  zona de pantalla.
- Hasta que la app compruebe todas las pantallas con un mando real, puede publicarse solo para móvil y
  tablet y activar la TV más tarde.
- Un televisor no suele tener Bluetooth ni navegador; las funciones que los necesitan (conectar con
  el robot, abrir enlaces) deben fallar con un mensaje claro.

## 12. Pruebas y publicación

Pistas de lanzamiento, de menos a más público:

1. **Pruebas internas**: hasta 100 testers por correo, disponible en minutos. Úsala para probar la
   instalación desde Play y la firma.
2. **Pruebas cerradas**: lista de testers o grupo de Google. Es la pista que hay que completar con los
   testers mínimos si la cuenta es personal (sección 4).
3. **Pruebas abiertas**: cualquiera puede unirse.
4. **Producción**: publicada para todos, o por porcentaje de usuarios.

Cada lanzamiento lleva notas de versión por idioma (se pueden tomar del `CHANGELOG.md`). Después de
enviarla a revisión, Google tarda desde unas horas hasta unos días; las apps nuevas y las de público
infantil se revisan con más cuidado. El estado y los motivos de un rechazo se ven en **Panel →
Resumen de la publicación**, y el correo de contacto recibe el aviso.

## 13. Actualizaciones posteriores

- Sube el `versionCode` en cada AAB (ya lo hace `scripts/release.sh`). Nunca se puede repetir ni bajar.
- Mantén `targetSdkVersion` al día: si lo dejas atrás, Google oculta la app a los móviles con Android
  nuevo y acaba retirándola.
- Revisa cada año las declaraciones de contenido, seguridad de los datos y política de privacidad.
- Usa los despliegues escalonados (por porcentaje) y vigila **Calidad → Android vitals** para ver cierres
  y bloqueos (ANR).
- Guarda siempre la clave de subida y su copia de seguridad.

## 14. Lista de comprobación

- [X] Identificador propio elegido: `edu.millanet.zowi`.
- [ ] Titulares localizados y permiso o cesión por escrito, o código y recursos reescritos (sección 3).
- [ ] Nombre y marcas de terceros retirados; aviso de «no afiliado».
- [ ] Bugsnag con la clave original quitado o sustituido.
- [ ] `LICENSE`, `NOTICE` y pantalla de licencias de terceros añadidos.
- [ ] Cuenta de desarrollador creada, pagada y verificada.
- [ ] `targetSdkVersion` y `compileSdkVersion` al nivel exigido; app probada en esa versión.
- [ ] Permisos reducidos al mínimo (sección 5.2).
- [ ] Política de privacidad publicada en una URL.
- [ ] Clave de subida creada, fuera del repositorio y con copia de seguridad.
- [ ] `signingConfigs.release` configurado con variables de entorno.
- [ ] `./gradlew :app:bundleRelease` genera el AAB y se ha probado con `bundletool`.
- [ ] App creada en Play Console y *Play App Signing* aceptado.
- [ ] Declaraciones de contenido completas (sección 9).
- [ ] Ficha con textos, icono, gráfico de funciones y capturas.
- [ ] Prueba interna superada; prueba cerrada hecha si la cuenta es personal.
- [ ] Notas de versión escritas.
- [ ] Enviada a revisión.
