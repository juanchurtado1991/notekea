package app.notekea.feature.settings.presentation.about

import app.notekea.core.common.files.RelativePath
import app.notekea.core.logging.domain.TextClipboard
import app.notekea.core.notes.domain.files.FileOpener
import app.notekea.core.platform.domain.SystemEnvironment
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.settings.domain.GetDiagnosticsUseCase
import app.notekea.feature.settings.domain.GetSystemDetailsUseCase

class AboutViewModel(
    private val getDiagnostics: GetDiagnosticsUseCase,
    private val getSystemDetails: GetSystemDetailsUseCase,
    private val clipboard: TextClipboard,
    private val environment: SystemEnvironment,
    private val fileOpener: FileOpener
) : BaseViewModel<AboutState, AboutIntent, Nothing>(AboutState()) {

    override fun handleIntent(intent: AboutIntent) {
        when (intent) {
            AboutIntent.OnCopyDiagnostics -> {
                launchGuarded(::showCopyFailed) {
                    clipboard.copy(getDiagnostics())
                    reduce { it.copy(isDiagnosticsCopied = true, hasCopyFailed = false) }
                }
            }

            AboutIntent.OnOpenLicenses -> {
                launchGuarded(::showLicensesFailed) {
                    val failure = fileOpener.open(environment.resourcesFolder, LICENSES).errorOrNull()
                    reduce { it.copy(hasLicensesFailed = failure != null) }
                }
            }

            AboutIntent.OnReportProblem -> {
                launchGuarded(::showReportNotCopied) {
                    clipboard.copy(getSystemDetails())
                    reduce { it.copy(isReportCopied = true, hasReportCopyFailed = false) }
                }
            }
        }
    }

    private fun showCopyFailed(throwable: Throwable) {
        logger.e(throwable) { COPY_ERROR_MESSAGE }
        reduce { it.copy(isDiagnosticsCopied = false, hasCopyFailed = true) }
    }

    private fun showLicensesFailed(throwable: Throwable) {
        logger.e(throwable) { LICENSES_ERROR_MESSAGE }
        reduce { it.copy(hasLicensesFailed = true) }
    }

    private fun showReportNotCopied(throwable: Throwable) {
        logger.e(throwable) { REPORT_ERROR_MESSAGE }
        reduce { it.copy(isReportCopied = false, hasReportCopyFailed = true) }
    }

    private companion object {
        const val COPY_ERROR_MESSAGE = "Unexpected error copying the diagnostics"
        const val REPORT_ERROR_MESSAGE = "Unexpected error copying the details of a report"
        const val LICENSES_ERROR_MESSAGE = "Unexpected error opening the licenses"

        // Written by the build (buildSrc, Licenses.kt).
        val LICENSES = RelativePath("licenses/LICENSES.txt")
    }
}
