package app.notekea.charts.di

import app.notekea.charts.data.GhostChartCodec
import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.presentation.ChartsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Charts: the vault's `.canvas` files, listed and edited as flowcharts. */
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
