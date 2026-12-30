package app.notekea.feature.chat.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.FeedbackExpected
import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.context.WorkContext
import kotlinx.coroutines.CompletableDeferred

sealed interface ChatIntent {
    data class OnQuestionChange(val text: String) : ChatIntent

    data class OnPaste(val text: String) : ChatIntent

    data object OnSend : ChatIntent

    data object OnStop : ChatIntent

    data class OnScopeSelect(val scope: ChatScope) : ChatIntent

    data class OnSourceClick(val source: AnswerSource) : ChatIntent

    data class OnRetry(val id: Long) : AnswerButton

    data class OnFeedback(val id: Long, val isGood: Boolean) : FeedbackIntent

    sealed interface FeedbackIntent : ChatIntent

    /** Done only while no turn is answering; otherwise the offer it answers stays open. */
    sealed interface AnswerButton : ChatIntent

    sealed interface FollowIntent : AnswerButton {
        val id: Long
    }

    data class OnAnswerSave(override val id: Long, val request: String) : FollowIntent

    data class OnWebSave(override val id: Long, val request: String) : FollowIntent

    data class OnWebSaveClose(val id: Long) : FeedbackIntent, AnswerButton

    data class OnFeedbackExpected(val id: Long, val expected: FeedbackExpected) : FeedbackIntent

    data object OnClearHistory : ChatIntent

    data object OnCopyChat : ChatIntent

    data object OnCompact : ChatIntent

    data object OnModelSettingsOpen : ChatIntent

    data object OnShown : ChatIntent

    data object OnModelChange : ChatIntent

    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : ChatIntent

    data class OnNotesChange(
        val notes: Collection<NoteEntry>,
        val charts: Collection<RelativePath> = emptyList(),
        val folders: Collection<RelativePath> = emptyList()
    ) : ChatIntent

    data class OnIndexChange(val isReady: Boolean) : ChatIntent

    data class OnActiveNoteChange(val path: RelativePath?) : ChatIntent

    sealed interface WorkIntent : ChatIntent

    data class OnWorkChange(val working: WorkContext?) : WorkIntent

    data object OnWorkShare : WorkIntent

    data class OnWorkRemove(val part: WorkPart) : WorkIntent

    sealed interface CardIntent : ChatIntent

    data class OnActionConfirm(val id: Long) : CardIntent

    data class OnActionPlace(
        val id: Long,
        val step: Int,
        val folder: RelativePath
    ) : CardIntent

    data class OnActionStepToggle(val id: Long, val step: Int) : CardIntent

    data class OnActionDayChoose(val id: Long, val note: RelativePath?) : CardIntent

    data class OnActionCancel(val id: Long) : CardIntent

    data class OnActionUndo(val id: Long) : CardIntent

    data class OnOfferedClick(override val id: Long) : FollowIntent

    sealed interface SiteIntent : ChatIntent

    data class OnSiteSearch(val id: Long) : SiteIntent

    data class OnSiteSearchStop(val id: Long) : SiteIntent

    data class OnSitePageToggle(val id: Long, val url: String) : SiteIntent

    data class OnSiteClip(val id: Long) : SiteIntent, AnswerButton

    data class OnRequest(val text: String) : ChatIntent

    data class OnFollowUp(override val id: Long, val text: String) : FollowIntent

    data class OnWebSearch(override val id: Long, val request: String) : FollowIntent

    sealed interface AttachIntent : ChatIntent

    data class OnFilesDrop(val paths: List<String>) : AttachIntent

    data class OnDropOver(val isOver: Boolean) : AttachIntent

    data object OnAttachedRemove : AttachIntent

    data class OnAttachedAsk(val request: String) : AttachIntent

    sealed interface MemoryIntent : ChatIntent

    data class OnRemember(val line: String) : MemoryIntent, AnswerButton

    data class OnMemoryForget(val line: String) : MemoryIntent

    data class OnSourceToggle(val id: Long, val url: String) : MemoryIntent

    data class OnSourceTrust(val domain: String, val isTrusted: Boolean) : MemoryIntent

    data class OnSourcesRead(val id: Long) : MemoryIntent, AnswerButton

    data class OnSectionChoose(
        override val id: Long,
        val isWhole: Boolean,
        val isEvery: Boolean = false,
        val depth: Int = 1
    ) : FollowIntent

    data class OnFoundClick(val row: FoundRow) : ChatIntent
}
