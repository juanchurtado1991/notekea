package app.notekea.chat.presentation.model

import app.notekea.chat.domain.context.WorkContext

/**
 * The state once the person is at [working]: a place added or a selection removed stays so while what it names is the
 * same (the same place, the same selection), and is undone when the person moves on.
 */
fun ChatState.at(working: WorkContext?): ChatState {
    val before = this.working
    val isSamePlace = before?.place == working?.place && before?.name == working?.name

    return copy(
        working = working,
        isPlaceShared = isPlaceShared && isSamePlace,
        isSelectedHidden = isSelectedHidden &&
            isSamePlace &&
            before?.selected == working?.selected
    )
}

/** The state with the chip of [part] removed. */
fun ChatState.without(part: WorkPart): ChatState = when (part) {
    WorkPart.PLACE -> copy(isPlaceShared = false)
    WorkPart.SELECTED -> copy(isSelectedHidden = true)
}

/** The state with the place told to the model, its chip added. */
fun ChatState.withPlace(): ChatState = copy(isPlaceShared = true)

/** The state after an intent of where the person is: moving, adding the place's chip or removing a chip. */
fun ChatState.working(intent: ChatIntent): ChatState = when (intent) {
    is ChatIntent.OnWorkChange -> at(working = intent.working)
    is ChatIntent.OnWorkRemove -> without(part = intent.part)
    ChatIntent.OnWorkShare -> withPlace()
    else -> this
}
