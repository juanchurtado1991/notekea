package app.notekea.chat.presentation.model

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.FeedbackExpected
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.context.WorkContext
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.CompletableDeferred

sealed interface ChatIntent {
    data class OnQuestionChange(val text: String) : ChatIntent

    data object OnSend : ChatIntent

    /** Stop (`Esc`): what was written is kept. */
    data object OnStop : ChatIntent

    data class OnScopeSelect(val scope: ChatScope) : ChatIntent

    /** A citation or a source was clicked: its note opens with the passage selected. */
    data class OnSourceClick(val source: AnswerSource) : ChatIntent

    /** Asks the question of [id] again, after it failed. */
    data class OnRetry(val id: Long) : AnswerButton

    /** The thumbs up ([isGood]) or down on how entry [id] went; the same thumb again takes it back. */
    data class OnFeedback(
        val id: Long,
        val isGood: Boolean
    ) : FeedbackIntent

    /** What the person says of an answer already there, kept with it. */
    sealed interface FeedbackIntent : ChatIntent

    /**
     * A button under an answer that asks or keeps something: done only while no turn is answering, as no second
     * turn runs beside one; else nothing it goes with is kept, and the offer it answers stays open.
     */
    sealed interface AnswerButton : ChatIntent

    /** A button that asks a turn following entry [id]. */
    sealed interface FollowIntent : AnswerButton {
        val id: Long
    }

    /**
     * Save as note under entry [id]'s answer: [request], in the reply's language, is asked with the answer as the new
     * note's text.
     */
    data class OnAnswerSave(
        override val id: Long,
        val request: String
    ) : FollowIntent

    /** New note of the offer to keep what the web said under entry [id]: [request] asked, and the offer goes. */
    data class OnWebSave(
        override val id: Long,
        val request: String
    ) : FollowIntent

    /** The offer to keep what the web said under entry [id], answered: it goes. */
    data class OnWebSaveClose(val id: Long) : FeedbackIntent, AnswerButton

    /** What the person expected of entry [id], chosen under its thumbs down. */
    data class OnFeedbackExpected(
        val id: Long,
        val expected: FeedbackExpected
    ) : FeedbackIntent

    data object OnClearHistory : ChatIntent

    /** Copy chat: the whole conversation on the clipboard, to report an answer that went wrong. */
    data object OnCopyChat : ChatIntent

    /** Compact chat: what the chat remembers of itself written short. */
    data object OnCompact : ChatIntent

    data object OnModelSettingsOpen : ChatIntent

    /** The panel shows the chat: the model in use is looked at again, a download may have ended meanwhile. */
    data object OnShown : ChatIntent

    /** Another model was put in use, or an installation ended: the model in use is looked at again. */
    data object OnModelChange : ChatIntent

    /** The vault is about to close: [done] completes once the changes under way and their history are written. */
    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : ChatIntent

    data class OnNotesChange(
        val notes: Collection<NoteEntry>,
        val charts: Collection<RelativePath> = emptyList(),
        val folders: Collection<RelativePath> = emptyList()
    ) : ChatIntent

    data class OnIndexChange(val isReady: Boolean) : ChatIntent

    data class OnActiveNoteChange(val path: RelativePath?) : ChatIntent

    /** Where the person is, and what of it the model is told. */
    sealed interface WorkIntent : ChatIntent

    /** Where the person is changed: the tab, the section the cursor is in or the selection. */
    data class OnWorkChange(val working: WorkContext?) : WorkIntent

    /** The place's chip clicked: where the person is is told to the model, until they move somewhere else. */
    data object OnWorkShare : WorkIntent

    /** A context chip's ×: that part is not told to the model until the person moves somewhere else. */
    data class OnWorkRemove(val part: WorkPart) : WorkIntent

    /** The action card of an entry: Do it, Cancel, or Undo once done. */
    sealed interface CardIntent : ChatIntent

    data class OnActionConfirm(val id: Long) : CardIntent

    /** The card's step [step] is to create its note in [folder]. */
    data class OnActionPlace(
        val id: Long,
        val step: Int,
        val folder: RelativePath
    ) : CardIntent

