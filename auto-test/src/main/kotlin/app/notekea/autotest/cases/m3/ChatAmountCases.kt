package app.notekea.autotest.cases.m3

import app.notekea.autotest.ChatModels
import app.notekea.autotest.cases.m1.PLAYGROUND
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

// It names the unit and asks for digits, so that a program reads the answer.
private const val CUPS_IN_DIGITS = "How many cups of water does the arepa dough take, in digits?"
private const val CUP = "cup"
private const val CUPS_OF_WATER = 2.5

/**
 * The cases whose reply is an amount. Asked as people ask, a person reads it: a right one says it in any words ("two
 * and a half cups", "2½"), which only a list of them would tell. One more asks for it in digits, and is automated, as
 * is what the same questions show besides.
 */
internal fun SuiteBuilder.chatAmountCases() {
    amountInDigits()
    citedAmount()
    folderAmount()
    spanishAmount()
    followUpAmount()
}

private fun SuiteBuilder.amountInDigits() {
    automated(
        "3.3-21",
        "An amount asked in digits is the one the note says, in its unit",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask(CUPS_IN_DIGITS)
        val reply = replyTo(copiedChat(), CUPS_IN_DIGITS)
        expectAmount(reply, CUPS_OF_WATER, CUP)
        expectInChat(reply, "] Recipes/Arepas")
    }
}

private fun SuiteBuilder.citedAmount() {
    manual("3.3-02", ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title("El chat responde con la cantidad que dice la nota, y la cita")

        steps(
            "1. Con un modelo de chat, abre la Playground Vault y pulsa Ctrl+L (Cmd+L en macOS).\n2. Escribe How " +
                "much water does the arepa dough take? y pulsa Enter.\n3. Deja el puntero sobre el número de la " +
                "cita de la respuesta y haz clic en él.\n4. Haz clic en la nota que aparece bajo la respuesta."
        )

        expected(
            "La respuesta dice dos tazas y media de agua, con esas palabras o en cifras, y ninguna otra cantidad de " +
                "agua. Mientras se escribe, muestra lo que hace (buscar en las notas, leerlas) y el chat la sigue. " +
                "Al dejar el puntero sobre la cita se lee el pasaje; la cita y la nota de abajo abren Arepas con " +
                "ese pasaje seleccionado. Hace falta una persona para leer la cantidad, que puede venir en palabras, " +
                "y para ver cómo se escribe la respuesta y el pasaje de la cita."
        )
    }
}

private fun SuiteBuilder.folderAmount() {
    manual("3.3-03", ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title("Preguntar solo en la carpeta de la nota abierta da el tiempo que dice la nota")

        steps(
            "1. Con un modelo de chat, abre en la Playground Vault la nota Recipes/Arepas y pulsa Ctrl+L (Cmd+L en " +
                "macOS).\n2. Sobre los mensajes del chat, elige This note (Arepas) y pregunta What is in the " +
                "packing checklist?\n3. Elige This folder (Recipes) y pregunta How long does the dough rest?\n4. " +
                "Abre la nota Travel/Lisbon trip."
        )

        expected(
            "El paso 2 responde que no lo encontró en tus notas. El paso 3 dice cinco minutos, con esas palabras o " +
                "en cifras, y cita Arepas. En el paso 4, el chat dice This folder (Travel). Hace falta una persona " +
                "para leer el tiempo del paso 3, que puede venir en palabras."
        )
    }
}

private fun SuiteBuilder.spanishAmount() {
    manual("3.3-05", ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title("Lo que no está en las notas se dice, y una cantidad se responde en el idioma de la pregunta")

        steps(
            "1. Con un modelo de chat, abre la Playground Vault y pulsa Ctrl+L (Cmd+L en macOS).\n2. Pregunta When " +
                "is my dentist appointment?\n3. Pregunta ¿Cuánta agua lleva la masa de las arepas?"
        )

        expected(
            "El paso 2 responde en inglés que no lo encontró en tus notas, sin ninguna nota debajo. El paso 3 dice " +
                "en español dos tazas y media, con esas palabras o en cifras, y cita Arepas; lo que muestra " +
                "mientras busca también está en español. Hace falta una persona para leer la cantidad, que puede " +
                "venir en palabras, y el idioma de lo que se muestra."
        )
    }
}

private fun SuiteBuilder.followUpAmount() {
    manual("3.3-07", ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title("El chat entiende de qué se venía hablando")

        steps(
            "1. Con un modelo de chat, abre la Playground Vault, pulsa Ctrl+L (Cmd+L en macOS) y escribe hola.\n2. " +
                "Pregunta How do I make arepas? y luego and how long does it rest?\n3. Abre la nota Travel/Lisbon " +
                "trip y pregunta ¿qué opinas de este viaje?\n4. Pregunta what trips do I have?"
        )

        expected(
            "A hola responde con un saludo corto en español, sin buscar. La segunda pregunta del paso 2 responde " +
                "cinco minutos, con esas palabras o en cifras: sabe que se habla de la masa. El paso 3 da una " +
                "opinión en español, dice que es suya y cita Lisbon trip. El paso 4 responde con ese viaje. Hace " +
                "falta una persona para leer el tiempo del paso 2, que puede venir en palabras, y si la opinión se " +
                "da como propia."
        )
    }
}
