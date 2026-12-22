package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Updates the web sources under a folder or note: each clipped page is read again and, when its article changed, the
 * note's original text is replaced, keeping what was written above it; new section pages become notes in its folder and
 * index. Unreadable pages are left. Each note rewritten is told, also when the update is stopped.
 */
class UpdateWebSourcesUseCase(private val notes: WebSourceNotes) {
    operator fun invoke(
        vaultPath: String,
        target: RelativePath,
        today: String,
        onRewritten: (path: RelativePath) -> Unit = {}
    ): Flow<UpdateStep> = flow {
        val sections = notes.sectionsOf(vaultPath, target)

        val total = sections.sumOf { it.notes.size }
        var done = 0
        var report = UpdateStep.Done()

        sections.forEach { section ->
            val result = UpdatedSection(section, notes, vaultPath, today, onRewritten).run { url ->
                emit(
                    UpdateStep.Reading(
                        done,
                        total.coerceAtLeast(done + 1),
                        url
                    )
                )

                done++
            }

            report = report.copy(
                report.updated + result.updated,
                report.added + result.added,
                report.unchanged + result.unchanged,
                report.failed + result.failed
            )
        }

        emit(report)
    }
}
