package app.notekea.core.domain

import kotlinx.coroutines.CoroutineDispatcher

/** A separate io on the same scheduler makes a switch to it really suspend. */
class FakeAppDispatchers(
    dispatcher: CoroutineDispatcher,
    override val io: CoroutineDispatcher = dispatcher
) : AppDispatchers {
    override val default: CoroutineDispatcher = dispatcher
    override val main: CoroutineDispatcher = dispatcher
}
