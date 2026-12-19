package app.notekea.chat.presentation.model

import app.notekea.chat.domain.AnswerFeedback
import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.finish.Remembering
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.domain.writing.PastedText
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.FoundSource

/**
 * A question of the chat and its answer, keyed by [id]: [step] says where it stands, [sources] are the passages its
 * `[n]` cite, an action holds its [action], and a help answer may offer a request ([offered], "…" where they finish
 * it).
 */
data class ChatEntry(
    val id: Long,
    val question: String,
    val scope: ChatScope,
    val step: ChatStep,
    val answer: String,
    val sources: List<AnswerSource>,
    val scopeName: String?,
    val outcome: TurnOutcome?,
    val error: ChatError?,
    val action: ChatAction? = null,
    val offered: String? = null,
    // A pasted page that links pages under its path: the chat asks whether to clip only it or them too.
    val sectionAsked: SectionAsked? = null,
    // A clip of many pages under way: how far it is, shown under the step's line.
    val progress: PageProgress? = null,
    val moves: List<AgentMoveLine> = emptyList(),
    // The steps it already left, oldest first: the checked lines over the one it is on.
    val passed: List<ChatStep> = emptyList(),
    // The notes did not hold the answer: the sites of the vault's web sources it may be looked for in ([sites]),
    // then their pages that may hold it ([sitePages], null until looked for), the ones ticked [pickedPages].
    val sites: List<String> = emptyList(),
    val sitePages: List<SourcePage>? = null,
    val pickedPages: Set<String> = emptySet(),
    val isLookingInSites: Boolean = false,
    // The answers to choose from when the chat asked back in place of guessing: buttons under its question.
    val options: List<String> = emptyList(),
    // What the chosen answer can be remembered as, with a checkbox under the buttons (docs/agent-memory.md).
    val remembering: Remembering? = null,
    // The web is offered, its query the question (docs/agent-web.md): the loop found nothing in the notes, or
    // answered from them alone.
    val canSearchWeb: Boolean = false,
    // What the web offer names, in the request's own words ("ranas"); the question itself when null.
    val webTopic: String? = null,
    // The web asked for was a private person's: the chat says it does not search it (holdout web 6, 2026-12-12).
    val isPersonWithheld: Boolean = false,
    // The web pages the answer read, shown apart from the notes it cites.
    val pages: List<ReadPage> = emptyList(),
    // Sources a web search found, for the person to approve (docs/agent-web.md): the ticked ones are read.
    val foundSources: List<FoundSource> = emptyList(),
    val omittedSources: Int = 0,
    val pickedSources: Set<String> = emptySet(),
    // A turn of an earlier session: what it proposed then and how that ended, said in a line in the card's place.
    val proposal: TurnItem.Proposal? = null,
    // The note a question of the open note or its folder was asked around, which stays its own when another note
    // opens; null for the whole vault, and for a turn of an earlier session.
    val place: RelativePath? = null,
    // The language the chat replies to it in: the question's, or the chat's before it when the question is too short
    // to tell ("ok"), as the reply the model writes.
    val language: ReplyLanguage = ReplyLanguage.of(text = question),
    // The request the loop worked on: the question, unless a button or an earlier question back worded it.
    val task: String = question,
    // What the turn asked the person back, which the next message answers.
    val askedBack: String? = null,
    // What the turn sets out to do, the title of its folded steps; null until routed, and for an earlier session.
    val goal: ChatGoal? = null,
    // The person's thumbs up or down on how it went, kept with the turn.
    val feedback: AnswerFeedback? = null,
    // Keeping what the web said is offered: a turn of this session that read pages, until kept or declined. Never
    // kept in the history, so an old answer does not ask again.
    val isSaveOffered: Boolean = false
) {
    /** The request the loop works on when [reply] answers this turn's question back; [reply] alone otherwise. */
    fun taskAnswered(reply: String): String = askedBack
        ?.let { "$task${PastedText.ASKED_BACK}$it${PastedText.ANSWERS}$reply" }
        ?: reply

    /**
     * Whether the conversation keeps it, from the moment it is asked: a turn the app was closed on is shown again
     * as stopped, and a proposal with how it ended. A question about a page's links is its buttons, which a reload
     * does not bring back.
     */
    val isKept: Boolean get() = sectionAsked == null

    fun toTurn(): ChatTurn = EntryTurns.turnOf(entry = this)

    val isAnswering: Boolean get() = outcome == null

    companion object {
        /** A [turn] of the history, shown again as entry [id]. */
        fun of(turn: ChatTurn, id: Long): ChatEntry = EntryTurns.entryOf(turn = turn, id = id)
    }
}
