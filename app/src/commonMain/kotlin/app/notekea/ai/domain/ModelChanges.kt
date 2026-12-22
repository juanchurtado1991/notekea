package app.notekea.ai.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/**
 * Emits each time the chat's model may have changed: another one put in use, or an installation that ended. The
 * starting values do not emit.
 */
fun modelChangesOf(models: ActiveModelStore, installer: ModelInstaller): Flow<Unit> {
    val used = models
        .observe()
        .distinctUntilChanged()
        .drop(count = 1)
        .map {}

    val installed = installer
        .session
        .map { it == null }
        .distinctUntilChanged()
        .drop(count = 1)
        .filter { it }
        .map {}

    return merge(used, installed)
}
