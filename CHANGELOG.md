# Changelog

Todas las versiones notables de BlueBl (Android).

## [0.4.1] — 2026-12-26

### Cambiado

- **Menciones sin etiqueta extra.** La burbuja mencionada se sigue resaltando
  con borde y fondo coral y el `@apodo` del mensaje lo explica, pero se quitó
  la chapita «te mencionó» y la notificación de fondo vuelve a mostrar solo
  el nombre del remitente. En la terminal `bluebl` 0.3.1 la línea mencionada
  se resalta en color de acento y negrita, sin el rótulo «te mencionó».
- **Ajustes a pantalla completa.** La cabecera de Ajustes ahora llega hasta
  arriba igual que el chat (mismos insets que la pantalla principal), sin la
  franja negra sobre el degradado.
- **Selector de emotes de texto.** La carita de la barra de mensajes abre un
  selector de emotes de texto reales (`uwu`, `owo`, `:)`, `:3`, kaomoji, etc.),
  sin emojis gráficos, y al tocar uno lo inserta en el mensaje. Los comandos
  siguen escribiéndose con `/`, con sugerencias al escribir y el catálogo en
  Ajustes → «Ayuda y comandos»; se retiró la hoja «Atajos del chat» y sus
  chapitas *Botón* / *Solo texto*.
- **Textos de ayuda al día:** la leyenda de la malla ya explica que las
  menciones con `@apodo` y los privados cifrados están disponibles.
- Versión 0.4.1 (`versionCode 10`).

## [0.4.0] — 2026-12-25

### Añadido

- **Privados cifrados de extremo a extremo, solo a alcance directo.** Abre
  el perfil de alguien en «Personas cerca» y pulsa **Privado** (o escribe
  `/dm APODO`): se abre una conversación privada por persona, con historial
  propio, banner «Privado con …» e indicador de enlace directo.
  - Cifrado real con X25519 (claves Noise de identidad) + HKDF-SHA256 +
    ChaCha20-Poly1305, sobre versionado con nonce aleatorio de 12 bytes y
    AAD que liga versión, emisor, destinatario y timestamp.
  - Cada paquete va firmado con Ed25519 y dirigido al peer ID del
    destinatario con TTL 1: se envía **solo** por el enlace BLE directo con
    esa persona, nunca se difunde ni se reenvía por la malla. Sin enlace
    directo no se puede enviar (y se avisa en el chat).
  - Capacidad anunciada en el TLV `capabilities` del `ANNOUNCE`; si la otra
    app aún no la declara, se avisa en vez de mandar un mensaje que no podría
    leer.
  - Burbujas privadas con candado, «Privados recientes» en Personas cerca,
    borrado y bloqueo por hilo (sin tocar los demás chats), y notificación
    «Remitente · privado» cuya respuesta rápida contesta en el hilo correcto.
- **Comandos `/dm APODO` y `/general`** en el catálogo de ayuda y en las
  sugerencias al escribir `/`.
- **Terminal `bluebl` 0.3.0:** hilos privados con `/dm APODO` (o Intro sobre
  un par en Pares), `/general` o Esc para volver, envío solo por enlace
  directo (`NetCommand::SendDirect`), cifrado y verificación idénticos a
  Android, y fixtures cruzados Kotlin↔Rust del sobre cifrado y del paquete
  dirigido firmado.

### Cambiado

- La papelera y `/clear` borran solo la conversación abierta (`#general` o
  el privado activo), y la confirmación lo dice con el nombre del hilo.
- La respuesta rápida de notificaciones escribe en el hilo del mensaje
  original (antes siempre iba a `#general`).
- Versión 0.4.0 (`versionCode 9`).
## [0.3.0] — 2026-12-25

### Añadido

- **Menciones con `@apodo`.** Escribe `@` seguido del apodo de alguien que
  esté en la malla (sin distinguir mayúsculas) y el mensaje viaja como
  `ChatMessage` binario con la lista `mentions`; si no mencionas a nadie
  activo, se envía como texto plano de siempre.
- **Aviso de mención.** Cuando un mensaje te menciona, su burbuja se resalta
  con el borde coral y la chapita **«te mencionó»**, y la notificación de
  fondo lleva ese mismo texto (`Remitente · te mencionó`). Los avisos
  normales siguen igual.
- **Persistencia de la marca de mención** en el historial local, compatible
  con los historiales anteriores.
