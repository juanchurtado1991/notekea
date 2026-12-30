package app.notekea.feature.chat.domain.prompt

import app.notekea.feature.chat.data.GhostModelJson
import kotlin.test.Test
import kotlin.test.assertEquals

class OverviewKindTest {
    @Test
    fun `an overview tells each note in its own words, and a layout makes the changes worth making`() {
        val summary = askedOf(OverviewKind.SUMMARY)
        val short = askedOf(OverviewKind.SHORT)
        val better = askedOf(OverviewKind.BETTER)
        val folders = askedOf(OverviewKind.FOLDERS)

        assertEquals(
            List(8) { true },
            listOf(
                "never the map's words copied out" in summary,
                "A property goes by its own name as the map gives it" in summary,
                "each of its notes that has a due date, a status or a goal" in short,
                "nor a fault or a disagreement the app did not find" in better,
                "each change the map shows is worth making" in folders,
                "say the folders are fine as they are" in folders,
                "only the notes that would change folder" in folders,
                "A note is never a folder, nor are the notes at the root" in folders
            )
        )
    }

    @Test
    fun `a reply names one kind or two, a short summary being one, and none is a summary`() {
        val replies = listOf(
            "{\"asks\":[\"short\",\"summary\"]}",
            "{\"asks\":[\"summary\",\"better\"]}",
            "{\"asks\":["
        )

        assertEquals(
            listOf(
                listOf(OverviewKind.SHORT),
                listOf(OverviewKind.SUMMARY, OverviewKind.BETTER),
                listOf(OverviewKind.SUMMARY)
            ),
            replies.map { OverviewKind.of(GhostModelJson().fields(it)) }
        )
    }

    @Test
    fun `what the app found is given only to be told`() {
        val given = OverviewKind.entries.filter { kind ->
            FOUND in askedOf(kind)
        }

        assertEquals(listOf(OverviewKind.BETTER), given)
    }

    private fun askedOf(kind: OverviewKind): String = OverviewPrompt
        .messages(
            "my vault",
            listOf(kind),
            emptyList(),
            found = listOf(FOUND)
        ).first()
        .text

    private companion object {
        const val FOUND = "Open task past its date"
    }
}
