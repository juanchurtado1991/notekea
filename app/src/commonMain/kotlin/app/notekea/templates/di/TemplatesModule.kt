package app.notekea.templates.di

import app.notekea.templates.domain.CreateTemplatesFolderUseCase
import app.notekea.templates.presentation.TemplatePickerViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val templatesModule = module {
    factoryOf(::CreateTemplatesFolderUseCase)

    viewModel { parameters ->
        TemplatePickerViewModel(
            vaultPath = parameters.get(),
            vaultSettings = get(),
            createTemplatesFolder = get(),
            fuzzyMatcher = get()
        )
    }
}
