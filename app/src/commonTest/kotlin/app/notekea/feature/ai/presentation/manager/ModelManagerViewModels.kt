package app.notekea.feature.ai.presentation.manager

import app.notekea.core.download.domain.FakeDownloadStorage
import app.notekea.feature.ai.domain.DeleteModelUseCase
import app.notekea.feature.ai.domain.FakeActiveModelStore
import app.notekea.feature.ai.domain.FakeHardwareProbe
import app.notekea.feature.ai.domain.FakeModelCatalogSource
import app.notekea.feature.ai.domain.FakeModelInstaller
import app.notekea.feature.ai.domain.RecommendModelUseCase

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
