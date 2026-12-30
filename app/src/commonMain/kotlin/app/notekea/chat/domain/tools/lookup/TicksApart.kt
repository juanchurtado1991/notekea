package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.tasks.CrossedTask
import app.notekea.core.notes.domain.tasks.CrossedTasks

internal object TicksApart {
    fun of(note: NoteEntry, context: ToolContext): String {
        if (context.routed != WorkKind.ASK) return ""

        val apart = CrossedTasks
            .of(context.looked)
            .filter {
                it.list == note || it.named == note
            }.take(MOST)

        if (apart.isEmpty()) return ""

        return apart.joinToString(prefix = START, separator = "; ", postfix = END) { written(it) }
    }

    private fun written(crossed: CrossedTask): String {
        val box = if (crossed.isDone) "ticked" else "not ticked"

        return "${crossed.named.file.path.nameWithoutExtension} is $box in ${crossed.list.file.path.bare()}, its own " +
            "note says ${crossed.property}: ${crossed.isChecked}"
    }

    private const val START = "\n(Two places say opposite things: "

    private const val END =
        ". If both are about what is asked, answer from the place the request names and say what the other one says; " +
            "when it names neither, give both.)"

    private const val MOST = 12
}
