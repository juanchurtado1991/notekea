package app.notekea.ai.presentation

import app.notekea.ai.domain.DeleteModelUseCase
import app.notekea.ai.domain.FakeActiveModelStore
import app.notekea.ai.domain.FakeHardwareProbe
import app.notekea.ai.domain.FakeModelCatalogSource
import app.notekea.ai.domain.FakeModelInstaller
import app.notekea.ai.domain.RecommendModelUseCase
import app.notekea.core.download.domain.FakeDownloadStorage

/** A [ModelManagerViewModel] of the real use cases over fakes. */
internal fun modelManagerViewModel(
    storage: FakeDownloadStorage,
    activeModelStore: FakeActiveModelStore,
    installer: FakeModelInstaller,
    hardware: FakeHardwareProbe = FakeHardwareProbe()
) = ModelManagerViewModel(
    FakeModelCatalogSource(),
    hardware,
    storage,
    activeModelStore,
    installer,
    RecommendModelUseCase(),
    DeleteModelUseCase(
        storage,
        activeModelStore,
        FakeModelCatalogSource()
    )
)
