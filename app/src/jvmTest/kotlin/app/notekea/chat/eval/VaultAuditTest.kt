package app.notekea.chat.eval

import kotlin.test.Test
import kotlin.test.assertEquals

/** The probe's audit of a conversation's vault: what was lost of it is said, a note moved or added is not. */
class VaultAuditTest {
    private fun bytes(vararg files: Pair<String, String>) = files.associate {
        it.first to it.second.toByteArray()
    }

    @Test
    fun `a file gone, a note emptied, a property and a line removed are said, a move is not`() {
        val committed = bytes(
            "Home.md" to "---\ntags: [home]\nstatus: active\n---\n# Home\nA line.",
            "Recipes/Arepas.md" to "# Arepas\nCorn.",
            "List.md" to "- egg\n- egg",
            "Old.md" to "# Old",
            "Gone.md" to "# Gone"
        )

        val now = bytes(
            "Home.md" to "---\ntags: [home]\n---\n# Home",
            "Recipes/Arepas.md" to "",
            "List.md" to "- egg",
            "Archive/Old.md" to "# Old",
            "New.md" to "# New"
        )

        assertEquals(
            expected = "gone [Gone.md]; emptied [Recipes/Arepas.md]; properties removed {Home.md=[status]}; " +
                "lines removed {Home.md=2, Recipes/Arepas.md=2, List.md=1}",
            actual = VaultAudit.said(committed = committed, now = now)
        )
    }
}
