# Guía para publicar BlueBl en Google Play

Todo el trabajo técnico está hecho en el repo. Lo único que falta cuando tengas los 25 USD es crear la cuenta de Play Console, subir el `.aab` y copiar los textos de la ficha.

## Antes de crear la cuenta

- Cuenta de Google Play Console (pago único de 25 USD) + verificación de identidad.
- Decide si será cuenta **personal** u **organización**. Si es personal y se creó después de noviembre de 2023, Play exige una **prueba cerrada con al menos 12 testers durante 14 días** (con testers apuntados de forma continua) antes de pedir acceso a producción. Si ya tienes una cuenta antigua u organización, este paso no aplica.
- Ten a mano la keystore de subida (`~/Android/keystores/bluebl-release.jks` + `keystore.properties`). Con **Play App Signing**, esa es tu *upload key*: la usas para firmar cada `.aab`; Google guarda la clave de firma final. Si algún día pierdes la upload key, se puede pedir reseteo desde Play Console.
- Ten lista la URL pública de la política de privacidad:
  `https://l3ib0r.github.io/Bluebl-Android/privacy.html`

## 1. Generar el App Bundle

En la raíz del repo:

```sh
./gradlew :app:bundleRelease
```

Sale en `app/build/outputs/bundle/release/app-release.aab`. El workflow de GitHub Actions también lo compila y lo guarda como artefacto `bluebl-release-aab` en cada tag `v*`.

Prueba local opcional del `.aab` en un móvil (con `bundletool`):

```sh
java -jar bundletool-all.jar build-apks --bundle app/build/outputs/bundle/release/app-release.aab \
  --output bluebl.apks --ks ~/Android/keystores/bluebl-release.jks --ks-key-alias bluebl --ks-pass pass:... --key-pass pass:...
java -jar bundletool-all.jar install-apks --apks bluebl.apks
```

## 2. Crear la ficha en Play Console

1. **Crear app:** nombre `BlueBl`, idioma predeterminado español (Chile), tipo «Aplicación», «Gratis». Las fotos de referencia de la marca están en `docs/presentacion/`.
2. **Configurar la app → Ficha de la tienda principal:**
   - Nombre: `BlueBl`
   - Descripción corta y larga: copiar de `docs/play/listing-es.md`.
   - Ícono 512×512: `docs/play/icon-512.png`.
   - Gráfico de funciones 1024×500: `docs/play/feature-graphic-1024x500.png`.
   - Capturas de teléfono: `docs/play/screenshots/` (mínimo 2).
   - Opcional: capturas de tablet.
3. **Política de privacidad:** pegar la URL de GitHub Pages.
4. **Acceso a la app:** todas las funciones disponibles sin inicio de sesión.
5. **Anuncios:** no contiene anuncios.
6. **Clasificación de contenido (IARC):** completar el cuestionario marcando interacción entre usuarios / contenido generado por usuarios; público objetivo 13+; sin violencia, apuestas, drogas ni contenido sexual.
7. **Seguridad de los datos:** responder «No» a recopilación y compartición de datos; explicar que historial, claves y ajustes se procesan solo en el dispositivo y que la app no usa cámara ni internet.
8. **Servicio en primer plano:** declarar tipo `connectedDevice` y pegar la descripción y el guion del video de `docs/play/listing-es.md`. Graba el video con el TECNO: activar la malla → mostrar la notificación persistente → pulsar «Apagar».
9. **Permisos sensibles:** si Play Console pregunta por Bluetooth, indicar que `BLUETOOTH_SCAN` usa `neverForLocation` y que la búsqueda BLE es para la malla cercana. La app **no** solicita el permiso de optimización de batería.
10. **Público objetivo y contenido:** app no dirigida a niños; seleccionar el grupo de edad 13+.

## 3. Subir la versión

1. **Producción → Crear versión nueva** (o **Prueba cerrada** si tu cuenta es personal nueva).
2. Subir `app-release.aab`.
3. Notas de la versión: copiar de `docs/play/listing-es.md`.
4. Activar **Play App Signing** cuando lo solicite.
5. Revisar advertencias y enviar a revisión.

Si estás en cuenta personal nueva: crea primero una **prueba cerrada**, añade 12 testers (correos de Gmail) y espera 14 días con ellos instalados antes de pedir producción.

## 4. Lista de verificación final

- [ ] `./gradlew :app:testDebugUnitTest` en verde.
- [ ] `.aab` firmado generado y probado en el móvil.
- [ ] Política de privacidad accesible en la URL pública.
- [ ] Textos, ícono, gráfico y capturas subidos.
- [ ] Data safety sin recolección de datos.
- [ ] Formulario de servicio en primer plano con descripción y video.
- [ ] Clasificación IARC completada.
- [ ] Versión subida y enviada a revisión.

## Notas

- El APK de GitHub Releases sigue disponible para instalación directa; no es necesario subirlo a Play.
- `com.l3ib0r.bluebl` es el `applicationId` definitivo. Si algún día se cambia, Play lo trataría como una app nueva.
- `versionCode` debe subir en cada envío; `versionName` es el texto visible (0.2.3, 0.2.4…).
