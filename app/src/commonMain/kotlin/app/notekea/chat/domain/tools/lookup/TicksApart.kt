package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/**
 * Where a list's box and the yes-or-no property of the note it links say opposite things, said to the model with both
 * sides: from one of them alone it answered as if the other did not exist (practice of 2026-12-19). The code compares
 * them, in any language; whether the box and the property mean the same is the model's to judge.
 */
internal object TicksApart {
    /** The differences a reading of [note] meets, as its list or as the note a list names; empty with none. */
    fun of(note: NoteEntry, context: ToolContext): String {
        // A change works on what it was asked: told of another place, it would change that one too.
        if (context.routed != WorkKind.ASK) return ""

        val apart = apartIn(notes = context.looked)
            .filter {
                it.list == note || it.named == note
            }
            .take(n = MOST)

        if (apart.isEmpty()) return ""

        return apart.joinToString(prefix = START, separator = "; ", postfix = END) { it.written() }
    }

    // A box is about a note when its whole line is that note's name, as a link reads; a name two notes share is none's.
    private fun apartIn(notes: Collection<NoteEntry>): List<Apart> {
        val byName = notes
            .filter {
                checkedOf(note = it) != null
            }
            .groupBy { it.file.path.nameWithoutExtension.lowercase() }
            .mapNotNull { (name, sharing) ->
                sharing.singleOrNull()?.let {
                    name to it
                }
            }
            .toMap()

        return notes.flatMap { list ->
            list.metadata.tasks.mapNotNull { task ->
                byName[task.text.trim().lowercase()]
                    ?.takeIf {
                        checkedOf(note = it)?.second != task.isDone
                    }
                    ?.let { Apart(list = list, named = it, isTicked = task.isDone) }
            }
        }
    }

    // The one yes-or-no property of [note]; with two, nothing tells which one a box is about.
    private fun checkedOf(note: NoteEntry): Pair<String, Boolean>? = note
        .metadata
        .properties
        .mapNotNull { property ->
            (property.value as? PropertyValue.Checkbox)?.let {
                property.key to it.isChecked
            }
        }
        .singleOrNull()

    private class Apart(
        val list: NoteEntry,
        val named: NoteEntry,
        val isTicked: Boolean
    ) {
        fun written(): String {
            val box = if (isTicked) "ticked" else "not ticked"
            val property = checkedOf(note = named)?.let { (key, isChecked) -> "$key: $isChecked" }

            return "${named.file.path.nameWithoutExtension} is $box in ${list.file.path.bare()}, its own note " +
                "says $property"
        }
    }

    private const val START = "\n(Two places say opposite things: "

    private const val END =
        ". If both are about what is asked, answer from the place the request names and say what the other one says; " +
            "when it names neither, give both.)"

    private const val MOST = 12
}
