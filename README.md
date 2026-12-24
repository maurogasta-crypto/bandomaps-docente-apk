# BandoMaps Profesor (APK de Android) — la del **profesor y el administrador**

BandoMaps (https://tocatoca-il7f.vercel.app/) dentro de un WebView, hecho con la plantilla de `maurogasta-crypto/casaverde-apk`. Hay **dos APK** que se firman con llaves distintas y pueden convivir en un teléfono: `bandomaps-alumno-apk` y `bandomaps-docente-apk`. Lo que ve cada persona lo decide su cuenta, no la APK.

- **El contenido se actualiza solo**: la app abre la página publicada. Sólo hace falta una APK nueva cuando cambia la parte de Android (permisos).
- **La APK se actualiza con un aviso** (`Actualizador.java`, de la plantilla; `PROTOCOLO-APK.md` de `datos-taller`): cada compilación publica `version.json` junto a la APK; al abrir (a lo sumo cada 6 h) la app lo compara con su número y, si hay una más nueva, ofrece «Actualizar» (baja la APK y la persona toca «Instalar»; Android no deja instalar en silencio ni se pide `REQUEST_INSTALL_PACKAGES`). La página puede ofrecer un botón con `BandoNativa.buscarActualizacion()` y mostrar `BandoNativa.compilacion()`. El repo tiene que ser público (`repo=` de `app.properties`). Una APK anterior a esto no sabe buscar: hay que instalar encima UNA vez a mano.
- **Micrófono y cámara**: la escucha del bandoneón y, más adelante, el chat con fotos y notas de voz. La app sólo los concede a la página propia y sólo si la persona los autoriza en el teléfono (`onPermissionRequest`).
- **Archivos**: el selector del teléfono para adjuntar imágenes y sonidos.
- **Castellano e inglés** (22-dic-2026): la página se traduce sola (selector en la cuenta y al entrar) y le avisa a la app con `BandoNativa.idioma("en")`; los avisos propios de Android están en `Textos.java`, en los dos idiomas.
- **Ícono** (22-dic-2026): el logo de BandoMaps, el fuelle abierto en colores con el pin verde; se rehace con `herramientas/iconos.py` desde los dos PNG de `herramientas/logo/` de `tocatoca`.
- **Puente** `BandoNativa`: `tipo()` devuelve «alumno» o «docente»; `version()`, la de la app.
- Los enlaces de afuera (WhatsApp, teléfono, otros sitios) se abren con la app del teléfono.
- **Entrar una sola vez** (`Entrada.java`, 24-dic-2026): si Timón está en el teléfono, al abrir se le pide la sesión de esta app (se comprueban las dos firmas; la contraseña no viaja) y, si falta algo —confirmar el mail, que aprueben el pedido—, se muestra el aviso. Sin Timón, abre como siempre. `PROTOCOLO-APK.md` de `datos-taller`.

## Compilación y firma

`.github/workflows/apk.yml` compila, firma y publica en el release `ultimo` (`BandoMapsProfesor.apk`). La llave es propia de este repo, alias `bandomaps-docente`, y vive **sólo** en los secretos `FIRMA_JKS`, `FIRMA_STORE_PASS` y `FIRMA_KEY_PASS` (se cargaron con `herramientas/crear-llave.sh` de la plantilla). **No está en el código.** Si se pierde, no se pueden instalar actualizaciones encima: hay copia fuera del teléfono.
Después de la primera compilación, la huella SHA-256 que imprime «Verificar la firma» se copia a la variable del repo `HUELLA_ESPERADA`: desde ahí una APK con otra llave no se publica.

## Instalar

Bajar `BandoMapsProfesor.apk` del release `ultimo` y tocarla (hay que permitir «instalar apps desconocidas» a quien la abre). El paquete es `com.maurogasta.bandomaps.docente`: no se cambia nunca.
