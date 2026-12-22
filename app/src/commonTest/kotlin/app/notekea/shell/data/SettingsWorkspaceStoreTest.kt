package app.notekea.shell.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.core.notes.domain.RelativePath
import app.notekea.shell.domain.EditorPane
import app.notekea.shell.domain.Workspace
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsWorkspaceStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()
    private val store = SettingsWorkspaceStore(
        settings,
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `each vault's panes and tabs come back as they were left, and a vault never saved has none`() =
        runTest(testDispatcher) {
            val split = Workspace(
                listOf(
                    EditorPane(
                        listOf(
                            "Recipes/Arepas.md",
                            "attachments/plate.png"
                        ).map(::RelativePath),
                        1
                    ),
                    EditorPane(listOf(RelativePath("Projects")), 0)
                ),
                1
            )

            store.write("/home/ana/Notes", split)

            store.write("/home/ana/Work", Workspace.EMPTY)

            assertEquals(
                listOf(split, Workspace.EMPTY, null),
                listOf("/home/ana/Notes", "/home/ana/Work", "/home/ana/Other").map {
                    store.read(it)
                }
            )
        }

    @Test
    fun `text that does not make a workspace is no workspace`() = runTest(
        testDispatcher
    ) {
        val key = "workspace." + VaultKeyHash.of("/v")

        val broken = listOf("x\n/0\nA.md", "0\nA.md", "3\n/0\nA.md", "0\n/5\nA.md", "0\n/0\n/0\n/0\nA.md")

        assertEquals(
            broken.map { null },
            broken.map { text ->
                settings.putString(key, text)
                store.read("/v")
            }
        )
    }
}
