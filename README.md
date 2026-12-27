# BlueBl (Android)

**Habla sin internet.** BlueBl es una aplicación nativa de Android (Kotlin + Jetpack Compose) para conversar por Bluetooth Low Energy (BLE) en malla con las personas que tienes cerca: sin WiFi, sin datos móviles y sin servidores.

Página web: **https://bluebl-app.surge.sh** · Política de privacidad: [docs/privacy.html](docs/privacy.html) (y en la web: <https://bluebl-app.surge.sh/privacy.html>).

## Características

- **Cero internet.** Transporte BLE dual (servidor GATT + anunciante periférico y escáner/cliente central) con los mismos UUIDs de servicio y característica que el protocolo BlueBl/bitchat.
- **Malla real (TTL + deduplicación).** Cada dispositivo reenvía los paquetes públicos de difusión que recibe mientras les quede TTL, deduplicando ecos por `(emisor, timestamp, payload)`.
- **Identidad y firmas Ed25519 + X25519.** Identidad persistente por dispositivo; el peer ID de 16 caracteres hex se deriva de los primeros 8 bytes del SHA-256 de la clave pública X25519 (Noise).
- **Compatibilidad de protocolo por el aire.** Cabeceras v1/v2, compresión raw-deflate con protección contra bombas deflate, padding PKCS#7 determinista (256/512/1024/2048 B), anuncios TLV y fragmentación/reensamblado de paquetes grandes.
- **Chat público `#general` y privados por persona.** Comandos estilo IRC (`/nick`, `/me`, `/who`, `/peers`, `/theme`, `/density`, `/clear`, `/deps`, `/fp`, `/accept`, `/nodo`, `/salud`, `/dm`, `/general`, `/help`).
- **Bienvenida de apodo.** En instalaciones nuevas, BlueBl propone un apodo a partir del modelo del teléfono con un sufijo al azar (editable y con dado para pedir otro) y lo guarda como nombre visible en la malla.
- **Emotes de texto.** La carita dentro de la barra de mensajes abre un selector de emotes de texto reales (`uwu`, `owo`, `:)`, `:3`, kaomoji, etc.), sin emojis gráficos, y los inserta en el mensaje. Los comandos se escriben con `/` (con sugerencias mientras escribes) y el catálogo agrupado completo está en Ajustes → «Ayuda y comandos», junto con la leyenda de la malla.
- **Menciones `@apodo`.** Menciona a alguien que esté en la malla (sin distinguir mayúsculas) y su burbuja se resalta con borde y fondo coral; el `@apodo` del mensaje lo explica. La notificación de fondo usa el aviso normal del remitente. Si no hay mención a alguien activo, el mensaje sigue viajando como texto plano.
- **Privados cifrados (solo alcance directo).** Toca a alguien en «Personas cerca» y pulsa **Privado** (o usa `/dm APODO`): un hilo privado por persona, cifrado de extremo a extremo con X25519 + HKDF-SHA256 + ChaCha20-Poly1305 y firmado con Ed25519. Cada paquete se dirige al peer ID del destinatario con TTL 1 y viaja **solo** por el enlace BLE directo: sin difusión, sin relevo y sin guardarse si no está cerca. La cabecera indica el estado del enlace, las burbujas privadas llevan candado y `/general` (o la flecha) vuelve al chat público; el historial, borrado y bloqueo son por hilo.
- **Huellas digitales para verificar contactos.** Compara huellas SHA-256 4x4 para confirmar la identidad de un dispositivo cercano y marcarlo como verificado (`★`) con `/fp` y `/accept`.
- **Historial persistente.** Los mensajes de `#general` y de cada privado sobreviven al cierre de la app (máx. 500 líneas, guardadas en el almacenamiento privado).
- **Borrar conversación.** Botón de papelera en el chat y opción «Borrar conversación» en Ajustes (con confirmación) para vaciar el hilo abierto (`#general` o el privado activo) y su historial; también con `/clear`.
- **Bloquear o silenciar contactos.** Mantén pulsado un mensaje o toca un dispositivo en «Personas cerca» para bloquearlo: sus mensajes se ocultan del chat y no generan notificaciones. Se gestiona y desbloquea desde Ajustes → «Contactos bloqueados».
- **Privacidad de verdad.** Sin permiso de internet, sin cuentas, sin analítica, sin anuncios y sin copias de seguridad en la nube (`allowBackup=false`). Política de privacidad en [docs/privacy.html](docs/privacy.html), publicada en [GitHub Pages](https://l3ib0r.github.io/Bluebl-Android/privacy.html).
- **Notificaciones con respuesta rápida.** Cuando la app está en segundo plano avisa de los mensajes nuevos y permite responder desde la propia notificación.
- **Salud de la malla (`/salud`).** Enlaces GATT, paquetes enviados/recibidos/reenviados, TTL máximo, reconexiones y último evento BLE, con reintento manual de la radio.
- **Búsqueda y acciones en el chat.** Filtro con resaltado de coincidencias; mantén pulsada una burbuja para citarla y responder o copiar su texto.
- **Reconexión con backoff exponencial.** Reintentos de 2,5 s a 40 s que se reinician al recuperar el enlace.
- **50 temas y 3 densidades.** Todos los temas organizados en cuatro categorías (*Base y accesibilidad*, *Terminales clásicos*, *Videojuegos*, *Cine*) y tres densidades (`compacto`, `cómodo`, `grande`) con persistencia local. El tema por defecto es **La Red** (oscuro coral), con migración única desde el antiguo WhatsApp Día.
- **Marca coral y pantalla completa.** Logo coral en el icono adaptativo, la cabecera, el splash, las notificaciones y el estado vacío. BlueBl oculta la barra de estado del sistema para aprovechar toda la pantalla; deslizando desde arriba se muestra temporalmente.
- **Modo nodo (repetidor).** Vista mínima de repetidor respaldada por un servicio en primer plano (`connectedDevice`) para mantener el reenvío de paquetes públicos en segundo plano.
- **Diseño adaptable.** Pantalla dividida (Pares + `#general`) en tablets y pantallas anchas (`≥ 720dp`) y pestañas compactas en teléfonos.

## Presentación

Fotos de referencia de la marca en [docs/presentacion/](docs/presentacion/):

| Presentación | Personalización | Privacidad | Temas |
| --- | --- | --- | --- |
| <img src="docs/presentacion/01-presentacion.jpeg" width="210" alt="BlueBl: chat por Bluetooth sin datos"> | <img src="docs/presentacion/02-personalizacion.jpeg" width="210" alt="BlueBl: personalización de fondos"> | <img src="docs/presentacion/03-privacidad.jpeg" width="210" alt="BlueBl: privacidad por diseño"> | <img src="docs/presentacion/04-temas.jpeg" width="210" alt="BlueBl: personalización y temas"> |

## Compilación y pruebas

Requiere JDK 21 y el SDK de Android 36 (`compileSdk 36`).

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Para firmar un release, crea `keystore.properties` en la raíz (ignorado por
git):

```properties
storeFile=/ruta/a/tu-keystore.jks
storePassword=…
keyAlias=…
keyPassword=…
```

y ejecuta `./gradlew :app:assembleRelease` para el APK o
`./gradlew :app:bundleRelease` para el Android App Bundle (`.aab`) que pide
Google Play. Sin ese archivo el build de release sale sin firmar.

La preparación para Google Play (textos de ficha, Data Safety, servicio en
primer plano, assets y guía paso a paso) vive en
[docs/play/PLAY-STORE.md](docs/play/PLAY-STORE.md) y
[docs/play/listing-es.md](docs/play/listing-es.md).

## Versión

La versión actual es **0.4.1** (`versionCode 10`). Consulta el
[CHANGELOG](CHANGELOG.md) para el detalle de cambios.

## Agradecimientos

- **[bitchat](https://github.com/permissionlesstech/bitchat)** (Swift) y **[bitchat-android](https://github.com/permissionlesstech/bitchat-android)** (Kotlin) — **inspiración** de este proyecto: el concepto de chat en malla por Bluetooth Low Energy sin internet, la estética de canal IRC (`#general`, `/nick`, `/me`, `/who`…), las cabeceras de paquete y los UUIDs de servicio/característica con los que BlueBl busca ser compatible por el aire. BlueBl es una reimplementación independiente, **no** un fork: no comparte código con ellos.
- **[apkExtractor](https://github.com/axxapy/apkExtractor)** (axxapy, MIT) — herramienta usada para **extraer el APK desde el dispositivo** y publicarlo con su nombre en los [releases](https://github.com/L3IB0R/Bluebl-Android/releases).

## Licencia

MIT
