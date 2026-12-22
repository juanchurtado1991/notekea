package app.notekea.shell.presentation.follow

import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.domain.context.WorkPlace
import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.platform.WindowDialog
import app.notekea.shell.presentation.tabs.TabKind
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where the person is, as the chat is told: the tab, the heading over the cursor, the selection, or Settings. */
class FollowWorkTest {
    private val outline = listOf(
        OutlineHeading(1, "Arepas", 0, 0),
        OutlineHeading(2, "Ingredients", 10, 1),
        OutlineHeading(2, "Steps", 80, 1)
    )

    @Test
    fun `a note gives its section and selection, a folder and a view their own, Settings wins`() {
        val arepas = RelativePath("Recipes/Arepas.md")

        assertEquals(
            listOf(
                WorkContext(
                    WorkPlace.NOTE,
                    "Recipes/Arepas",
                    "Ingredients",
                    "salt"
                ),
                WorkContext(WorkPlace.FOLDER, "Recipes"),
                WorkContext(WorkPlace.GRAPH),
                WorkContext(WorkPlace.CHART, "Flows/Orders"),
                WorkContext(WorkPlace.SETTINGS, "Sync"),
                WorkContext(WorkPlace.SETTINGS, "About"),
                null
            ),
            listOf(
                workOf(TabKind.NOTE, arepas, selected = "salt"),
                workOf(
                    TabKind.FOLDER,
                    RelativePath("Recipes"),
                    selected = "salt"
                ),
                workOf(TabKind.GRAPH, null),
                workOf(TabKind.CHART, RelativePath("Flows/Orders.canvas")),
                workOf(TabKind.NOTE, arepas, WindowDialog.SYNC),
                workOf(TabKind.NOTE, arepas, WindowDialog.ABOUT),
                workOf(null, null)
            )
        )
    }

    @Test
    fun `the cursor under the note's own title gives no section`() {
        assertEquals(
            null,
            workContextOf(
                outline,
                2,
                TabKind.NOTE,
                RelativePath("Recipes/Arepas.md"),
                null,
                null
            )?.section
        )
    }

    private fun workOf(
        kind: TabKind?,
        path: RelativePath?,
        dialog: WindowDialog? = null,
        selected: String? = null
    ): WorkContext? = workContextOf(
        outline,
        42,
        kind,
        path,
        dialog,
        selected
    )
}
