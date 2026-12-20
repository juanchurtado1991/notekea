package app.notekea.editor.presentation.noteinfo

import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.StudyDeck
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.editor.presentation.viewmodel.EditorDates
import app.notekea.editor.presentation.viewmodel.EditorHost
import app.notekea.editor.presentation.viewmodel.EditorReadings
import kotlinx.coroutines.withContext

/**
 * What the editor tells about the open note besides its text: its outline, and what it holds and when
 * its file was created and modified for Note info. The outline and the counts are read once typing pauses
 * ([EditorReadings] decides when), so typing is never held up.
 */
internal class EditorNoteInfo(
    private val host: EditorHost,
    private val vaultPath: String,
    private val noteInfoTools: NoteInfoTools,
    private val dates: EditorDates
) {
    private val outlineFinder = OutlineFinder()

    /**
     * Reads [body], the open note's text once typing paused: its headings and whether it is a deck's, then what it
     * holds, counted away from the UI thread (links are parsed). Shown only if the same note is still open.
     */
    suspend fun read(body: String) {
        val note = host.state.value.notePath ?: return
        val outline = outlineFinder.headings(text = body)
        val properties = host.state.value.propertiesSource

        val isDeck =
            StudyDeck.isTagged(text = FrontmatterBlocks.headerOf(properties = properties) + body)

        host.reduce {
            if (it.notePath == note) it.copy(outline = outline, isDeck = isDeck) else it
        }

        val tags = propertyTagsOf(content = host.state.value.properties)

        val stats = withContext(context = noteInfoTools.dispatchers.default) {
            noteInfoTools.getNoteStats(body = body, propertyTags = tags)
        }

        host.reduce {
            if (it.notePath == note) it.copy(info = it.info.copy(stats = stats)) else it
        }
    }

    /** Reads when the note's file was created and modified. */
    fun readTimes() {
        val note = host.state.value.notePath ?: return

        host.launch {
            val times = noteInfoTools.noteTimesReader.times(vaultPath = vaultPath, path = note)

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

    /** The tags listed in the note's properties, which Note info counts with the text's. */
    private fun propertyTagsOf(content: FrontmatterContent): List<String> =
        (content as? FrontmatterContent.Properties)
            ?.properties
            .orEmpty()
            .filter { PropertyKeys.isTags(key = it.key) }
            .flatMap { (it.value as? PropertyValue.Items)?.items.orEmpty() }
}