- **Terminal `bluebl` 0.2.0:** también resalta las menciones recibidas
  («te mencionó») y envía `@apodo` como `ChatMessage` binario, con un
  fixture cruzado Kotlin↔Rust para verificar el mismo formato por el aire.

### Cambiado

- Versión 0.3.0 (`versionCode 8`).

## [0.2.5] — 2026-12-25

### Añadido

- **Bienvenida de apodo en el primer arranque.** Las instalaciones nuevas ven
  una hoja de bienvenida con un apodo sugerido a partir del modelo del teléfono
  más un sufijo corto al azar (por ejemplo `tecno-kj6-hy`), editable y con
  botón de dado «Otro al azar». Quien ya usaba BlueBl no repite la bienvenida.
  El apodo se guarda junto con el resto de ajustes y se puede cambiar luego con
  `/nick`.
- **Botón de atajos en el chat.** Una carita dentro del campo de texto abre la
  hoja «Atajos del chat» con botones para `/me` (con su dialoguito para
  escribir la acción), `/who`, `/fp`, `/salud`, `/nodo`, `/theme` y `/help`.
- **Ajustes → «Ayuda y comandos».** Nueva sección raíz con la leyenda de cómo
  funciona la malla y el catálogo completo de comandos agrupado en *Conversar*,
  *Malla*, *Apariencia* y *Chat*, con chapitas «Botón» o «Solo texto».
- **Catálogo único de comandos.** La ayuda, las sugerencias al escribir `/`, la
  hoja de atajos y la sección de Ajustes salen de la misma fuente
  (`CommandSpec`), así que no se desincronizan.

### Cambiado

- La hoja de ayuda ahora se llama **«Comandos del chat»** y muestra los
  comandos agrupados por categoría.
- «Atajos de teclado» salió de *Diagnóstico y atajos*: ahora vive como entrada
  raíz «Ayuda y comandos» en Ajustes.
- Versión 0.2.5 (`versionCode 7`).

## [0.2.4] — 2026-12-25

### Añadido

- **Nueva identidad coral y tema por defecto «La Red».** Logo coral
  redondeado con símbolo oscuro en el icono adaptativo, los mipmaps legacy,
  la cabecera, el splash y la notificación. El tema oscuro coral **La Red**
  pasa a ser el predeterminado.
- **Pantalla completa real.** BlueBl oculta la barra de estado del sistema
  (hora, batería e iconos); deslizando desde arriba se muestra temporalmente.
- **Estado vacío temático.** Nueva ilustración dinámica con ondas de radio,
  burbujas coral-naranja y el logo, adaptada a la paleta del tema activo.
- **Fotos de presentación** en `docs/presentacion/` (presentación,
  personalización, privacidad y temas), enlazadas desde el README.
- **Kit de Play renovado:** icono 512×512 y gráfico de funciones 1024×500 con
  la marca coral, y capturas de tienda con el tema La Red.

### Cambiado

- **Migración única del tema por defecto:** los ajustes que tenían
  `whatsapp-dia` pasan una sola vez a `la-red`; si después se elige WhatsApp
  Día a mano, se respeta.
- Ventana y splash oscuros (`#100606`) también en Android 12+.
- Versión 0.2.4 (`versionCode 6`).

## [0.2.3] — 2026-12-22

### Cambiado

- **Emparejamiento QR retirado por completo.** Se eliminó la opción de mostrar/escanear QR y el flujo de cámara para hacerlo más simple y privado.
- **Sin permiso de cámara.** BlueBl ya no solicita `CAMERA` ni incluye dependencias de CameraX/ZXing.
- **Verificación por huella digital.** La confirmación de contactos se mantiene con `/fp` y `/accept`, comparando la huella en pantalla.
- Capturas de tienda renovadas con bandas de presentación para Play Store.

## [0.2.2] — 2026-12-21

### Añadido

- **Bloquear o silenciar contactos.** Mantén pulsado un mensaje o toca un
  dispositivo en «Personas cerca» para bloquearlo; sus mensajes se ocultan del
  chat y no generan notificaciones. Persistente y reversible desde Ajustes →
  «Contactos bloqueados».
- **Política de privacidad** en `docs/privacy.html` (publicada en GitHub Pages)
  y accesible desde Ajustes.
- **Kit de Google Play:** `docs/play/PLAY-STORE.md` (guía paso a paso) y
  `docs/play/listing-es.md` (fichas, Data Safety, IARC, servicio en primer
  plano), más assets de tienda (ícono 512×512, gráfico 1024×500 y capturas).
- El CI compila y guarda el Android App Bundle (`bundleRelease`) en cada tag.

