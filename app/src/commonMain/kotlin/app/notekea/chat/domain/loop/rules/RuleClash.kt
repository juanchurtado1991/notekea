package app.notekea.chat.domain.loop.rules

/**
 * The rules that would work against each other, found by what they declare before any turn runs: the build fails with
 * them (`ChatRulesTest`), and the app's own list is checked when it is made.
 */
internal object RuleClash {
    /** A line for each clash, empty when the rules agree. */
    fun of(rules: List<TurnRule>): List<String> =
        sameNames(rules = rules) + deadEnds(rules = rules) + circles(rules = rules)

    private fun sameNames(rules: List<TurnRule>): List<String> = rules
        .groupBy { it.name }
        .filterValues { it.size > 1 }
        .keys
        .map { "Two rules are named \"$it\": the second would never be told." }

    // It holds what another asked for, and says nothing to do instead.
    private fun deadEnds(rules: List<TurnRule>): List<String> {
        val asked = correctionsOf(rules = rules).mapNotNull { it.asks }.toSet()

        return standingOf(rules = rules)
            .filter {
                it.asks == null && it.holds.any { move -> move in asked }
            }
            .map { "\"${it.name}\" holds back what another rule asks for, and asks for nothing: it must yield." }
    }

    // Followed from what each asks for, rules that do not give way lead back to the move first held: the model would
    // go round between them.
    private fun circles(rules: List<TurnRule>): List<String> {
        val standing = standingOf(rules = rules)

        return standing.mapNotNull { first ->
            val reached = reachedFrom(
                move = first.asks ?: return@mapNotNull null,
                standing = standing
            )

            val back = reached.firstOrNull {
                it in first.holds
            } ?: return@mapNotNull null

            "\"${first.name}\" holds back $back and asks for a move that leads back to it."
        }
    }

    private fun reachedFrom(move: Move, standing: List<TurnRule.Correction>): Set<Move> {
        val reached = mutableSetOf(move)

        // Each pass adds a move at least, or it is done.
        repeat(times = Move.entries.size) {
            reached += standing
                .filter { rule ->
                    rule.holds.any {
                        it in reached
                    }
                }
                .mapNotNull { it.asks }
        }

        return reached
    }

    private fun standingOf(rules: List<TurnRule>): List<TurnRule.Correction> =
        correctionsOf(rules = rules).filter { it.against == Against.COMES_FIRST }

    private fun correctionsOf(rules: List<TurnRule>): List<TurnRule.Correction> =
        rules.filterIsInstance<TurnRule.Correction>()
}
