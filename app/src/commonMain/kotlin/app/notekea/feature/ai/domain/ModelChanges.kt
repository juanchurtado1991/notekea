package app.notekea.feature.ai.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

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
