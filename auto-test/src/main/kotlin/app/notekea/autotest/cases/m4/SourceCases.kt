package app.notekea.autotest.cases.m4

import app.notekea.autotest.StandInBrowser
import app.notekea.autotest.StandInDocsSite
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.notekea
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val GUIDE = "Field guide.html"
private const val GUIDE_HEADING = "Birds of the river"
private const val GUIDE_SENTENCE = "The kingfisher nests in the clay banks above the water."
private const val CARDS = "Capitals.md"
private const val QUESTION = "Capital of Portugal"
private const val ANSWER = "Lisbon"

/**
 * The source cases without a model: a document in the vault opens read-only, a clip of an address on this computer is
 * refused before anything is downloaded, and study cards written in a note are reviewed in Study cards with their next
 * date written back.
 */
fun SuiteBuilder.sourceCases() {
    document()
    pdfPages()
    localClip()
    clipOfPage()
    clipOfSection()
    allOfSection()
    clipWithNoBrowser()
    clipWithBrowser()
    review()
    madeCards()
    studyChoiceCases()
    studyCardCases()
    webUpdateCases()
    clipDepthCases()
    lookFurtherCases()
    solidChatCases()
}

private fun SuiteBuilder.document() {
    automated(
        "4.5-01",
        "A document in the vault is listed in Files and opens read-only as its text"
    ) {
        Files.writeString(
            file("$PLAYGROUND/$GUIDE"),
            "<html><head><title>Field guide</title></head><body><h1>$GUIDE_HEADING</h1>" +
                "<p>$GUIDE_SENTENCE</p></body></html>"
        )

        openPlayground()

        click(GUIDE)
        expectText(GUIDE_HEADING)
        expectText(GUIDE_SENTENCE)
        expectText("Open in the system’s app")

        expectFile("$PLAYGROUND/$GUIDE", containing = GUIDE_SENTENCE)
    }
}

private fun SuiteBuilder.pdfPages() {
    manual("4.5-02", ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(
            "Un PDF se abre con sus páginas reales, y la cita del chat abre la página " +
                "citada, marcada"
        )

        steps(
            "1. Copia cualquier PDF con texto (un artículo, un manual) de unas pocas páginas " +
                "en la carpeta de la Playground Vault.\n2. Abre la Playground Vault en Notekea y " +
                "haz clic en el PDF en Archivos.\n3. Abre el chat (el globo de diálogo en la " +
                "barra estrecha de la izquierda) y haz una pregunta que responda una frase de la " +
                "tercera página del PDF.\n4. Haz clic en la cita del PDF bajo la respuesta."
        )

        expected(
            "El paso 2 muestra las páginas del PDF como se imprimen, con Abrir en la app del " +
                "sistema encima. El paso 3 cita el PDF y su página. El paso 4 abre el PDF en esa " +
                "página con el pasaje citado marcado en el color del tema."
        )
    }
}

private fun SuiteBuilder.localClip() {
    automated(
        "4.4-01",
        "Clip a web page refuses an address on this computer before downloading anything"
    ) {
        openPlayground()
        click("Clip a web page")
        click("https://example.com/an-article")
        type("http://localhost:8080/secrets")
        click("Clip")
        expectText("Notekea never opens addresses on this computer or its local network.")
        expectNoFile("$PLAYGROUND/web sources")
    }
}

private fun SuiteBuilder.clipOfPage() {
    manual("4.4-02", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)

        title(
            "Un artículo web se recorta con notas que el artículo respalda, y una página que " +
                "no lo es dice por qué"
        )

        steps(
            "1. Abre la Playground Vault con un modelo de chat instalado (Ajustes → Modelo " +
                "de IA).\n2. Cierra todas las notas, haz clic en Recortar una página web y pega " +
                "la dirección de un artículo de noticias o de un blog; haz clic en Recortar.\n3. " +
                "Hazlo de nuevo con https://www.youtube.com.\n4. En el chat, escribe clip " +
                "seguido de la dirección de otro artículo."
        )

        expected(
            "El paso 2 dice Descargando la página…, Escribiendo notas sobre ella… y " +
                "Revisando las notas contra el artículo…, y luego abre web sources/<el título " +
                "del artículo> con las propiedades source y clipped, notas sobre el artículo y " +
                "su texto bajo Original text. El paso 3 dice que no se encontró un artículo y no " +
                "escribe nada. El paso 4 muestra la tarjeta de siempre y recorta la página " +
                "cuando haces clic en Do it."
        )
    }
}

// The developer's request of 2026-11-11: a documentation page asks whether to clip the pages it links too.
private fun SuiteBuilder.clipOfSection() {
    manual("4.4-03", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)

        title(
            "Una página de documentación pregunta si recortar también las páginas que enlaza " +
                "bajo su ruta"
        )

        steps(
            "1. Abre la Playground Vault con un modelo de chat instalado.\n2. Cierra todas " +
                "las notas, haz clic en Recortar una página web y pega " +
                "https://www.traceloop.com/docs/openllmetry/integrations/introduction; haz clic " +
                "en Recortar.\n3. Haz clic en Esta página y 30 más y espera.\n4. En el chat (el " +
                "globo de diálogo de la izquierda) escribe clip y la misma dirección, y luego " +
                "haz clic en Only this page."
        )

        expected(
            "El paso 2 pregunta: solo esta página, o esta página y 30 más, con 2 más fuera. " +
                "El paso 3 cuenta Recortando la página n de 31 y luego abre Web " +
                "sources/Overview, cuya lista Pages enlaza la nota de cada integración en Web " +
                "sources/Overview/. El paso 4 pregunta lo mismo con dos botones; Only this page " +
                "muestra una tarjeta con una nota."
        )
    }
}

