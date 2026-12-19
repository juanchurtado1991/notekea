package app.notekea.chat.domain.understand

import app.notekea.chat.domain.replies.HelpGuideSource
import app.notekea.chat.domain.skill.Skill
import app.notekea.core.notes.domain.NoteEntry

/**
 * What a request is understood as before its turn starts, decided here in this order: the [router]'s route (the
 * kind of work, its skill, the web, a private person), then a question of how that the guide has no topic for is
 * asked of the notes, then talk that names a note is the work of a change ([NamedInTalk]).
 */
internal class TurnUnderstanding(
    private val router: TurnRouter,
    private val helpGuide: HelpGuideSource?
) {
    /** The route of [task], the first message of its chat when [isFirst], in a vault of [notes] and [skills]. */
    suspend fun routeOf(
        task: String,
        skills: List<Skill>,
        notes: Collection<NoteEntry>,
        isFirst: Boolean
    ): TurnRoute {
        val routed = router.route(task = task, skills = skills)
        val isAsk = isOffGuide(route = routed, task = task)
        val guided = if (isAsk) routed.copy(kind = WorkKind.ASK) else routed
        return NamedInTalk.routed(route = guided, task = task, notes = notes, isFirst = isFirst)
    }

    // Whether [task] asks to find out about a private person, asked once a turn at most: by the route of a request
    // for the web, else by the turn's end when it would offer the web, which keeps the answer in the turn's state.
    suspend fun isAboutPerson(task: String): Boolean = router.isAboutPerson(task = task)

    // "How do I make a click listener in Android?" asks how, but of no topic of Notekea's guide: it is no help with
    // the app, which would only say Notekea cannot do it, and the notes answer it or the web is offered.
    private suspend fun isOffGuide(route: TurnRoute, task: String): Boolean {
        val guide = helpGuide ?: return false
        return route.kind == WorkKind.HELP && guide.load().about(question = task).isEmpty()
    }
}
