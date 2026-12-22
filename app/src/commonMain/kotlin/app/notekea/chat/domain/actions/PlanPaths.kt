package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.RelativePath

/**
 * The paths of a plan's steps, each written as the steps before it leave the vault: what a later step is written as
 * when one before it is not made, or makes its note elsewhere.
 */
internal object PlanPaths {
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
