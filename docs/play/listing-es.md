# Ficha de Google Play — textos listos

## Nombre de la app (máx. 30 caracteres)

`BlueBl` (6)

Alternativa descriptiva: `BlueBl — Chat sin internet` (27)

## Descripción corta (máx. 80 caracteres)

`Chat por Bluetooth sin internet, sin cuentas y sin servidores.` (59)

## Descripción larga (máx. 4000 caracteres)

```
BlueBl es un chat que funciona sin internet.

Habla con las personas que tienes cerca por Bluetooth Low Energy (malla BLE): sin WiFi, sin datos móviles, sin cuentas y sin servidores. Enciende la malla y, cuando otro dispositivo con BlueBl esté a pocos metros, aparecerá en «Personas cerca» y podrás conversar en #general.

CÓMO FUNCIONA
• Malla real: cada dispositivo reenvía los mensajes mientras les queda tiempo de vida (TTL), así la conversación puede llegar un poco más lejos.
• Sin internet: la app no pide permiso de red. Nada de tus mensajes sale de tu dispositivo ni pasa por la nube.
• Identidad local: tus claves Ed25519/X25519 se generan en tu teléfono y nunca se suben a ningún lado.
• Cifrado y firmas: mensajes firmados y compatibilidad con el protocolo abierto de malla BlueBl.

FUNCIONES
• Chat en #general con comandos rápidos (/nick, /me, /who, /peers, /help y más).
• Huellas digitales SHA-256 con /fp y /accept para verificar contactos cercanos (★), sin cámara ni QR.
• Historial persistente: tus últimos mensajes siguen ahí al reabrir la app.
• Notificaciones con respuesta rápida: contesta desde la notificación sin entrar a la app.
• Búsqueda en el chat con resaltado y acciones para citar, responder o copiar un mensaje.
• Borrar conversación con un toque y bloquear o silenciar contactos cuando quieras.
• Panel «Salud de la malla»: enlaces, paquetes enviados/recibidos/reenviados, TTL y reconexiones.
• Modo nodo visible: mantiene la malla activa en segundo plano con una notificación persistente que puedes apagar.
• 50 temas, fondos, tamaño de letra y diseño adaptado a tablet. Tema oscuro coral La Red por defecto, con logo coral y pantalla completa sin barra de estado.

PRIVACIDAD
BlueBl no recolecta datos, no tiene anuncios ni rastreadores y no requiere registro. El historial, las claves y los ajustes se quedan solo en tu teléfono; al desinstalar la app se borran. No usa cámara. El Bluetooth se usa solo para la malla cercana.

Política de privacidad: https://l3ib0r.github.io/Bluebl-Android/privacy.html
Código fuente (MIT): https://github.com/L3IB0R/Bluebl-Android

BlueBl es una implementación independiente y no está afiliada a otras apps de malla por Bluetooth.
```

## Notas de la versión (máx. 500 caracteres)

```
Nueva marca coral y tema La Red por defecto, pantalla completa sin barra de estado, nuevo estado vacío ilustrado y logo en cabecera, icono y notificaciones. Mantiene el chat por Bluetooth sin internet, huellas digitales, historial, búsqueda, bloqueo de contactos y salud de la malla.
```

## Categoría y etiquetas

- **Categoría:** Comunicación
- **Etiquetas sugeridas:** mensajería, Bluetooth, privacidad, sin internet
- **Público objetivo:** 13 años o más (no diseñada para niños)
- **Anuncios:** no
- **Compras dentro de la app:** no
- **Acceso:** todas las funciones disponibles sin iniciar sesión

## Textos para los formularios de Play Console

### Seguridad de los datos (Data safety)

- ¿Tu app recopila o comparte datos de usuario? **No.**
- ¿Los datos están cifrados en tránsito? No aplica (no se recopilan datos).
- ¿Pueden solicitarse datos para eliminar? **No aplica**; los datos locales se borran desde la app o al desinstalar.
- Cámara: no se usa ni se solicita.
- Historial/claves/ajustes: se procesan localmente y nunca salen del dispositivo.

### Servicio en primer plano (`connectedDevice`)

- **Tipo:** connectedDevice
- **Descripción:** BlueBl usa un servicio en primer plano para mantener activa la malla Bluetooth Low Energy (búsqueda, anuncio y reenvío de mensajes) cuando la app queda en segundo plano. El servicio muestra una notificación persistente con el estado «BlueBl · Malla Bluetooth activa» y un botón «Apagar» para detenerlo. El usuario lo inicia al activar la malla y lo puede detener en cualquier momento desde la notificación, desde el chat con `/nodo` o desde «Desconectar y salir».
- **Video sugerido (15–30 s):** abrir BlueBl → activar la malla → bajar la barra de notificaciones y mostrar «BlueBl · Malla Bluetooth activa» → pulsar «Apagar» y mostrar que la notificación desaparece.

### Clasificación de contenido (IARC)

- Interacción entre usuarios / contenido generado por usuarios: **Sí** (chat público `#general` entre dispositivos cercanos).
- El usuario puede bloquear contactos localmente, borrar la conversación y apagar la malla.
- Sin violencia, apuestas, drogas, contenido sexual ni compras.
- Clasificación esperada: **PEGI 12 / Teen** por interacción en línea no moderada centralmente.

### Acceso a la app

- ¿Requiere inicio de sesión? **No.** Todas las funciones están disponibles al abrir la app.

### Permisos sensibles / declaraciones

- `BLUETOOTH_SCAN` con `neverForLocation`: justificar como búsqueda de dispositivos BLE cercanos para la malla; no se usa para ubicación.
- `POST_NOTIFICATIONS`: avisos de mensajes y del servicio en primer plano.
- No se solicita `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`; la app solo abre los ajustes del sistema si el usuario quiere desactivar optimizaciones.

## Assets (en `docs/play/`)

- `icon-512.png` — ícono 512×512 PNG (32 bits, con transparencia si aplica).
- `feature-graphic-1024x500.png` — gráfico de funciones 1024×500.
- `screenshots/` — capturas reales del teléfono (mínimo 2, 9:16; se recomiendan 4–6).
- Opcional: capturas de tablet 7" y 10" para destacar el diseño dividido.

## Marca y atribución

- No usar «bitchat» en el título ni en la descripción corta. La interoperabilidad de protocolo se menciona solo de forma neutral.
- BlueBl es implementación independiente; el código es MIT y los créditos de protocolo están en el README del repositorio.
