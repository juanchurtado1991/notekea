package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/**
 * Rewrites every note's links to `from` after it was renamed to [to], resolving against `notesBefore` and
 * `attachmentsBefore`. Null when no note links to it and every one was read. `placeNow` is where a note is when it was
 * renamed again since; the notes `settled`, by their path before the rename, are left as they are.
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
