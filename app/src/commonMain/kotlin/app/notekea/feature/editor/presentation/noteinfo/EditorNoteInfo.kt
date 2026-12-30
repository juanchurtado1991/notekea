package app.notekea.feature.editor.presentation.noteinfo

import app.notekea.core.notes.domain.cards.StudyDeck
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.feature.editor.presentation.viewmodel.EditorDates
import app.notekea.feature.editor.presentation.viewmodel.EditorHost
import kotlinx.coroutines.withContext

internal class EditorNoteInfo(
    private val host: EditorHost,
    private val vaultPath: String,
    private val noteInfoTools: NoteInfoTools,
    private val dates: EditorDates,
    private val onError: (Throwable) -> Unit
) {
    private val outlineFinder = OutlineFinder()

    suspend fun read(body: String) {
        val note = host.state.value.notePath ?: return
        val outline = outlineFinder.headings(body)
        val properties = host.state.value.propertiesSource

        val isDeck = StudyDeck.isTagged(FrontmatterBlocks.headerOf(properties = properties) + body)

        host.reduce {
            if (it.notePath == note) it.copy(outline = outline, isDeck = isDeck) else it
        }

        val tags = propertyTagsOf(host.state.value.properties)

        val stats = withContext(noteInfoTools.dispatchers.default) {
            noteInfoTools.getNoteStats(body, tags)
        }

        host.reduce {
            if (it.notePath == note) it.copy(info = it.info.copy(stats)) else it
        }
    }

    fun readTimes() {
        val note = host.state.value.notePath ?: return

        host.launch(onError) {
            val times = noteInfoTools.noteTimesReader.times(vaultPath, note)

            host.reduce {
                if (it.notePath != note) return@reduce it

                it.copy(
                    info = it.info.copy(
                        createdAt = times.createdAt?.let(dates::momentOf),
                        modifiedAt = times.modifiedAt?.let(dates::momentOf)
                    )
                )
            }
        }
    }

    private fun propertyTagsOf(content: FrontmatterContent): List<String> = (content as? FrontmatterContent.Properties)
        ?.properties
        .orEmpty()
        .filter { PropertyKeys.isTags(it.key) }
        .flatMap { (it.value as? PropertyValue.Items)?.items.orEmpty() }
}
