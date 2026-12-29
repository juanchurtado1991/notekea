package app.notekea.chat.domain.understand

import app.notekea.chat.domain.replies.HelpGuideSource
import app.notekea.chat.domain.replies.HelpTopicReader
import app.notekea.chat.domain.skill.Skill
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteEntry

/**
 * How a request is understood before its turn, in this order: the [router]'s route, then a how-to question the guide
 * has no topic for goes to the notes, then talk that names a note becomes a change ([NamedInTalk]).
 */
internal class TurnUnderstanding(
    private val router: TurnRouter,
    private val topicReader: HelpTopicReader,
    private val helpGuide: HelpGuideSource?
) {
    /** The route of [task], the first message of its chat when [isFirst], in a vault of [notes] and [skills]. */
    suspend fun routeOf(
        task: TurnTask,
        skills: List<Skill>,
        notes: Collection<NoteEntry>,
        isFirst: Boolean
    ): TurnRoute {
        val routed = router.route(task, skills)
        val guided = guidedOf(routed, task.text)
        return NamedInTalk.routed(guided, task.text, notes, isFirst)
    }

    // Whether [task] asks to find out about a private person, asked once a turn at most: by the route of a request
    // for the web, else by the turn's end when it would offer the web, which keeps the answer in the turn's state.
    // Not read, it may be one.
    suspend fun isAboutPerson(task: String): Boolean = router.isAboutPerson(task) != false

    // "How do I make a click listener in Android?" asks how, but of no topic of Notekea's guide: it is no help with
    // the app, whose guide says nothing of it, and the notes answer it or the web is offered. Not read, it stays help.
    // The topics found go on with the route, for the answer to be written from.
    private suspend fun guidedOf(route: TurnRoute, task: String): TurnRoute {
        if (route.kind != WorkKind.HELP || helpGuide == null) return route
        val topics = topicReader.topicsOf(task, helpGuide.load())
        return if (topics?.isEmpty() == true) route.copy(WorkKind.ASK) else route.copy(topics = topics)
    }
}
