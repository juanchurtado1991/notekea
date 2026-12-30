package app.notekea.feature.chat.domain.understand

import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.replies.HelpGuideSource
import app.notekea.feature.chat.domain.replies.HelpTopicReader
import app.notekea.feature.chat.domain.skill.Skill
import app.notekea.feature.chat.domain.turn.TurnTask

internal class TurnUnderstanding(
    private val router: TurnRouter,
    private val topicReader: HelpTopicReader,
    private val helpGuide: HelpGuideSource?
) {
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

    suspend fun isAboutPerson(task: String): Boolean = router.isAboutPerson(task) != false

    private suspend fun guidedOf(route: TurnRoute, task: String): TurnRoute {
        if (route.kind != WorkKind.HELP || helpGuide == null) return route
        val topics = topicReader.topicsOf(task, helpGuide.load())
        return if (topics?.isEmpty() == true) route.copy(WorkKind.ASK) else route.copy(topics = topics)
    }
}
