package app.notekea.autotest

import com.testbuddy.AutomatedCase

object NotekeaSuiteParts {
    const val COUNT = 4

    /** Model cases run one after another in part 1: several apps loading the model run out of GPU memory. */
    fun asksModel(case: AutomatedCase): Boolean = case.precondition === ChatModels.any
}