// The developer's request of 2026-11-11: thirty pages are the default, all of them when asked; on a site of the case's
// own, so no network is needed.
private fun SuiteBuilder.allOfSection() {
    automated(
        "4.4-04",
        "A documentation page offers its closest thirty pages or all of them, and All clips every one"
    ) {
        openPlayground()

        click("Clip a web page")
        click("https://example.com/an-article")
        type(StandInDocsSite.ADDRESS)
        click("Clip")
        expectText("This page and 30 more")
        click("All ${StandInDocsSite.PAGES} pages")

        expectFile(
            "$PLAYGROUND/web sources/intro/Page ${StandInDocsSite.PAGES}.md",
            containing = "Page ${StandInDocsSite.PAGES} explains"
        )

        expectFile(
            "$PLAYGROUND/web sources/Intro.md",
            containing = "[[intro/Page 1|Page 1]]"
        )

        expectFile(
            "$PLAYGROUND/web sources/Intro.md",
            containing = "[[intro/Page ${StandInDocsSite.PAGES}|Page ${StandInDocsSite.PAGES}]]"
        )
    }
}

private fun SuiteBuilder.clipWithNoBrowser() {
    automated(
        "4.4-09",
        "With no browser a clip offers to download one, with its size, and goes on by itself once it is there"
    ) {
        openPlayground()
        notekea().removeBrowser()

        click("Clip a web page")
        click("https://example.com/an-article")
        type("${StandInDocsSite.ADDRESS.substringBeforeLast('/')}/page-4")
        click("Clip")
        expectText("To read web pages Notekea needs", true)
        click(StandInBrowser.DOWNLOAD)
        expectFile("$PLAYGROUND/web sources/Page 4.md", containing = "Page 4 explains one part of the guide")
    }
}

private fun SuiteBuilder.clipWithBrowser() {
    manual("4.4-10", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)
        title("Una página se lee con el navegador de la computadora, sin ventana y sin tocar el tuyo")

        steps(
            "1. Necesitas Google Chrome o Microsoft Edge instalado.\n2. Abre la Playground Vault, cierra todas las " +
                "notas, haz clic en Recortar una página web y pega la dirección de una página que cargue su texto " +
                "poco a poco (una tienda, por ejemplo); haz clic en Recortar.\n3. Hazlo de nuevo con una página que " +
                "pida iniciar sesión.\n4. Recorta otra página y cierra Notekea mientras la lee; mira en el monitor " +
                "del sistema si quedó un Chrome o Edge que no abriste tú."
        )

        expected(
            "Nunca aparece una ventana del navegador, y en el tuyo no cambia nada. La nota del paso 2 tiene el texto " +
                "de la página. El paso 3 dice que el sitio la rechazó o que no hay un artículo, y no escribe nada. " +
                "Tras el paso 4 no queda ningún navegador abierto por Notekea."
        )
    }
}

private fun SuiteBuilder.review() {
    automated(
        "4.6-01",
        "Study cards written in a note are reviewed, and Good writes the next date in the note"
    ) {
        Files.writeString(file("$PLAYGROUND/$CARDS"), "# Capitals\n\n#flashcards\n\n$QUESTION::$ANSWER\n")
        openPlayground()
        clickIcon("Study cards")
        expectText(QUESTION, true)
        expectNoText(ANSWER)
        click("Show answer")
        expectText(ANSWER, true)
        click("Good")
        expectText("All done for today", true)
        expectFile("$PLAYGROUND/$CARDS", containing = "<!--SR:!")
    }
}

private fun SuiteBuilder.madeCards() {
    manual("4.6-02", ManualReason.COSTLY) {
        prepare(PLAYGROUND)

        title(
            "El chat crea tarjetas de estudio de una nota, y se repasan en Tarjetas de " +
                "estudio"
        )

        steps(
            "1. Con un modelo de chat instalado (Ajustes → Modelo de IA), abre " +
                "Recipes/Arepas en la Playground Vault.\n2. Abre el chat (el globo de diálogo en " +
                "la barra estrecha de la izquierda) y pide: make study cards from this note.\n3. " +
                "Haz clic en Do it en la tarjeta.\n4. Haz clic en Tarjetas de estudio (el " +
                "birrete en la barra estrecha)."
        )

        expected(
            "La tarjeta del paso 2 muestra preguntas que la nota responde, cada una con su " +
                "respuesta. El paso 3 las agrega al final de Arepas bajo un encabezado " +
                "Flashcards con #flashcards. El paso 4 las muestra una a una."
        )
    }
}
