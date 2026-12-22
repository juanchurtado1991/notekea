package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkUpdateResult

/** One-shot events of the note editor for the window around it. */
sealed interface EditorEffect {
    /** The user closed a note that was deleted outside Notekea, so nothing is selected anymore. */
    data object Closed : EditorEffect

    /** Everything pending was saved (or could not be), so the window may close. */
    data object Flushed : EditorEffect

    /** A link to [target] was clicked in [source]; it opens in a background tab when [inBackground]. */
    data class OpenLink(
        val source: RelativePath,
        val target: String,
        val kind: LinkKind,
        val inBackground: Boolean = false
    ) : EditorEffect

    /** A file Notekea shows itself (a document, a video) was clicked in the note: the window opens its tab. */
    data class OpenFile(val path: RelativePath) : EditorEffect

    data object FocusText : EditorEffect

    /** A daily note's arrow was clicked: the window opens the daily note before ([step] -1) or after ([step] 1). */
    data class DayStep(val step: Int) : EditorEffect

    /** An outline [heading] was chosen: the editor scrolls so it sits at the top of the note's view. */
    data class RevealHeading(val heading: OutlineHeading) : EditorEffect

    /** The window opens the palette to pick a note, then sends a note link to format. */
    data object RequestNoteLink : EditorEffect

    /** The window opens the tag picker with [query] (the selected text) typed, then sends a tag. */
    data class RequestTag(val query: String) : EditorEffect

    /** The star beside the title was clicked: the window toggles the bookmark of the note at [path]. */
    data class ToggleBookmark(val path: RelativePath) : EditorEffect

    /** The note's folder was clicked: the window selects the folder at [path] in the tree. */
    data class RevealFolder(val path: RelativePath) : EditorEffect

    /** The window opens the template picker, then sends the template to insert. */
    data object RequestTemplate : EditorEffect

    /** "Custom property…" was chosen: the window opens Settings → Properties. */
    data object OpenPropertySettings : EditorEffect

    /** A `#tag` was clicked: the window searches it in all notes. */
    data class SearchTag(val tag: String) : EditorEffect

    /** What could not be saved of [note] is kept in [copy], or by this pane when even that failed (null). */
    data class UnsavedKept(
        val note: RelativePath,
        val copy: RelativePath?
    ) : EditorEffect

    /** The title renamed the note from [from] to [to]; [links] is how the links to it were updated, if any. */
    data class Renamed(
        val from: RelativePath,
        val to: RelativePath,
        val links: LinkUpdateResult?
    ) : EditorEffect
}
