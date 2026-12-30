package app.notekea.autotest.cases.m4

import app.notekea.autotest.StandInDocsSite
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.cases.m1.openPlaygroundNote
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val TRIP = "Trip video"
private const val YOUTUBE = "Arepas video"

fun SuiteBuilder.videoCases() {
    videoCard()
    playing()
    youTubeCard()
    pastedYouTube()
    clippedVideo()
    compressed()
}

private fun SuiteBuilder.videoCard() {
    automated(
        "4.9-01",
        "A video embedded in a note shows as a card with its name and format, and plays nothing until clicked"
    ) {
        Files.createDirectories(file("$PLAYGROUND/attachments"))
        Files.write(file("$PLAYGROUND/attachments/trip.mp4"), ByteArray(1024))
        Files.writeString(file("$PLAYGROUND/$TRIP.md"), "# Trip\n\n![[trip.mp4]]\n")
        openPlaygroundNote(TRIP, "Video · MP4")
        expectText("trip")
        expectNoText("Pause")
    }
}

private fun SuiteBuilder.playing() {
    manual("4.9-02", ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(
            "Un video se reproduce en su pestaña, con volumen y pantalla completa, y uno " +
                "que esta computadora no puede reproducir se abre con su app"
        )

        steps(
            "1. Abre la Playground Vault y una nota; suelta en ella un mp4 real (un video " +
                "del teléfono).\n2. Haz clic en su tarjeta; páusalo, haz clic en el medio de la " +
                "barra, arrastra el volumen, haz clic en silenciar, luego en pantalla completa y " +
                "pulsa Esc.\n3. En macOS, suelta un video .webm y haz clic en su tarjeta."
        )

        expected(
            "La tarjeta muestra un cuadro oscuro mientras no se haya descargado la herramienta de " +
                "video (caso 4.9-06). El paso 2 abre el video en una pestaña propia y lo reproduce en " +
                "toda la pestaña con su tiempo; la barra lo lleva a la mitad; el volumen y " +
                "silenciar cambian el sonido; pantalla completa cubre la pantalla con los mismos " +
                "controles y Esc sale. El paso 3 dice que esta computadora no puede reproducirlo " +
                "aquí, y Abrir con su app lo abre."
        )
    }
}

private fun SuiteBuilder.youTubeCard() {
    automated("4.9-03", "A YouTube video embedded with its title shows as its card, without going on the network") {
        Files.writeString(
            file("$PLAYGROUND/$YOUTUBE.md"),
            "# Arepas\n\n![Cómo hacer arepas](https://youtu.be/${StandInDocsSite.VIDEO_ID})\n"
        )

        openPlaygroundNote(YOUTUBE, "Cómo hacer arepas")

        expectText("YouTube")
    }
}

private fun SuiteBuilder.pastedYouTube() {
    manual("4.9-04", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)

        title(
            "Un enlace de YouTube pegado se convierte en su tarjeta, con título una sola " +
                "vez, y se abre en el navegador"
        )

        steps(
            "1. Copia la dirección de un video de YouTube desde el navegador.\n2. Abre una " +
                "nota de la Playground Vault y pégala sola en una línea.\n3. Haz clic en su " +
                "tarjeta."
        )

        expected(
            "El paso 2 escribe la inserción al instante; un momento después tiene el título " +
                "del video y la tarjeta su imagen. En Windows, macOS y Linux el paso 3 abre el " +
                "video en YouTube, en el navegador del sistema; Notekea no abre ninguna " +
                "pestaña ni ventana."
        )
    }
}

private fun SuiteBuilder.clippedVideo() {
    automated("4.9-05", "A clipped page's YouTube video is kept under Videos, as its card") {
        openPlayground()

        click("Clip a web page")
        click("https://example.com/an-article")
        type(StandInDocsSite.VIDEO_ADDRESS)
        click("Clip")

        expectFile(
            "$PLAYGROUND/web sources/Watch.md",
            containing = "## Videos\n\n![${StandInDocsSite.VIDEO_TITLE}](https://www.youtube.com/watch?v=" +
                "${StandInDocsSite.VIDEO_ID})"
        )
    }
}

private fun SuiteBuilder.compressed() {
    manual("4.9-06", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)

        title(
            "Un video de más de 100 MB se reduce antes de adjuntarlo, y Cancelar no adjunta " +
                "nada"
        )

        steps(
            "1. Abre una nota de la Playground Vault con internet.\n2. Suelta en ella un " +
                "video de más de 100 MB (un video del teléfono de unos minutos). Si pregunta por la " +
                "herramienta de video, haz clic en Ahora no.\n3. Suéltalo de nuevo, haz clic en " +
                "Descargar y mira el aviso sobre la nota.\n4. Suéltalo otra vez y haz clic en " +
                "Cancelar en el aviso."
        )

        expected(
            "Paso 2: la primera vez pregunta antes de descargar FFmpeg y dice cuánto ocupa y de " +
                "dónde viene; Ahora no no descarga ni adjunta nada. Paso 3: descarga la herramienta, " +
                "reduce el video y luego inserta un .mp4 de menos de 100 MB que se reproduce; desde " +
                "entonces las tarjetas de los videos de la nota muestran una imagen del video (nunca " +
                "un cuadro negro si el video tiene otro). El paso 4 se detiene y no adjunta nada. El video original no cambia."
        )
    }
}
