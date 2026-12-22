package app.notekea.core.presentation.designsystem.components

enum class ChoiceState {
    IDLE,
    CORRECT,
    WRONG,
    DIMMED;

    companion object {
        /** The state of option [index] once [chosen], the right one being [correct]. */
        fun of(index: Int, correct: Int, chosen: Int?): ChoiceState = when {
            chosen == null -> IDLE
            index == correct -> CORRECT
            index == chosen -> WRONG
            else -> DIMMED
        }
    }
}
