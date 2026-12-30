package app.notekea.feature.charts.di

import app.notekea.feature.charts.data.GhostChartCodec
import app.notekea.feature.charts.domain.ChartCodec
import app.notekea.feature.charts.presentation.ChartsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val chartsModule = module {
    factory<ChartCodec> { GhostChartCodec() }

    viewModel { parameters ->
        ChartsViewModel(
            vaultPath = parameters.get(),
            store = get(),
            files = get(),
            keepUnsaved = get(),
            codec = get(),
            validateFileName = get(),
            findLinkers = get()
        )
    }
}
