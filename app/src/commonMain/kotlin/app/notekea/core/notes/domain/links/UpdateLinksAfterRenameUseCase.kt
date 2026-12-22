package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/**
 * Rewrites every note's links to `from` after it was renamed to [to], resolving against `notesBefore` and
 * `attachmentsBefore`. Null when no note links to it. `placeNow` is where a note is when it was renamed again since.
 */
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
        placeNow: (RelativePath) -> RelativePath = { it }
    ): LinkUpdateResult? {
        val rewrites = planLinkUpdates(
            vaultPath,
            notesBefore,
            attachmentsBefore,
            from,
            to,
            placeNow
        )

        return if (rewrites.isEmpty()) {
            null
        } else {
            applyLinkUpdates(vaultPath, rewrites)
        }
    }
}
