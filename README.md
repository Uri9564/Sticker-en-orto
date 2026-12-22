# Stickerito
 
Versión 1.4 para Android. En Elegir audio podés usar un archivo, el sonido de otro video de la galería o un enlace público de X. Si hay varios videos, elegí el que quieras. La pista seleccionada reemplaza el sonido sin cambiar la imagen. Ajustá el inicio y hasta 10 segundos de duración. El parlante silencia solo la vista previa. Para quitar el audio del sticker, desmarcá Incluir sonido. Los videos deben tener una pista compatible con Android WebView y pesar como máximo 60 MB.

 Para un archivo individual, mové el inicio y la duración sobre la vista previa. Abrí ✦ Efectos para pixelar, girar, reflejar o aplicar filtros de color, saturación de audio y voz de robot. Los efectos se aplican al exportar. Las selecciones múltiples conservan el modo automático.

Activá Incluir sonido y probá el resultado antes de agregar el paquete. Los videos pueden usar su audio original. También se puede elegir un archivo de audio, ajustar el inicio y recortar hasta 10 segundos. El sonido se guarda para cada sticker personal, en Ogg Opus mono de 48 kHz. Requiere WebView actualizado con WebCodecs y WhatsApp Android 2.26.48.10 o posterior. Las versiones anteriores pueden importar el sticker en silencio.

App personal para Android 8 o posterior, sin publicidad ni PC. Elegí una imagen, un GIF o un video, o pegá un enlace de X. Confirmá el paquete en WhatsApp o WhatsApp Business. Los grupos de fotos o videos se separan por tipo y se dividen en paquetes de hasta 30. Solo se agregan extras para completar el mínimo de tres. Para recortar o cambiar el audio, elegí un archivo por vez. Si X devuelve varias imágenes o videos, la app permite elegir uno, varios o todos.

## Android

En Actions → Stickerito Android, abrí la ejecución correcta y descargá el artefacto Stickerito. Descomprimí el ZIP y abrí Stickerito.apk. El flujo usa una clave de prueba nueva en cada compilación. Para instalar una compilación distinta puede ser necesario desinstalar la anterior y se pueden perder sus paquetes. Conservá tus originales.

El script android/build.sh compila con JDK 17, Android SDK 35 y Build Tools 35.0.0. El selector del sistema da acceso al archivo elegido. Los archivos locales se convierten en el dispositivo. El proveedor de stickers permite que WhatsApp lea los paquetes guardados. Requiere WebView actualizado para GIF animado.

## Web

Abrí index.html en Chrome para exportar archivos WebP. La versión web no puede importar directamente en WhatsApp. worker/index.js es la versión independiente para Cloudflare Workers con intermediario de medios para X. Los enlaces públicos se resuelven con FxTwitter y dependen de la disponibilidad de ese servicio y de X. Los GIF de X se reciben como videos. Se aceptan archivos de hasta 60 MB y la duración se ajusta hasta cinco segundos para respetar el peso máximo.
