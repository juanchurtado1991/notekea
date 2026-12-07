package app.notekea.shell.presentation.follow

import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.ModelInstaller
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/**
 * Each time the chat's model may have changed while the chat shows: another one put in use, or an installation that
 * ended (downloaded, or cancelled). What they were when it starts is not one.
 */
internal fun modelChangesOf(models: ActiveModelStore, installer: ModelInstaller): Flow<Unit> {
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
