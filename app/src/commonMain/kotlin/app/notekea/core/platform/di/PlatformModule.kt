package app.notekea.core.platform.di

import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val platformModule = module {
    factoryOf(::ResolvePlatformConventionsUseCase)
    single<PlatformConventions> { get<ResolvePlatformConventionsUseCase>().invoke() }
}