    /** The card's step [step] checked again, or left out of what Do it makes. */
    data class OnActionStepToggle(
        val id: Long,
        val step: Int
    ) : CardIntent

    /** The card's changes to today's note are to go to [note], or to a new one when null. */
    data class OnActionDayChoose(
        val id: Long,
        val note: RelativePath?
    ) : CardIntent

    data class OnActionCancel(val id: Long) : CardIntent

    data class OnActionUndo(val id: Long) : CardIntent

    /**
     * The request a help answer offers ([ChatEntry.offered]): done at once, or put in the question field when it has
     * a "…" to finish.
     */
    data class OnOfferedClick(override val id: Long) : FollowIntent

    /** The vault's web sources, looked in for what its notes do not answer. */
    sealed interface SiteIntent : ChatIntent

    /** "Look in wordpress.org": the pages of the vault's web sources' sites that may answer turn [id]. */
    data class OnSiteSearch(val id: Long) : SiteIntent

    /** A page found there, ticked or not, to be clipped. */
    data class OnSitePageToggle(
        val id: Long,
        val url: String
    ) : SiteIntent

    /** "Clip and answer": the ticked pages join their section, and the question is answered from them. */
    data class OnSiteClip(val id: Long) : SiteIntent, AnswerButton

    /**
     * A request from elsewhere in the window (a folder's "Make study cards"): a new task of the vault, without the file
     * dropped or the question back, and what the person is typing stays.
     */
    data class OnRequest(val text: String) : ChatIntent

    /**
     * A question the chat suggested under entry [id]'s answer ([FollowUps]), or an answer it offered to choose:
     * asked as following that entry, of what it was asked of.
     */
    data class OnFollowUp(
        override val id: Long,
        val text: String
    ) : FollowIntent

    /** The web search offered under entry [id], shown as the message [request]. */
    data class OnWebSearch(
        override val id: Long,
        val request: String
    ) : FollowIntent

    /** A file dropped on the chat: taken, dragged over, removed, or asked of with one of its actions. */
    sealed interface AttachIntent : ChatIntent

    /** Files dropped on the chat: the first one Notekea reads is taken. */
    data class OnFilesDrop(val paths: List<String>) : AttachIntent

    /** A drag carrying files is over the chat ([isOver]) or has left it. */
    data class OnDropOver(val isOver: Boolean) : AttachIntent

    /** The × of the file taken: the next request goes without it. */
    data object OnAttachedRemove : AttachIntent

    /** An action of the file taken (Create a note, Notes by topic, Study cards): [request] asked with its text. */
    data class OnAttachedAsk(val request: String) : AttachIntent

    /** What the chat's memory and the sources found on the web are asked, acted on apart from the rest. */
    sealed interface MemoryIntent : ChatIntent

    /** Remember was ticked under a question back and an answer chosen: [line] goes into the chat's memory. */
    data class OnRemember(val line: String) : MemoryIntent, AnswerButton

    /** Forget, on a step that used a line of the chat's memory: [line] is taken out of it. */
    data class OnMemoryForget(val line: String) : MemoryIntent

    /** A source found on the web ticked or unticked, by its [url], under the entry [id]. */
    data class OnSourceToggle(
        val id: Long,
        val url: String
    ) : MemoryIntent

    /** Always or never trust the site [domain]: a line of the memory's Sources. */
    data class OnSourceTrust(
        val domain: String,
        val isTrusted: Boolean
    ) : MemoryIntent

    /** Read the ticked sources of the entry [id]: the request is asked again with their addresses. */
    data class OnSourcesRead(val id: Long) : MemoryIntent, AnswerButton

    /** The answer to "only this page, or the pages it links too?" ([ChatEntry.sectionAsked]), asked as a request. */
    data class OnSectionChoose(
        override val id: Long,
        val isWhole: Boolean,
        val isEvery: Boolean = false,
        // How many levels of links are followed: the pages the page links, then those they link…
        val depth: Int = 1
    ) : FollowIntent

    /** A row of a table the chat found: its note opens, at the task's line for a task. */
    data class OnFoundClick(val row: FoundRow) : ChatIntent
}
