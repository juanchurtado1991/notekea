# Guía de Notekea QA — Linux

Gracias por probar Notekea. No necesitas saber nada de programación. Instalas una sola app, **Notekea QA**: es Notekea
con una ventanita abajo a la izquierda, el **gestor**, que la prueba y te dice qué hacer. Notekea QA tiene sus propias
notas y ajustes, así que nunca toca un Notekea que uses a diario, y empieza en español (puedes cambiarlo en Ajustes ›
General). Primero corre una parte automática, sola; luego vienen los casos manuales, que toman unas dos horas. Puedes
parar y seguir otro día. Si algo de esta guía no se entiende, es un problema de la guía, no tuyo: dilo al enviar el
reporte.

**Qué necesitas**

- Ubuntu o Pop!_OS 22.04, Debian 12, o una versión más nueva, en una computadora de 64 bits (Intel o AMD).
- Unos gigas libres en el disco y conexión a internet: los casos del chat descargan un modelo de IA.
- Para los casos del chat, **16 GB de memoria**. Con menos, el resto funciona igual: salta esos casos con **Saltar
  este caso**. El chat usa la tarjeta gráfica desde Ubuntu y Pop!_OS 24.04 y Debian 13; en los anteriores funciona en el
  procesador, más lento.

## 1. Descarga

Recibes un enlace a una página de GitHub con un nombre como `Notekea m5-rc1`. En esa página, en **Assets**, descarga
`notekea-qa_m5-rc1_amd64.deb` (el nombre lleva la versión que te toca probar).

**Si ya tenías Notekea QA `m1-rc1`, desinstálala antes.** Las versiones siguientes se instalan encima de la anterior.

## 2. Instala

Haz doble clic en el archivo: lo abre tu centro de software. Haz clic en **Instalar** y escribe tu contraseña; si
avisa que el paquete viene de un tercero, es porque lo descargaste de GitHub y no de tu sistema. Si no se abre, haz
clic derecho en el archivo, **Abrir con**, y elige el centro de software. Notekea QA queda en el menú de aplicaciones.

## 3. La parte automática

1. Abre **Notekea QA** desde el menú de aplicaciones. Se abre Notekea, y el gestor aparece abajo a la izquierda de la
   pantalla. Puedes moverlo, y minimizarlo cuando estorbe; cerrarlo solo lo minimiza.
2. En el gestor, haz clic en **Empezar las pruebas automáticas**. Dice **Corriendo pruebas** y muestra cuántas van,
   cuántas pasaron y fallaron, la que corre **ahora** y cuántos minutos faltan. Corren sin que se vean, sobre copias
   de las notas de prueba: puedes seguir usando la computadora.
3. Las que fallen salen en rojo: no tienes que hacer nada con ellas, van al reporte. Al terminar, haz clic en
   **Siguiente: casos manuales**.

## 4. Los casos manuales

El gestor muestra un caso a la vez, y sus pasos como una línea: ✓ los hechos, el actual en negrita, los que faltan.

1. Haz el paso **en Notekea** y luego haz clic en **Listo, siguiente paso**. **Atrás** vuelve al paso anterior.
2. Cuando un paso necesita las notas de prueba del caso, la tarjeta **DATOS DE PRUEBA** dice en qué carpeta están: en
   Notekea, ábrela con **Abrir otra bóveda** (abajo a la izquierda) y luego **Abrir carpeta…**.
3. Algunos casos piden **Reiniciar Notekea QA para este caso**: haz clic, y vuelve en ese mismo caso.
4. Después del último paso, el gestor muestra lo que deberías haber visto. Haz clic en **Pasó** si lo viste, o en
   **Falló** si no: escribe **¿Qué viste?**, haz clic en **Agregar una captura** si tomaste una, y en **Guardar e ir al
   siguiente caso**. Tus últimos pasos en Notekea se agregan solos al reporte. **Saltar este caso** pasa al siguiente,
   y en el reporte queda sin hacer; **Caso anterior** vuelve a él.

**Capturas:** pulsa **Impr Pant** y guarda la imagen (la mayoría de los escritorios la guardan en **Imágenes ›
Capturas de pantalla**); elígela con **Agregar una captura**. Escribe tu distribución y tu escritorio (por ejemplo
Pop!_OS 24.04 con COSMIC) en el mensaje del reporte: los diálogos de archivos y la papelera dependen de eso.

Tus respuestas se guardan: puedes cerrar Notekea QA y abrirla después, y sigue donde la dejaste. El último caso son 15
minutos de uso libre: usa Notekea como la usarías de verdad y di si encontraste algo raro.

## 5. Envía el reporte

1. En el gestor, haz clic en **Reporte**, luego en **Copiar el reporte**, y pégalo en un mensaje (correo, WhatsApp…)
   para quien te pidió probar.
2. Haz clic en **Abrir la carpeta Report** y adjunta al mismo mensaje las imágenes que hay ahí y el archivo
   `output.txt`.

## 6. Termina

Cuando hayas enviado el reporte, puedes desinstalar Notekea QA desde tu centro de software. Sus notas y ajustes eran
propios: tu Notekea de todos los días, si tienes una, sigue como estaba. Cuando llegue una versión nueva (`m5-rc2`),
instálala encima de la anterior y repite esta guía: el gestor empieza de cero con cada versión, y su reporte solo lleva
lo que probaste en ella.
