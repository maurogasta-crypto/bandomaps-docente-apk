# BandoMaps Profesor (APK de Android) — la del **profesor y el administrador**

BandoMaps (https://tocatoca-il7f.vercel.app/) dentro de un WebView, hecho con la plantilla de `maurogasta-crypto/casaverde-apk`. Hay **dos APK** que se firman con llaves distintas y pueden convivir en un teléfono: `bandomaps-alumno-apk` y `bandomaps-docente-apk`. Lo que ve cada persona lo decide su cuenta, no la APK.

- **El contenido se actualiza solo**: la app abre la página publicada. Sólo hace falta una APK nueva cuando cambia la parte de Android (permisos).
- **La APK se actualiza con un botón** (`Actualizar.java`, como Timón y Gestos): al abrirla, a lo sumo cada 6 horas, mira el título del release `ultimo` («<nombre> · corrida N», N = `versionCode`, lo pone `apk.yml`); si N es más nuevo que el instalado aparece una barra «Hay una versión nueva» con **Actualizar**: baja la APK y Android la instala encima (siempre pide confirmar; la primera vez pide permitir «Instalar apps desconocidas» para esta app). No manda ningún dato. **Si se cambia el título del release o el `-PvCode` del workflow, cambia `corridaDelTitulo` en la misma tanda.** Una APK anterior a esta función no tiene el botón: hay que instalar encima UNA vez a mano.
- **Micrófono y cámara**: la escucha del bandoneón y, más adelante, el chat con fotos y notas de voz. La app sólo los concede a la página propia y sólo si la persona los autoriza en el teléfono (`onPermissionRequest`).
- **Archivos**: el selector del teléfono para adjuntar imágenes y sonidos.
- **Puente** `BandoNativa`: `tipo()` devuelve «alumno» o «docente»; `version()`, la de la app.
- Los enlaces de afuera (WhatsApp, teléfono, otros sitios) se abren con la app del teléfono.

## Compilación y firma

`.github/workflows/apk.yml` compila, firma y publica en el release `ultimo` (`BandoMapsProfesor.apk`). La llave es propia de este repo, alias `bandomaps-docente`, y vive **sólo** en los secretos `FIRMA_JKS`, `FIRMA_STORE_PASS` y `FIRMA_KEY_PASS` (se cargaron con `herramientas/crear-llave.sh` de la plantilla). **No está en el código.** Si se pierde, no se pueden instalar actualizaciones encima: hay copia fuera del teléfono.
Después de la primera compilación, la huella SHA-256 que imprime «Verificar la firma» se copia a la variable del repo `HUELLA_ESPERADA`: desde ahí una APK con otra llave no se publica.

## Instalar

Bajar `BandoMapsProfesor.apk` del release `ultimo` y tocarla (hay que permitir «instalar apps desconocidas» a quien la abre). El paquete es `com.maurogasta.bandomaps.docente`: no se cambia nunca.
