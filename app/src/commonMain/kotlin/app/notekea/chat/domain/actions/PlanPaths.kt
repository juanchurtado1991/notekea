package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The paths of a plan's steps, each written as the steps before it leave the vault: where a step's note is before the
 * plan, and what a later step is written as when one before it is not made, or makes its note elsewhere.
 */
internal object PlanPaths {
    /** What a step finds before its plan: the entry at [path], or the note its [maker], a step before it, makes there. */
    data class Origin(
        val path: RelativePath,
        val maker: ActionStep?
    )

    /** Where what a step after [before] finds at [path] comes from, followed back through their moves and renames. */
    tailrec fun originOf(path: RelativePath, before: List<ActionStep>): Origin {
        val last = before.lastOrNull() ?: return Origin(path, null)
        if (path in last.made) return Origin(path, last)

        val moved = last.moves.firstOrNull { (_, to) -> path.isWithin(to) }
        val there = moved?.let { (from, to) -> path.rebased(to, from) } ?: path
        return originOf(there, before.dropLast(1))
    }

    /** Where the entry at [path] is once [steps] are made, followed through their moves and renames. */
    fun endOf(path: RelativePath, steps: List<ActionStep>): RelativePath = steps.fold(path) { at, step ->
        val moved = step.moves.firstOrNull { (from, _) -> at.isWithin(from) }
        moved?.let { (from, to) -> at.rebased(from, to) } ?: at
    }

    /** The vault's [files] once [steps] are made: those they move where they go, and those they make. */
    fun filesAfter(steps: List<ActionStep>, files: List<RelativePath>): List<RelativePath> =
        steps.fold(files) { now, step -> now.map { endOf(it, listOf(step)) } + step.made }

    /**
     * The one of [notes], the vault's now, that a step after [before] finds at [path]; null when it holds none, or one
     * the plan takes away before it makes another there.
     */
    fun noteAt(
        path: RelativePath,
        before: List<ActionStep>,
        notes: Collection<NoteEntry>
    ): NoteEntry? {
        val origin = originOf(path, before)
        val isReplaced = origin.maker != null && isLeft(origin.path, before.take(before.lastIndexOf(origin.maker)))
        return notes.firstOrNull { it.file.path == origin.path }.takeUnless { isReplaced }
    }

    // Whether [steps] move what is at [path] elsewhere, or to the trash.
    private fun isLeft(path: RelativePath, steps: List<ActionStep>): Boolean {
        val isTrashed = steps.any { step -> step.kind == ActionKind.TRASH && step.entries.any { path.isWithin(it) } }
        return isTrashed || endOf(path, steps) != path
    }

    /** Those of [before] that act on what a step after them finds at [path], wherever it was then. */
    fun changesOf(path: RelativePath, before: List<ActionStep>): List<ActionStep> {
        val origin = originOf(path, before)

        return before.filterIndexed { index, step ->
            step.notes.any { originOf(it, before.take(index)) == origin }
        }
    }

    /**
     * [steps] when those [left] are not made and the [placed] ones, by their index, are made so instead: a step on an
     * entry one of them would have moved finds it where it stays, and on a note made elsewhere, there.
     */
    fun of(
        steps: List<ActionStep>,
        left: Set<Int> = emptySet(),
        placed: Map<Int, ActionStep> = emptyMap()
    ): List<ActionStep> {
        // Where each path the steps so far make or move to is instead, the latest last.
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

    /** For each of [steps], those before it that make a note it needs, followed wherever others move it. */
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
        content = content.map { it.copy(path = placeOf(it.path)) }
    )
}
