package app.notekea.core.notes.domain.tasks

import app.notekea.core.notes.data.NoteTaskCollector
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals

class CrossedTasksTest {
    private val scanned = NoteTaskCollector().apply {
        read("- [ ] [[Dune]]")
        read("- [x] Sapiens")
        read("- [ ] [[Emma]] by June")
        read("- [ ] [[Budget]]")
        read("- [ ] [[Atlas]]")
    }

    private val list = entry("Reading list.md", metadata = NoteMetadata.NONE.copy(tasks = scanned.tasks))

    private fun noteOf(path: String, vararg checked: String): NoteEntry = entry(
        path,
        metadata = NoteMetadata.NONE.copy(properties = checked.map { NoteProperty(it, PropertyValue.Checkbox(true)) })
    )

    @Test
    fun `a task that is only a note's name is crossed when the note's one checkbox says otherwise`() {
        val notes = listOf(
            list,
            noteOf("Books/Dune.md", "finished"),
            noteOf("Books/Sapiens.md", "finished"),
            noteOf("Books/Emma.md", "finished"),
            noteOf("Home/Budget.md", "paid"),
            noteOf("Work/Budget.md"),
            noteOf("Books/Atlas.md", "finished", "owned")
        )

        assertEquals(
            listOf("Dune finished true"),
            CrossedTasks.of(notes).map {
                "${it.named.file.path.nameWithoutExtension} ${it.property} ${it.isChecked}"
            }
        )
    }

    @Test
    fun `a task names its note however either writes its accents`() {
        val tasks = NoteTaskCollector().apply { read("- [ ] [[Caf\u00E9]]") }.tasks
        val notes = listOf(
            entry("List.md", metadata = NoteMetadata.NONE.copy(tasks = tasks)),
            noteOf("Cafe\u0301.md", "drunk")
        )

        assertEquals(listOf("drunk"), CrossedTasks.of(notes).map { it.property })
    }
}
