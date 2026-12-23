package app.notekea.core.platform.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkProblem
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

/** What is handed to the system to open, and what is said when it cannot be. */
class DesktopLinkOpenerTest {
    private val opened = mutableListOf<String>()

    private val opener = DesktopLinkOpener(JvmAppDispatchers()) { uri ->
        if (uri.scheme == UNKNOWN) throw IOException("No application knows how to open $uri")
        opened += uri.toString()
    }

    @Test
    fun `any address a note can hold is opened or refused, never thrown`() {
        val outcomes = listOf(
            "https://a.com/x[1]",
            " https://españa.es/50%?q={a} ",
            "mailto:ana@a.com",
            "obsidian://open?vault=Mis notas",
            "file:///usr/bin/sh",
            "$UNKNOWN://x",
            "https://",
            "bin/sh"
        ).map { runBlocking { opener.open(it) } }

        val success = Outcome.Success(Unit)
        val failed = Outcome.Failure(LinkProblem.FAILED)

        assertEquals(
            List(4) { success } + Outcome.Failure(LinkProblem.LOCAL) + List(3) { failed },
            outcomes
        )

        assertEquals(
            listOf(
                "https://a.com/x%5B1%5D",
                "https://españa.es/50%25?q=%7Ba%7D",
                "mailto:ana@a.com",
                "obsidian://open?vault=Mis%20notas"
            ),
            opened
        )
    }

    private companion object {
        const val UNKNOWN = "noapp"
    }
}
