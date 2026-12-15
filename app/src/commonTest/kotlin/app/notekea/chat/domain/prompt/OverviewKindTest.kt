package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Each thing asked of the whole vault has instructions of its own. In one prompt for all, a word changed for the
 * summary changed the layout of the folders (fresh 19 and suite3 33, batch 21i).
 */
class OverviewKindTest {
    // Batch 18y: "resúmeme todo el vault en pocas líneas" copied each note's first words out (fresh 19), and "how
    // would u organize them" kept every folder, Home among them, and changed none (held-out 14). A layout told
    // the app's findings, unasked (suite3 32, batch 18z).
    @Test
    fun `an overview tells each note in its own words, and a layout makes a change`() {
        val summary = askedOf(kind = OverviewKind.SUMMARY)
        val short = askedOf(kind = OverviewKind.SHORT)
        val better = askedOf(kind = OverviewKind.BETTER)
        val folders = askedOf(kind = OverviewKind.FOLDERS)

        assertEquals(
            expected = List(size = 7) { true },
            actual = listOf(
                "never the map's words copied out" in summary,
                "A property goes by its own name as the map gives it" in summary,
                "each of its notes that has a due date, a status or a goal" in short,
                "nor a fault or a disagreement the app did not find" in better,
                "at least one change the map shows is worth making" in folders,
                "only the notes that would change folder" in folders,
                "A note is never a folder, nor are the notes at the root" in folders
            )
        )
    }

    // "Summarize my vault and tell me how to improve it" asks two things, and is given both.
    @Test
    fun `a reply names one kind or two, a short summary being one, and none is a summary`() {
        val replies = listOf(
            "{\"asks\":[\"short\",\"summary\"]}",
            "{\"asks\":[\"summary\",\"better\"]}",
            "{\"asks\":["
        )

        assertEquals(
            expected = listOf(
                listOf(OverviewKind.SHORT),
                listOf(OverviewKind.SUMMARY, OverviewKind.BETTER),
                listOf(OverviewKind.SUMMARY)
            ),
            actual = replies.map { OverviewKind.of(reply = it) }
        )
    }

    // What the app found was told in a layout, unasked: only a vault asked how it could be better is given it.
    @Test
    fun `what the app found is given only to be told`() {
        val given = OverviewKind.entries.filter { kind ->
            FOUND in askedOf(kind = kind)
        }

        assertEquals(expected = listOf(OverviewKind.BETTER), actual = given)
    }

    private fun askedOf(kind: OverviewKind): String = OverviewPrompt
        .messages(
            question = "my vault",
            kinds = listOf(kind),
            notes = emptyList(),
            found = listOf(FOUND)
        )
        .first()
        .text

    private companion object {
        const val FOUND = "Open task past its date"
    }
}
