package app.notekea.core.notes.domain.links

import app.notekea.core.common.files.RelativePath

class UpdateLinksAfterRenameUseCase(
    private val planLinkUpdates: PlanLinkUpdatesUseCase,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase
) {
    suspend operator fun invoke(
        vaultPath: String,
        notesBefore: Set<RelativePath>,
        attachmentsBefore: Set<RelativePath>,
        from: RelativePath,
        to: RelativePath,
        settled: Set<RelativePath> = emptySet(),
        placeNow: (RelativePath) -> RelativePath = { it }
    ): LinkUpdateResult? {
        val plan = planLinkUpdates(
            vaultPath,
            notesBefore,
            attachmentsBefore,
            from,
            to,
            settled,
            placeNow
        )

        if (plan.rewrites.isEmpty() && plan.unread.isEmpty()) return null
        val applied = applyLinkUpdates(vaultPath, plan.rewrites)
        return applied.copy(skipped = applied.skipped + plan.unread)
    }
}
