package app.notekea.feature.sync.data

import java.io.File
import org.eclipse.jgit.errors.LockFailedException
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.RefUpdate
import org.eclipse.jgit.lib.Repository

internal object GitRefs {
    private val POINTED = setOf(
        RefUpdate.Result.NEW,
        RefUpdate.Result.FORCED,
        RefUpdate.Result.FAST_FORWARD,
        RefUpdate.Result.NO_CHANGE
    )

    /** Fails if another program moved it from [before] meanwhile. */
    fun point(
        repository: Repository,
        ref: String,
        target: ObjectId,
        reason: String,
        before: ObjectId?
    ) {
        val update = repository.updateRef(ref)
        update.setNewObjectId(target)
        update.setExpectedOldObjectId(before ?: ObjectId.zeroId())
        update.setRefLogMessage(reason, false)
        if (update.forceUpdate() !in POINTED) throw LockFailedException(File(repository.directory, ref))
    }

    fun forget(repository: Repository, ref: String) {
        val update = repository.updateRef(ref)
        update.isForceUpdate = true
        update.delete()
    }
}
