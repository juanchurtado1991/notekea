# Guía de Notekea QA — macOS

Gracias por probar Notekea. No necesitas saber nada de programación. Instalas una sola app, **Notekea QA**: es Notekea
con una ventanita abajo a la izquierda, el **gestor**, que la prueba y te dice qué hacer. Notekea QA tiene sus propias
notas y ajustes, así que nunca toca un Notekea que uses a diario, y empieza en español (puedes cambiarlo en Ajustes ›
General). Primero corre una parte automática, sola; luego vienen los casos manuales, que toman unas dos horas. Puedes
parar y seguir otro día. Si algo de esta guía no se entiende, es un problema de la guía, no tuyo: dilo al enviar el
reporte.

**Qué necesitas**

- Un Mac con **chip de Apple** (M1 o posterior). En un Mac con procesador Intel no funciona: míralo en el menú de Apple ›
  **Acerca de este Mac**, donde dice **Chip**.
- Unos gigas libres en el disco y conexión a internet: los casos del chat descargan un modelo de IA.
- Para los casos del chat, **16 GB de memoria**. Con menos, el resto funciona igual: salta esos casos con **Saltar
  este caso**.

## 1. Descarga

Recibes un enlace a una página de GitHub con un nombre como `Notekea m5-rc1`. En esa página, en **Assets**, descarga
`Notekea.QA-m5-rc1.dmg` (el nombre lleva la versión que te toca probar).

**Si ya tenías Notekea QA `m1-rc1`, desinstálala antes.** Las versiones siguientes se instalan encima de la anterior.

## 2. Instala

Haz doble clic en el archivo y arrastra **Notekea QA** a **Aplicaciones** en la ventana que se abre. La primera vez
que la abras, macOS dirá que **no puede comprobar que no tenga software malicioso**: aparece porque las versiones no
están firmadas, algo que cuesta dinero cada año y este proyecto gratuito no paga. Haz clic en **Listo**, abre
**Ajustes del Sistema › Privacidad y seguridad**, baja y haz clic en **Abrir de todos modos** junto a Notekea QA, y
luego en **Abrir**.

## 3. La parte automática

1. Abre **Notekea QA** desde **Aplicaciones**. Se abre Notekea, y el gestor aparece abajo a la izquierda de la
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

**Capturas:** pulsa **Cmd + Shift + 4**, luego la **barra espaciadora**, y haz clic en la ventana. La imagen se guarda
en el Escritorio; elígela con **Agregar una captura**. Los atajos que nombran los casos usan **Cmd** en macOS.

Tus respuestas se guardan: puedes cerrar Notekea QA y abrirla después, y sigue donde la dejaste. El último caso son 15
minutos de uso libre: usa Notekea como la usarías de verdad y di si encontraste algo raro.

## 5. Envía el reporte

1. En el gestor, haz clic en **Reporte**, luego en **Copiar el reporte**, y pégalo en un mensaje (correo, WhatsApp…)
   para quien te pidió probar.
2. Haz clic en **Abrir la carpeta Report** y adjunta al mismo mensaje las imágenes que hay ahí y el archivo
   `output.txt`.

## 6. Termina

Cuando hayas enviado el reporte, puedes arrastrar Notekea QA desde **Aplicaciones** a la Papelera. Sus notas y ajustes
eran propios: tu Notekea de todos los días, si tienes una, sigue como estaba. Cuando llegue una versión nueva
(`m5-rc2`), instálala encima de la anterior y repite esta guía: el gestor empieza de cero con cada versión, y su
reporte solo lleva lo que probaste en ella.
