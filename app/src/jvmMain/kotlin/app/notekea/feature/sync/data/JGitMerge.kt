package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictCopies
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.dircache.DirCache
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.lib.CommitBuilder
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.ObjectInserter
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.merge.RecursiveMerger

/**
 * Merges in memory, then writes the vault once. On a clash the note keeps the remote's version and ours goes to a
 * conflict copy.
 */
internal class JGitMerge(
    private val git: Git,
    private val isCaseTold: Boolean = CaseTwins.isCaseTold(git.repository),
    private val commit: (message: String) -> Unit
) {
    private val repository: Repository = git.repository

    fun bring(theirs: ObjectId) {
        val before = repository.resolve(HEAD)
        if (before != null && JGitPending.baseOf(git, before, theirs) == theirs) return

        // Commit what was saved while the remote answered, or it would be kept beside as if it clashed.
        commit(SAVED_MESSAGE)

        val ours = repository.resolve(HEAD)
        if (!isCaseTold) CaseTwins.refuse(git, theirs, ours)
        val shared = ours?.let { JGitPending.baseOf(git, it, theirs) }
        val target = if (ours == null || shared == ours) theirs else merged(ours, theirs)
        VaultMove(git).to(target)
        SeenRules.follow(git, target)
    }

    private fun merged(ours: ObjectId, theirs: ObjectId): ObjectId {
        val merger = MemoryMerger(repository)

        return merger.objectInserter.use { inserter ->
            val isMerged = merger.merge(false, ours, theirs)
            val clashing = merger.unmergedPaths.toSet()
            check(isMerged || clashing.isNotEmpty()) { NOT_MERGED }
            val files = merger.settled().toMutableMap()
            val here = GitTree.filesOf(repository, ours)
            val there = GitTree.filesOf(repository, theirs)
            val (rules, notes) = clashing.partition(IgnoreRules::isGitignore)
            keepBothSides(notes.toSet(), here, there, files)
            rules.forEach { path -> joined(inserter, here[path], there[path])?.let { files[path] = it } }

            val author = JGitCommit.authorOf(repository)

            val commit = CommitBuilder().apply {
                setTreeId(treeOf(files).writeTree(inserter))
                setParentIds(ours, theirs)
                setAuthor(author)
                setCommitter(author)
                message = if (clashing.isEmpty()) MERGE_MESSAGE else "$MERGE_MESSAGE, $BOTH_KEPT ${clashing.size}"
            }

            inserter.insert(commit).also { inserter.flush() }
        }
    }

    // Git reads one .gitignore, so ours beside it would share what it kept out: every line of both stays.
    private fun joined(inserter: ObjectInserter, mine: GitFile?, theirs: GitFile?): GitFile? {
        if (mine == null || theirs == null) return theirs ?: mine
        val lines = linesOf(theirs)
        val all = (lines + (linesOf(mine) - lines.toSet())).joinToString(NEW_LINE, postfix = NEW_LINE)
        return GitFile(theirs.mode, inserter.insert(Constants.OBJ_BLOB, all.toByteArray()))
    }

    private fun linesOf(rules: GitFile): List<String> = repository
        .open(rules.blob)
        .bytes
        .decodeToString()
        .trimEnd()
        .lines()

    private fun keepBothSides(
        clashing: Set<String>,
        ours: Map<String, GitFile>,
        theirs: Map<String, GitFile>,
        files: MutableMap<String, GitFile>
    ) {
        refuseFileAgainstFolder(clashing, ours.keys, theirs.keys)

        // All notes first, copies after: a copy's name may be a clashing note too, and must not take its place.
        clashing.forEach { path -> (theirs[path] ?: ours[path])?.let { files[path] = it } }

        clashing.forEach { path ->
            val mine = ours[path] ?: return@forEach
            if (path in theirs && theirs[path]?.blob != mine.blob) addCopy(RelativePath(path), mine, files)
        }
    }

    // An earlier copy still to settle becomes a note of its own.
    private fun addCopy(note: RelativePath, mine: GitFile, files: MutableMap<String, GitFile>) {
        val copy = ConflictCopies.copyOf(note).value
        val earlier = files.put(copy, mine)
        if (earlier == null || earlier.blob == mine.blob) return

        val beside = VaultBeside(git)
        files[beside.othersOf(note.value).first { !beside.exists(it) && it !in files }] = earlier
    }

    // A file against a folder has no content to keep beside, and a commit would hold one side only.
    private fun refuseFileAgainstFolder(clashing: Set<String>, ours: Set<String>, theirs: Set<String>) {
        val folders = (ours + theirs).flatMapTo(mutableSetOf()) { path ->
            RelativePath(path).ancestors.map { it.value }
        }

        val refused = clashing.filter { it in folders }
        check(refused.isEmpty()) { "$FILE_AND_FOLDER ${refused.sorted().joinToString()}" }
    }

    private fun treeOf(files: Map<String, GitFile>): DirCache {
        val tree = DirCache.newInCore()
        val builder = tree.builder()

        files.forEach { (path, file) ->
            val entry = DirCacheEntry(path)
            entry.fileMode = file.mode
            entry.setObjectId(file.blob)
            builder.add(entry)
        }

        builder.finish()
        return tree
    }

    private class MemoryMerger(repository: Repository) : RecursiveMerger(repository, true) {
        init {
            setAttributesNodeProvider(repository.createAttributesNodeProvider())
        }

        fun settled(): Map<String, GitFile> = (0 until dircache.entryCount)
            .map(dircache::getEntry)
            .filter { it.stage == DirCacheEntry.STAGE_0 }
            .associate { it.pathString to GitFile(it.fileMode, it.objectId) }
    }

    companion object {
        const val HEAD = "HEAD"
        const val MERGE_MESSAGE = "Notekea: sync"
        const val SAVED_MESSAGE = "Notekea: saved during the sync"
        const val NOT_MERGED = "The remote's changes could not be brought in"
        const val FILE_AND_FOLDER =
            "A note and a folder (or another kind of file) share a name here and on the remote, rename one:"
        private const val NEW_LINE = "\n"
        private const val BOTH_KEPT = "both versions kept of"
    }
}
