package app.notekea.feature.settings.di

import app.notekea.feature.settings.data.GitHubReleaseSource
import app.notekea.feature.settings.domain.update.ReleaseSource
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose

val jvmSettingsModule = module {
    single(qualifier = named<GitHubReleaseSource>()) { GitHubReleaseSource.client() } onClose { it?.close() }

    single<ReleaseSource> {
        GitHubReleaseSource(client = get(qualifier = named<GitHubReleaseSource>()), dispatchers = get())
    }
}
