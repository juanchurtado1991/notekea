package app.notekea.autotest.cases.m1

import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

/** The cases of 1.17 a person looks at: the note never shows its Markdown, and nothing in it moves. */
internal fun SuiteBuilder.hiddenMarkdownCases() {
    hiddenMarks()
    cards()
    steadyBlocks()
    linkedNote()
    steadyPage()
    youTubeLink()
    typedElements()
    studyCards()
}

private fun SuiteBuilder.hiddenMarks() {
    manual(id = "1.17-12", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(
            text = "Los símbolos no se ven al pasar el cursor, y borrar no deja ninguno " +
                "suelto"
        )

        steps(
            text =
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba) " +
                "y la nota Editor/Formatting practice.\n2. Escribe en una línea " +
                "**bold** ~~gone~~ ==kept== y en otra # Title.\n3. Pasa por las dos con " +
                "las flechas.\n4. Ponte al final de la palabra en negrita y escribe " +
                "unas letras; pulsa Flecha derecha y escribe más.\n5. Ponte al inicio " +
                "del título y pulsa Retroceso. Luego pulsa Mod+E."
        )

        expected(
            text =
            "Ningún símbolo aparece al pasar el cursor. Lo escrito al final de la " +
                "negrita sale en negrita, y después de Flecha derecha no. Retroceso " +
                "deja el título como texto normal, y en Source no queda ningún símbolo " +
                "suelto."
        )
    }
}

private fun SuiteBuilder.cards() {
    manual(id = "1.17-13", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(text = "Archivos, código y consultas son siempre tarjetas con su botón")

        steps(
            text =
            "1. En la Playground Vault, abre una nota con una imagen, un video de " +
                "YouTube, un PDF, un bloque de código y una consulta.\n2. Bájala con " +
                "las flechas.\n3. Con una tarjeta elegida, pulsa Enter; elige otra y " +
                "pulsa Retroceso.\n4. Pasa el ratón por cada una y usa su botón. Pasa " +
                "el ratón por un enlace y haz clic en su lápiz."
        )

        expected(
            text =
            "Cada una se ve siempre como tarjeta y se elige completa, con un " +
                "borde. Enter agrega una línea debajo y Retroceso la quita de la nota; " +
                "el archivo sigue en la bóveda. El menú ⋯ abre, reemplaza o quita el " +
                "archivo, y cambia el título y la dirección de un video y el ancho de " +
                "una imagen. El lápiz edita el código, la consulta y el enlace sin sus " +
                "símbolos."
        )
    }
}

private fun SuiteBuilder.steadyBlocks() {
    manual(id = "1.17-14", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(text = "Nada cambia de tamaño ni de margen al hacerle clic")

        steps(
            text =
            "1. En la misma nota, haz clic en un título, una lista con elementos " +
                "anidados y una tarea, una cita, un destacado y una línea con un " +
                "enlace, uno tras otro.\n2. Pasa el ratón por un bloque de código, haz " +
                "clic en su lápiz y abre Language."
        )

        expected(
            text =
            "Nada cambia de tamaño ni de margen al hacerle clic, y lo que está " +
                "debajo no se mueve. Language es un menú con Plain text y diez " +
                "lenguajes, con una marca en el del bloque."
        )
    }
}

private fun SuiteBuilder.linkedNote() {
    manual(id = "1.17-15", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(text = "La nota de un enlace se busca, no se escribe")

        steps(
            text =
            "1. Pasa el ratón por un enlace a una nota, haz clic en su lápiz, " +
                "cambia su texto y haz clic en Search notes.\n2. Pulsa Esc.\n3. Haz clic " +
                "otra vez en Search notes, escribe parte del nombre de otra nota y " +
                "pulsa Enter.\n4. Haz clic en Save."
        )

        expected(
            text =
            "El buscador toma el lugar del diálogo. Esc devuelve el diálogo con el " +
                "texto nuevo. La nota elegida aparece en él y, al guardar, el enlace " +
                "tiene el texto nuevo y abre esa nota."
        )
    }
}

private fun SuiteBuilder.steadyPage() {
    manual(id = "1.17-16", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(text = "La página no salta ni parpadea al mover el cursor")

        steps(
            text =
            "1. En una nota larga con títulos, tareas, código, un destacado e " +
                "imágenes, baja y sube con las flechas.\n2. Haz clic en un bloque tras " +
                "otro, también con la página desplazada de modo que el bloque del " +
                "cursor quede cortado arriba."
        )

        expected(
            text =
            "La página se mueve solo cuando el cursor saldría de la vista, y de " +
                "inmediato. Ningún bloque parpadea, cambia de lugar ni muestra su " +
                "Markdown, y el cursor aparece solo donde hiciste clic."
        )
    }
}

private fun SuiteBuilder.youTubeLink() {
    manual(id = "1.17-17", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(text = "Un enlace a YouTube es su video, y un archivo en una frase es un enlace")

        steps(
            text =
            "1. Haz clic en More, Web link, escribe la dirección de un video de " +
                "YouTube y pulsa Enter.\n2. En su menú ⋯ elige Edit the video, escribe " +
                "https://example.com como dirección y haz clic en Save; luego escribe " +
                "la de otro video y haz clic en Save.\n3. Escribe See ![[menu.pdf]] " +
                "here con un PDF de la bóveda y haz clic en su nombre, con el cursor " +
                "en la línea y fuera de ella."
        )

        expected(
            text =
            "El enlace se vuelve la tarjeta del video con su título. Una dirección " +
                "que no es de un video se rechaza, y la segunda cambia la tarjeta. El " +
                "archivo es un enlace con su nombre en los dos casos, y cada clic lo " +
                "abre."
        )
    }
}

private fun SuiteBuilder.typedElements() {
    manual(id = "1.17-18", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(text = "Escribir cómo empieza un elemento y pulsar Enter lo crea")

        steps(
            text =
            "1. En líneas vacías de una nota, escribe ```kotlin y pulsa Enter, " +
                "luego Save; escribe ```query y pulsa Enter, luego Save.\n2. Escribe | " +
                "Name | Price | y pulsa Enter.\n3. Escribe la dirección de un video de " +
                "YouTube y pulsa Enter; escribe --- y pulsa Enter.\n4. Haz clic en " +
                "More, Embed a note y elige una nota."
        )

        expected(
            text =
            "El código y la consulta se abren en su diálogo y al guardar son " +
                "tarjetas; el texto de abajo nunca se toma como código. La tabla tiene " +
                "una fila vacía con el cursor en ella, la dirección es la tarjeta del " +
                "video, los guiones son un divisor y la nota elegida se ve dentro de " +
                "esta."
        )
    }
}

private fun SuiteBuilder.studyCards() {
    manual(id = "1.17-19", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(text = "Las tarjetas de estudio son siempre tarjetas, con su menú")

        steps(
            text =
            "1. En una nota con #flashcards y tres tarjetas, haz clic entre ellas, " +
                "debajo y en el texto que sigue.\n2. Haz clic en una tarjeta, cambia su " +
                "respuesta y haz clic en Save.\n3. En el menú ⋯ de una tarjeta elige " +
                "New card y escribe una; luego elige Remove from the note en otra.\n4. " +
                "Escribe Capital of Peru::Lima en una línea debajo y mueve el cursor a " +
                "otra."
        )

        expected(
            text =
            "Las tarjetas se ven siempre dibujadas y nada se mueve. El diálogo se " +
                "abre con la pregunta y la respuesta, y la tarjeta muestra el cambio. " +
                "La nueva va al final y solo se va la elegida. La línea escrita se " +
                "vuelve tarjeta cuando el cursor sale de ella."
        )
    }
}
