package app.notekea.feature.sync.data

import org.eclipse.jgit.dircache.DirCacheEditor
import org.eclipse.jgit.dircache.DirCacheEntry

internal class WrittenEntry(private val written: DirCacheEntry) : DirCacheEditor.PathEdit(written) {
    override fun apply(entry: DirCacheEntry) = entry.copyMetaData(written)
}
