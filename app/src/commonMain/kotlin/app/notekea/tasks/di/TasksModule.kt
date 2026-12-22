package app.notekea.tasks.di

import app.notekea.core.domain.time.days
import app.notekea.tasks.domain.ListTasksUseCase
import app.notekea.tasks.domain.SetTaskDoneUseCase
import app.notekea.tasks.presentation.TasksViewModel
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
