package app.notekea.autotest.cases.m5

import app.notekea.autotest.StandInSpeechReader
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.notekea
import app.notekea.autotest.relaunch
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder
import java.nio.file.Files
import java.nio.file.Path

private const val MEETINGS = "Meetings"
private const val RECORD = "Record"
private const val STOP = "Stop and write the note"
private const val OPEN_NOTE = "Open note"
private const val HEARD = "What plays on this computer"
private const val STATUS = "Recording 00:0"

fun SuiteBuilder.meetingCases() {
    recordAndRead()
    recordFromAnyTab()
    tryAgain()
    deleteSound()
    closedWhileRecording()
    realCall()
    languages()
}

private fun SuiteBuilder.recordAndRead() {
    automated("5.6-01", "A meeting is recorded, and written word for word in a note of the vault") {
        openPlayground()
        clickIcon(MEETINGS)
        expectText("Tell the others before you record", true)
        recordFor(2)
        click(STOP)
        click(OPEN_NOTE)
        expectText("Others (00:00): ${StandInSpeechReader.SAID}", true)
    }
}

private fun SuiteBuilder.recordFromAnyTab() {
    automated("5.6-02", "A recording goes on in any tab, and the status bar says so and goes back to it") {
        openPlayground()
        clickIcon(MEETINGS)
        recordFor(2)
        clickIcon("Tasks")
        expectText("By note")
        click(STATUS, true)
        click(STOP)
        expectNoText(STATUS, true)
        expectText(OPEN_NOTE)
    }
}

private fun SuiteBuilder.tryAgain() {
    automated("5.6-03", "A meeting that could not be written keeps its sound, and is written when asked again") {
        notekea().breakSpeechOnce()
        openPlayground()
        clickIcon(MEETINGS)
        recordFor(2)
        click(STOP)
        expectText("The speech model could not write it. The sound is kept.")
        click("Try again")
        expectText(OPEN_NOTE)
    }
}

private fun SuiteBuilder.deleteSound() {
    automated("5.6-04", "Deleting the sound of a meeting asks first, and leaves its note") {
        openPlayground()
        clickIcon(MEETINGS)
        recordFor(2)
        click(STOP)
        expectText(OPEN_NOTE)
        clickIcon("Delete")
        expectText("Its note, if it has one, stays in your vault.", true)
        click("Delete")
        expectNoText(OPEN_NOTE)
        val folder = file("$PLAYGROUND/$MEETINGS")
        val isNoteThere = Files.list(folder).use { notes -> notes.anyMatch { it.isMeetingNote() } }
        check(isNoteThere) { "The note went with the sound" }
    }
}

private fun SuiteBuilder.closedWhileRecording() {
    automated("5.6-05", "Closing Notekea while it records loses nothing: the meeting can still be written") {
        openPlayground()
        clickIcon(MEETINGS)
        recordFor(2)
        relaunch()
        clickIcon(MEETINGS)
        click("Write the note")
        expectText(OPEN_NOTE)
    }
}

private fun Path.isMeetingNote(): Boolean = StandInSpeechReader.SAID in Files.readString(this)

private fun CaseScope.recordFor(seconds: Int) {
    click(RECORD)
    expectText(HEARD)
    expectText("Recording 00:0$seconds")
}

private fun SuiteBuilder.realCall() {
    manual("5.6-06", ManualReason.SYSTEM) {
        title("Una videollamada de verdad queda escrita, lo que dicen los demás y lo que dices tú")

        steps(
            "1. En Playground Vault haz clic en Reuniones, en la barra de la izquierda. Si Notekea lo ofrece, " +
                "descarga el modelo de voz.\n2. Ponte audífonos, entra en una videollamada con alguien que sepa " +
                "que vas a grabar, y haz clic en Grabar. En un Mac, acepta los dos permisos que pide el sistema.\n" +
                "3. Hablen los dos un minuto, conecta o desconecta los audífonos a mitad, y haz clic en Detener y " +
                "escribir la nota.\n4. Haz clic en Abrir nota."
        )

        expected(
            "Paso 2: el reloj corre y cada voz mueve su propia barra. Paso 3: ninguna voz deja de moverse al " +
                "cambiar los audífonos. Paso 4: la nota dice lo que dijo cada uno, con sus palabras, en orden y " +
                "con su minuto."
        )
    }
}

private fun SuiteBuilder.languages() {
    manual("5.6-07", ManualReason.COSTLY) {
        title("El modelo de voz escribe cada idioma en ese idioma, y no inventa nada en silencio")

        steps(
            "1. En Playground Vault haz clic en Reuniones y descarga el modelo de voz si falta.\n2. Haz clic en " +
                "Grabar y pon un video en español y luego uno en inglés, un minuto cada uno, con un minuto de " +
                "silencio en medio.\n3. Haz clic en Detener y escribir la nota, y ábrela.\n4. Pregunta en el chat " +
                "por algo que se dijo en uno de los videos."
        )

        expected(
            "Paso 3: lo dicho en español está en español y lo dicho en inglés en inglés, y no hay nada escrito " +
                "del minuto de silencio. Paso 4: el chat responde con lo que se dijo y enlaza la nota."
        )
    }
}
