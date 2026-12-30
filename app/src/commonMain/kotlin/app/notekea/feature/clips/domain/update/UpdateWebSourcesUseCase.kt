package app.notekea.feature.clips.domain.update

import app.notekea.core.common.files.RelativePath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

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

            report += result
        }

        emit(report)
    }
}
