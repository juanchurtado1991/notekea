package app.notekea.core.presentation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
fun <E> TestScope.effectsOf(viewModel: BaseViewModel<*, *, E>): List<E> {
    val effects = mutableListOf<E>()

    backgroundScope.launch {
        viewModel.effects.collect { effects += it }
    }

    runCurrent()

    return effects
}
