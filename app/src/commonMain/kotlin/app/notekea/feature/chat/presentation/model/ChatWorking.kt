package app.notekea.feature.chat.presentation.model

import app.notekea.feature.chat.domain.context.WorkContext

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

fun ChatState.without(part: WorkPart): ChatState = when (part) {
    WorkPart.PLACE -> copy(isPlaceShared = false)
    WorkPart.SELECTED -> copy(isSelectedHidden = true)
}

fun ChatState.withPlace(): ChatState = copy(isPlaceShared = true)

fun ChatState.working(intent: ChatIntent.WorkIntent): ChatState = when (intent) {
    is ChatIntent.OnWorkChange -> at(intent.working)
    is ChatIntent.OnWorkRemove -> without(intent.part)
    ChatIntent.OnWorkShare -> withPlace()
}
