package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry

internal object PlanPaths {
    data class Origin(val path: RelativePath, val maker: ActionStep?)

    tailrec fun originOf(path: RelativePath, before: List<ActionStep>): Origin {
        val last = before.lastOrNull() ?: return Origin(path, null)
        if (path in last.made) return Origin(path, last)

        val moved = last.moves.firstOrNull { (_, to) -> path.isWithin(to) }
        val there = moved?.let { (from, to) -> path.rebased(to, from) } ?: path
        return originOf(there, before.dropLast(1))
    }

    /** Of [step], each path as it was before the steps of its card that come first. */
    fun atStart(step: ActionStep, before: List<ActionStep>): ActionStep = step.at { originOf(it, before).path }

    fun endOf(path: RelativePath, steps: List<ActionStep>): RelativePath = steps.fold(path) { at, step ->
        val moved = step.moves.firstOrNull { (from, _) -> at.isWithin(from) }
        moved?.let { (from, to) -> at.rebased(from, to) } ?: at
    }

    fun filesAfter(steps: List<ActionStep>, files: List<RelativePath>): List<RelativePath> =
        steps.fold(files) { now, step -> now.map { endOf(it, listOf(step)) } + step.made }

    fun noteAt(
        path: RelativePath,
        before: List<ActionStep>,
        notes: Collection<NoteEntry>
    ): NoteEntry? {
        val origin = originOf(path, before)
        val isReplaced = origin.maker != null && isLeft(origin.path, before.take(before.lastIndexOf(origin.maker)))
        return notes.firstOrNull { it.file.path == origin.path }.takeUnless { isReplaced }
    }

    private fun isLeft(path: RelativePath, steps: List<ActionStep>): Boolean {
        val isTrashed = steps.any { step -> step.kind == ActionKind.TRASH && step.entries.any { path.isWithin(it) } }
        return isTrashed || endOf(path, steps) != path
    }

    fun changesOf(path: RelativePath, before: List<ActionStep>): List<ActionStep> {
        val origin = originOf(path, before)

        return before.filterIndexed { index, step ->
            step.notes.any { originOf(it, before.take(index)) == origin }
        }
    }

    fun of(
        steps: List<ActionStep>,
        left: Set<Int> = emptySet(),
        placed: Map<Int, ActionStep> = emptyMap()
    ): List<ActionStep> {
        val places = mutableListOf<Pair<RelativePath, RelativePath>>()

        fun placeOf(path: RelativePath): RelativePath = places
            .lastOrNull { path.isWithin(it.first) }
            ?.let { path.rebased(it.first, it.second) }
            ?: path

        return steps.mapIndexed { index, step ->
            val there = placed[index] ?: step.at(::placeOf)
            val isLeft = index in left

            places += step.made.zip(if (isLeft) emptyList() else there.made)

            places += step.moves.zip(there.moves) { planned, moved ->
                planned.second to if (isLeft) moved.first else moved.second
            }

            there
        }
    }

    fun makersOf(steps: List<ActionStep>): List<Set<Int>> {
        val made = mutableMapOf<RelativePath, Int>()

        return steps.mapIndexed { index, step ->
            val makers = step.needed.mapNotNull { made[it] }.toSet()

            step.moves.forEach { (from, to) ->
                val moved = made.filterKeys { it.isWithin(from) }
                made -= moved.keys
                made += moved.mapKeys { it.key.rebased(from, to) }
            }

            step.made.forEach { made[it] = index }
            makers
        }
    }

    private fun ActionStep.at(placeOf: (RelativePath) -> RelativePath): ActionStep = copy(
        notes = notes.map(placeOf),
        folder = folder?.let(placeOf),
        target = target?.let(placeOf),
        template = template?.let(placeOf),
        content = content.map { it.copy(path = placeOf(it.path)) },
        places = places.mapKeys { placeOf(it.key) },
        overwritten = overwritten.mapKeys { placeOf(it.key) }
    )
}
