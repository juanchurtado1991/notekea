package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictCopies
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.dircache.Checkout
import org.eclipse.jgit.dircache.DirCacheCheckout.CheckoutMetadata
import org.eclipse.jgit.dircache.DirCacheEditor
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.dircache.DirCacheIterator
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.FileMode
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.RefUpdate
import org.eclipse.jgit.lib.RepositoryState
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.treewalk.FileTreeIterator
import org.eclipse.jgit.treewalk.NameConflictTreeWalk
import org.eclipse.jgit.treewalk.TreeWalk
import org.eclipse.jgit.treewalk.TreeWalk.OperationType
import org.eclipse.jgit.treewalk.filter.PathFilterGroup
import org.eclipse.jgit.util.SystemReader

/**
 * Brings the vault to a commit: the files first, the branch last. [MOVING] names that commit meanwhile, so a move cut
 * short is finished before anything else is committed. A file that is not the one Git knew is the person's, and is
 * kept beside, also when it is saved while the vault is being written.
 */
internal class VaultMove(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val start = JGitStart(git)
    private val room = MoveRoom(repository)

    fun to(target: ObjectId) {
        val head = repository.resolve(Constants.HEAD)
        val change = Change(head, target)
        change.refuseClashes()

        point(MOVING, target, repository.exactRef(MOVING)?.objectId)
        change.write()
        point(repository.fullBranch, target, head)
        forget(MOVING)
    }

    fun finish() {
        room.close()
        val target = repository.exactRef(MOVING)?.objectId ?: return
        val isResumed = repository.repositoryState == RepositoryState.SAFE && isAhead(target)
        if (isResumed) to(target) else forget(MOVING)
    }

    val isCutShort: Boolean
        get() = room.isInUse || repository.exactRef(MOVING) != null

    fun undo() {
        room.close()
        val target = repository.exactRef(MOVING)?.objectId ?: return
        val change = Change(target, repository.resolve(Constants.HEAD), staying = start.ignoredAlike)
        change.refuseClashes()
        change.write()
        forget(MOVING)
    }

    /** Takes back what a connection brought, the branch left to the caller: what it did not bring is the person's. */
    fun back(from: ObjectId, to: ObjectId) {
        val change = Change(from, to, staying = start.ignoredAlike)
        change.refuseClashes()
        change.write()
    }

    val isBringingBack: Boolean
        get() = repository.exactRef(RETURNING) != null

    /** Only what is not there is written. Cut short, it goes on later: the last note missing would be a deletion. */
    fun bringBack(paths: Set<String>) {
        val head = repository.resolve(Constants.HEAD) ?: return
        point(RETURNING, head, repository.exactRef(RETURNING)?.objectId)
        val names = VaultNames(vault)
        val missing = paths.filterTo(mutableSetOf()) { names.presenceOf(it) == NotePresence.GONE }
        val change = Change(null, head, only = missing)
        change.refuseClashes()
        change.write()
        forget(RETURNING)
    }

    // A commit made meanwhile with the person's own Git is never left behind.
    private fun isAhead(target: ObjectId): Boolean {
        val head = repository.resolve(Constants.HEAD) ?: return true
        return RevWalk(repository).use { it.isMergedInto(it.parseCommit(head), it.parseCommit(target)) }
    }

    fun point(ref: String, target: ObjectId, before: ObjectId?) {
        val update = repository.updateRef(ref)
        update.setNewObjectId(target)
        update.setExpectedOldObjectId(before ?: ObjectId.zeroId())
        update.setRefLogMessage(REASON, false)
        val result = update.forceUpdate()
        check(result in POINTED) { "$NOT_POINTED ($result)" }
    }

    private fun forget(ref: String) {
        val update = repository.updateRef(ref)
        update.isForceUpdate = true
        update.delete()
    }

    private fun exists(path: String): Boolean = Files.exists(File(vault, path).toPath(), LinkOption.NOFOLLOW_LINKS)

    private fun isFolder(file: File): Boolean = Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS)

    private inner class Change(
        from: ObjectId?,
        private val target: ObjectId?,
        only: Set<String>? = null,
        staying: Set<String> = emptySet()
    ) {
        private val before = GitTree.filesOf(repository, from)
        private val after = GitTree.filesOf(repository, target)
        private val changed = (only ?: (before.keys + after.keys)).filterTo(mutableSetOf()) { before[it] != after[it] }
        private val here = filesHere(changed)
        private val removed = changed.filterTo(mutableSetOf()) { it !in after && it !in staying && isAsBefore(it) }

        fun refuseClashes() {
            val written = changed.filter { after[it]?.isLink == false }
            written.forEach(SystemReader.getInstance()::checkPath)

            val inTheWay = written
                .flatMapTo(sortedSetOf()) { inTheWayOf(it) }

            check(inTheWay.isEmpty()) { "${JGitMerge.FILE_AND_FOLDER} ${inTheWay.joinToString()}" }
        }

        fun write() {
            if (changed.isEmpty()) return
            val index = repository.lockDirCache()

            try {
                setIgnoredAside()
                removed.forEach(::remove)
                val editor = index.editor()
                changed.filterNot { it in after }.forEach { editor.add(DirCacheEditor.DeletePath(it)) }
                target?.let { writeFiles(it, editor) }
                check(editor.commit()) { INDEX_NOT_WRITTEN }
            } finally {
                index.unlock()
                room.close()
            }
        }

        private fun isAsBefore(path: String): Boolean {
            val known = before[path] ?: return false
            return !known.isLink && here[path]?.blob == known.blob
        }

        private fun inTheWayOf(path: String): List<String> {
            val file = File(vault, path)

            val over = generateSequence(file.parentFile) { it.parentFile }
                .takeWhile { it != vault }
                .filter { exists(pathOf(it)) && !isFolder(it) }

            val under = if (isFolder(file)) file.walkTopDown().filterNot(::isFolder) else emptySequence()
            return (over + under).map(::pathOf).filterNot { it in removed }.toList()
        }

        private fun pathOf(file: File): String = file.relativeTo(vault).invariantSeparatorsPath

        private fun remove(path: String) {
            if (!exists(path)) return
            val taken = room.take(path)
            if (isSavedSince(path, taken)) return room.putBack(path)
            Files.delete(taken.toPath())

            generateSequence(File(vault, path).parentFile) { it.parentFile }
                .takeWhile { it != vault && it.delete() }
                .forEach { _ -> }
        }

        private fun writeFiles(commit: ObjectId, editor: DirCacheEditor) {
            val paths = changed.filter { it in after }
            if (paths.isEmpty()) return
            val checkout = Checkout(repository)

            TreeWalk(repository).use { walk ->
                walk.addTree(GitTree.treeOf(repository, commit))
                walk.isRecursive = true
                walk.filter = PathFilterGroup.createFromStrings(paths)

                while (walk.next()) {
                    val entry = DirCacheEntry(walk.pathString)
                    entry.fileMode = walk.getFileMode(0)
                    entry.setObjectId(walk.getObjectId(0))
                    write(entry, walk, checkout)
                    editor.add(Written(entry))
                }
            }
        }

        private fun write(entry: DirCacheEntry, walk: TreeWalk, checkout: Checkout) {
            val path = entry.pathString

            if (entry.fileMode == FileMode.GITLINK) {
                checkout.checkoutGitlink(entry, path)
                return
            }

            val isThere = exists(path)
            if (isThere && here[path]?.blob == entry.objectId &&
                before[path]?.mode in listOf(null, entry.fileMode)
            ) {
                return
            }

            val metadata = CheckoutMetadata(
                walk.getEolStreamType(OperationType.CHECKOUT_OP),
                walk.getFilterCommand(Constants.ATTR_FILTER_TYPE_SMUDGE)
            )

            checkout.checkout(entry, metadata, walk.objectReader, room.freshPath)
            if (exists(path)) makeWay(path)
            room.placeFresh(path)
        }

        private fun makeWay(path: String) {
            val file = File(vault, path)

            if (isFolder(file)) {
                file.walkBottomUp().filter(::isFolder).forEach { Files.delete(it.toPath()) }
                return
            }

            val taken = room.take(path)

            if (isPersons(path) || isSavedSince(path, taken)) {
                Files.move(taken.toPath(), placeBeside(path).toPath())
            } else {
                Files.delete(taken.toPath())
            }
        }

        private fun isSavedSince(path: String, taken: File): Boolean = here[path]?.text != MoveRoom.textOf(taken)

        // Before anything is written: what is ignored changes with the .gitignore the target brings.
        private fun setIgnoredAside() = here
            .filter { (path, file) -> file.isIgnored && path in after }
            .forEach { (path, _) ->
                val place = if (isPersons(path)) pathOf(placeBeside(path)) else path
                start.meetIgnored(path, place)
                if (place != path) setAside(path, place)
            }

        private fun setAside(path: String, place: String) {
            // Left out only for its size, it is shared again once it fits.
            if (path in JGitExclude.leftOut(git)) {
                JGitExclude.add(git, listOf(place))
            } else {
                JGitExclude.keepOut(git, place)
            }

            Files.move(File(vault, path).toPath(), File(vault, place).toPath())
        }

        private fun isPersons(path: String): Boolean = !isAsBefore(path) && here[path]?.blob != after[path]?.blob

        // The usual name for a conflict, unless Git writes one there or something has it.
        private fun placeBeside(path: String): File {
            val note = RelativePath(path)
            val usual = File(vault, ConflictCopies.copyOf(note).value)
            val others = FreeFile.names(File(vault, ConflictCopies.mineOf(note).value))
            return (sequenceOf(usual) + others).first { pathOf(it) !in after && !exists(pathOf(it)) }
        }
    }

    private fun filesHere(paths: Set<String>): Map<String, FileHere> {
        if (paths.isEmpty()) return emptyMap()

        return NameConflictTreeWalk(repository).use { walk ->
            walk.isRecursive = true
            walk.operationType = OperationType.CHECKIN_OP
            walk.filter = PathFilterGroup.createFromStrings(paths)
            val files = VaultFiles(repository)
            walk.addTree(DirCacheIterator(repository.readDirCache()))
            files.setDirCacheIterator(walk, 0)
            files.setWalkIgnoredDirectories(true)
            walk.addTree(files)

            buildMap {
                while (walk.next()) {
                    val file = walk.getTree(1, FileTreeIterator::class.java) ?: continue
                    val isIgnored = walk.getFileMode(0) == FileMode.MISSING && file.isEntryIgnored
                    // Read before Git's own reading, so a save between the two is told by [isSavedSince].
                    val text = if (file.entryFileMode == FileMode.GITLINK) null else MoveRoom.textOf(file.entryFile)
                    put(walk.pathString, FileHere(file.entryObjectId, isIgnored, text))
                }
            }
        }
    }

    private class FileHere(val blob: ObjectId, val isIgnored: Boolean, val text: String?)

    private class Written(private val written: DirCacheEntry) : DirCacheEditor.PathEdit(written) {
        override fun apply(entry: DirCacheEntry) = entry.copyMetaData(written)
    }

    private companion object {
        const val MOVING = "refs/notekea/moving"
        const val RETURNING = "refs/notekea/returning"
        const val REASON = "Notekea: sync"
        const val NOT_POINTED = "Another program changed this vault's repository"
        const val INDEX_NOT_WRITTEN = "The vault's Git index could not be written"

        val POINTED = setOf(
            RefUpdate.Result.NEW,
            RefUpdate.Result.FORCED,
            RefUpdate.Result.FAST_FORWARD,
            RefUpdate.Result.NO_CHANGE
        )
    }
}