### Cambiado

- Se eliminó el permiso restringido `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`:
  el botón de batería abre ahora la lista del sistema para que elijas BlueBl.
- `android:allowBackup="false"` para que Android no respalde claves ni
  historial en la nube.
- `./gradlew :app:bundleRelease` disponible para el `.aab` de Play.
- Versión 0.2.2 (`versionCode 4`).

### Corregido

- El propio dispositivo ya no aparece como contacto en «Personas cerca» cuando
  su anuncio vuelve por la malla.
- Al reabrir la app con historial guardado, el aviso «Chat sin internet listo»
  ya no queda al final de la conversación.
- Cuando un contacto vuelve a aparecer con su apodo, los mensajes antiguos que
  mostraban solo su id se actualizan al nombre real.

## [0.2.1] — 2026-12-21

### Añadido

- **Borrar conversación con un toque.** Nuevo botón de papelera en la barra del
  chat y opción «Borrar conversación» en Ajustes, con diálogo de confirmación,
  para vaciar `#general` y su historial cuando la conversación está muy llena.
  El comando `/clear` sigue disponible.
- El borrado invalida cualquier guardado en curso para que un mensaje que
  llegue justo en ese momento no haga reaparecer el historial anterior.

## [0.2.0] — 2026-12-21

### Añadido

- **Emparejamiento QR real.** Porte del `pairing.rs` de BlueBl de terminal: URLs
  `bitchat://verify?v=1&noise=…&sign=…&nick=…&ts=…&nonce=…&sig=…` firmadas con
  Ed25519, ventana de validez de ±5 minutos y nonce aleatorio de 16 bytes.
  La app genera su QR (ZXing) y lo escanea con CameraX + ZXing, sin enviar nada
  a ningún servidor.
- **Contactos verificados (★).** `/accept APODO` o escanear el QR marca a un
  contacto como verificado; la marca aparece en Pares y en las burbujas y
  persiste entre reinicios.
- **Huellas digitales.** `/fp` muestra tu huella SHA-256 en formato 4×4 y
  `/fp APODO` la de alguien cercano, para compararlas en voz alta.
- **Historial persistente.** Los mensajes de `#general` se guardan en
  `filesDir/chat_history.ndjson` (máx. 500 líneas) y reaparecen al abrir la app
  o tras cerrarla por completo.
- **Notificaciones con respuesta rápida.** Aviso de mensajes nuevos cuando la
  app está en segundo plano, con acción *Responder* que abre BlueBl y envía el
  texto escrito sin salir de la notificación.
- **Salud de la malla (`/salud`).** Panel con estado de anuncio/escaneo,
  enlaces GATT, paquetes recibidos/enviados/reenviados, TTL máximo visto y
  contadores de reconexión, más botón para reintentar la radio.
- **Reconexión con backoff exponencial.** Los reintentos pasan de 2,5 s a 5,
  10, 20 y 40 s y se reinician al conectar, en vez de insistir cada 2,5 s.
- **Búsqueda en el chat.** Filtro por texto con resaltado de coincidencias y
  contador de resultados; se abre con la lupa y se cierra con atrás.
- **Acciones sobre un mensaje.** Mantén pulsada una burbuja para citarla y
  responder o copiar su texto.
- **Ajuste «Enviar con Enter».** Elige si Intro envía el mensaje o hace salto
  de línea (por defecto envía).
- **Modo nodo visible en el chat** (`/nodo`) con su servicio en primer plano.

### Cambiado

- **Nuevo identificador de paquete:** `com.l3ib0r.bluebl` (antes
  `com.aistudio.bluebl.k7m9qx`). Es una app distinta para Android: hay que
  desinstalar la versión anterior antes de instalar esta.
- `versionCode` 2 y `versionName` 0.2.0.
- README con las funciones reales y compilación con `./gradlew`.
- Firma de release propia (`keystore.properties` local, fuera de git).

### Corregido

- El atajo de búsqueda enfoca el campo automáticamente y el botón Atrás cierra
  la búsqueda antes de cambiar de pestaña.
- El chat se desplaza hasta el final real de la última burbuja.
- La respuesta desde la notificación abre la actividad mediante
  `PendingIntent.getActivity` (el trampolín de broadcast estaba bloqueado por
  Android 10+).

## [0.1.0] — 2026-12-20

- Primera versión: chat BLE en malla, identidad Ed25519/X25519, `#general`,
  42 temas, densidades, modo nodo y comandos básicos.
