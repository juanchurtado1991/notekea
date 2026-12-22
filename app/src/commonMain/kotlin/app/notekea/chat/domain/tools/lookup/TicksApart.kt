package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.tasks.CrossedTask
import app.notekea.core.notes.domain.tasks.CrossedTasks

/**
 * Tells the model where a list's box and the yes-or-no property of the note it links disagree, with both sides; whether
 * they mean the same is the model's to judge.
 */
internal object TicksApart {
    /** The differences a reading of [note] meets, as its list or as the note a list names; empty with none. */
    fun of(note: NoteEntry, context: ToolContext): String {
        // A change works on what it was asked: told of another place, it would change that one too.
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
