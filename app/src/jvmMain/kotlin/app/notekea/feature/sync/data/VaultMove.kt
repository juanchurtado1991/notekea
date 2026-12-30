package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictCopies
import co.touchlab.kermit.Logger
import java.io.File
import java.nio.file.FileAlreadyExistsException
import java.nio.file.FileSystemException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.attribute.BasicFileAttributes
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.dircache.Checkout
import org.eclipse.jgit.dircache.DirCacheCheckout.CheckoutMetadata
import org.eclipse.jgit.dircache.DirCacheEditor
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.dircache.DirCacheIterator
import org.eclipse.jgit.errors.LockFailedException
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.FileMode
import org.eclipse.jgit.lib.ObjectId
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
    private val beside = VaultBeside(git)
    private val room = MoveRoom(git)
    private val aside = VaultAside(vault)
    private val logger = Logger.withTag("Sync")

    fun to(target: ObjectId) = to(target, emptySet(), PersonsVersion.Beside)

    /** Also the files [written] here and not committed give way; each version of the person's goes to [trash]. */
    fun toDiscarding(target: ObjectId, written: Set<String>, trash: File) =
        to(target, written, PersonsVersion.InTrash(trash))

    private fun to(target: ObjectId, also: Set<String>, persons: PersonsVersion) {
        val head = repository.resolve(Constants.HEAD)
        val change = Change(filesOf(head), target, also = also, persons = persons)
        change.refuseClashes()

        point(MOVING, target, repository.exactRef(MOVING)?.objectId)
        change.write()
        point(repository.fullBranch, target, head)
        GitRefs.forget(repository, MOVING)
    }

    /**
     * One that cannot be finished is let go: what the person writes has to be committed, and the next sync brings the
     * rest. Nothing is lost by then, as what is new comes in first: a version of theirs is beside its note before the
     * note is replaced.
     */
    fun finish() {
        room.close()
        val target = repository.exactRef(MOVING)?.objectId ?: return

        try {
            if (repository.repositoryState == RepositoryState.SAFE && isAhead(target)) to(target)
        } catch (exception: LockFailedException) {
            // Another Git is at work: it is finished when that one ends.
            throw exception
        } catch (exception: Exception) {
            logger.w { "A move cut short could not be finished: ${exception::class.simpleName}" }
        }

        GitRefs.forget(repository, MOVING)
    }

    val isCutShort: Boolean
        get() = room.isInUse || repository.exactRef(MOVING) != null

    fun undo() {
        room.close()
        val target = repository.exactRef(MOVING)?.objectId ?: return
        val change = Change(filesOf(target), repository.resolve(Constants.HEAD), staying = start.ignoredAlike)
        change.refuseClashes()
        change.write()
        GitRefs.forget(repository, MOVING)
    }

    /** Takes back what a connection brought, the branch left to the caller: what it did not bring is the person's. */
    fun back(from: ObjectId, to: ObjectId) {
        val change = Change(filesOf(from), to, staying = start.ignoredAlike)
        change.refuseClashes()
        change.write()
    }

    val isBringingBack: Boolean
        get() = repository.exactRef(RETURNING) != null

    /** Only what is not there is written. Cut short, it goes on later: the last note missing would be a deletion. */
    fun bringBack(paths: Set<String>) {
        val head = repository.resolve(Constants.HEAD) ?: return
        val names = VaultNames(vault)
        val missing = paths.filterTo(mutableSetOf()) { names.presenceOf(it) == NotePresence.GONE }
        val change = Change(emptyMap(), head, only = missing)
        change.refuseClashes()
        point(RETURNING, head, repository.exactRef(RETURNING)?.objectId)
        change.write()
        GitRefs.forget(repository, RETURNING)
    }

    /**
     * Only the files, from what Git [wrote] when it stopped. What the person wrote since stays in its place; a file
     * [clashing], with Git's marks or settled by hand, goes to [trash].
     */
    fun mend(
        wrote: Map<String, GitFile>,
        target: ObjectId,
        clashing: Set<String>,
        trash: File
    ) {
        val names = VaultNames(vault)
        val lost = filesOf(target).keys.filterTo(mutableSetOf()) { names.presenceOf(it) == NotePresence.GONE }
        val persons = PersonsVersion.InPlace(clashing, trash)
        val change = Change(wrote, target, also = clashing + lost, persons = persons)
        change.refuseClashes()
        change.writeFiles()
    }

    /** Only the files too: those the [stash] of [commit] changed. */
    fun unstash(stash: ObjectId, commit: ObjectId) {
        val held = filesOf(stash)
        val before = filesOf(commit)
        val change = Change(before, stash, only = held.keys.filterTo(mutableSetOf()) { held[it] != before[it] })
        change.refuseClashes()
        change.writeFiles()
    }

    // A commit made meanwhile with the person's own Git is never left behind.
    private fun isAhead(target: ObjectId): Boolean {
        val head = repository.resolve(Constants.HEAD) ?: return true
        return RevWalk(repository).use { it.isMergedInto(it.parseCommit(head), it.parseCommit(target)) }
    }

    fun point(ref: String, target: ObjectId, before: ObjectId?) = GitRefs.point(repository, ref, target, REASON, before)

    private fun filesOf(commit: ObjectId?): Map<String, GitFile> = GitTree.filesOf(repository, commit)

    private fun exists(path: String): Boolean = beside.exists(path)

    private fun isFolder(file: File): Boolean = Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS)

    private inner class Change(
        private val before: Map<String, GitFile>,
        private val target: ObjectId?,
        only: Set<String>? = null,
        also: Set<String> = emptySet(),
        staying: Set<String> = emptySet(),
        private val persons: PersonsVersion = PersonsVersion.Beside
    ) {
        private val after = filesOf(target)
        private val changed = (only ?: (before.keys + after.keys))
            .filterTo(also.toMutableSet()) { before[it] != after[it] }
        private val here = filesHere(changed)
        private val privacy = MovePrivacy(git, after, changed)
        private val room = MoveRoom(git, persons.isReplacing)
        private val removed = changed.filterTo(mutableSetOf()) {
            it !in after && it !in staying && (isAsBefore(it) || persons.isLetGo(it))
        }

        fun refuseClashes() {
            val written = changed.filter { after[it]?.isLink == false }
            written.forEach(SystemReader.getInstance()::checkPath)

            val inTheWay = written
                .flatMapTo(sortedSetOf()) { inTheWayOf(it) }

            check(inTheWay.isEmpty()) { "${JGitMerge.FILE_AND_FOLDER} ${inTheWay.joinToString()}" }
            refuseLongNames(written)
        }

        // Another computer's disk may take a longer name than this one.
        private fun refuseLongNames(written: List<String>) {
            val copies = written.filter(::isPersons).map { ConflictCopies.copyOf(RelativePath(it)).value }
            val names = (written + copies).flatMapTo(sortedSetOf()) { it.split(RelativePath.SEPARATOR) }
            val long = names.filterNot(::isNameTaken)
            if (long.isNotEmpty()) throw LongNamesException(long)
        }

        // Asked about a name it cannot have, a disk says so instead of that nothing has it.
        private fun isNameTaken(name: String): Boolean = try {
            Files.readAttributes(
                File(vault, name).toPath(),
                BasicFileAttributes::class.java,
                LinkOption.NOFOLLOW_LINKS
            )

            true
        } catch (_: NoSuchFileException) {
            true
        } catch (_: FileSystemException) {
            false
        }

        fun write() {
            if (changed.isEmpty()) return

            HeldIndex.of(repository) { index ->
                UnfinishedMerge(repository).refuse(index)

                writeFiles { written ->
                    val editor = index.editor()
                    changed.filterNot { it in after }.forEach { editor.add(DirCacheEditor.DeletePath(it)) }
                    written.forEach { editor.add(WrittenEntry(it)) }
                    check(editor.commit()) { JGitCommit.INDEX_NOT_WRITTEN }
                }
            }
        }

        /** The one way in to the vault. [onWritten] is told what the index is to say of the files. */
        fun writeFiles(onWritten: (List<DirCacheEntry>) -> Unit = {}) {
            privacy.begin()
            val (replacing, new) = changed.filter { it in after }.partition { it in before }

            privacy.crossed
                .filterKeys { it in here && !isPersons(it) }
                .keys
                .forEach { start.meetIgnored(it, it) }

            val written = try {
                removed.forEach(::remove)
                writtenOf(new) + writtenOf(replacing)
            } finally {
                room.close()
            }

            onWritten(written)
            privacy.end()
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

            when {
                persons.isLetGo(path) -> settle(path, taken)
                isSavedSince(path, taken) -> return room.putBack(path)
                else -> letGo(path, taken)
            }

            generateSequence(File(vault, path).parentFile) { it.parentFile }
                .takeWhile { it != vault && it.delete() }
                .forEach { _ -> }
        }

        private fun writtenOf(paths: List<String>): List<DirCacheEntry> {
            if (target == null || paths.isEmpty()) return emptyList()
            val checkout = Checkout(repository)

            return TreeWalk(repository).use { walk ->
                walk.addTree(GitTree.treeOf(repository, target))
                walk.isRecursive = true
                walk.filter = PathFilterGroup.createFromStrings(paths)

                buildList {
                    while (walk.next()) {
                        val entry = DirCacheEntry(walk.pathString)
                        entry.fileMode = walk.getFileMode(0)
                        entry.setObjectId(walk.getObjectId(0))
                        write(entry, walk, checkout)
                        add(entry)
                    }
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

            val isKeptOut = isPersonsHere(path) && isStaying(path)
            if (isKeptOut || !isEntered(path)) persons.trashOf(path)?.let { room.setFreshAside(File(it, path)) }
            room.letGo(path)
        }

        // A private note where Git has one of its name would be shared from there.
        private fun isStaying(path: String): Boolean = persons.staysInPlace(path) && path !in privacy.crossed

        private fun isEntered(path: String): Boolean {
            do {
                if (exists(path) && !makesWay(path)) return false
            } while (!isPlaced(path))

            return true
        }

        // False when another program saved there since its version made way.
        private fun isPlaced(path: String): Boolean = try {
            room.placeFresh(path)
            true
        } catch (exception: FileAlreadyExistsException) {
            // A file where one of its folders goes is not in its own place, and nothing makes way for it.
            if (!exists(path)) throw exception
            false
        }

        private fun makesWay(path: String): Boolean {
            val file = File(vault, path)

            if (isFolder(file)) {
                file.walkBottomUp().filter(::isFolder).forEach { Files.delete(it.toPath()) }
                return true
            }

            room.letGo(path)
            val taken = room.take(path)
            if (isPersons(path) || isSavedSince(path, taken)) return settle(path, taken)
            if (persons.trashOf(path) != null) letGo(path, taken)
            return true
        }

        private fun letGo(path: String, taken: File) {
            val trash = persons.trashOf(path)
            if (trash == null) room.letGo(path) else aside.moveBeside(taken, File(trash, path))
        }

        /** Whether Git's version may enter where the person's was. */
        private fun settle(path: String, taken: File): Boolean {
            val trash = persons.trashOf(path)

            when {
                isStaying(path) -> room.putBack(path)

                trash != null && path !in privacy.crossed -> aside.moveBeside(taken, File(trash, path))

                else -> beside.move(taken, path, { it in after }) { place ->
                    privacy.crossed[path]?.let { start.meetIgnored(it, place) }
                }
            }

            return !isStaying(path)
        }

        private fun isSavedSince(path: String, taken: File): Boolean = here[path]?.text != MoveRoom.textOf(taken)

        private fun isPersonsHere(path: String): Boolean = path in here && isPersons(path)

        private fun isPersons(path: String): Boolean = !isAsBefore(path) && here[path]?.blob != after[path]?.blob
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
                    // Read before Git's own reading, so a save between the two is told by [isSavedSince].
                    val text = if (file.entryFileMode == FileMode.GITLINK) null else MoveRoom.textOf(file.entryFile)
                    put(walk.pathString, FileHere(file.entryObjectId, text))
                }
            }
        }
    }

    private class FileHere(val blob: ObjectId, val text: String?)

    private companion object {
        const val MOVING = "refs/notekea/moving"
        const val RETURNING = "refs/notekea/returning"
        const val REASON = "Notekea: sync"
    }
}
