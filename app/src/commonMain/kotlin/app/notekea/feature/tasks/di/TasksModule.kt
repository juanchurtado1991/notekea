package app.notekea.feature.tasks.di

import app.notekea.core.common.time.days
import app.notekea.feature.tasks.domain.ListTasksUseCase
import app.notekea.feature.tasks.domain.SetTaskDoneUseCase
import app.notekea.feature.tasks.presentation.TasksViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val tasksModule = module {
    factoryOf(::ListTasksUseCase)
    factoryOf(::SetTaskDoneUseCase)

    viewModel { parameters ->
        TasksViewModel(
            vaultPath = parameters.get(),
            listTasks = get(),
            setTaskDone = get(),
            days = days(clock = get(), localCalendar = get()),
            dispatchers = get()
        )
    }
}
