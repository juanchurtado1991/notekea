package app.notekea.feature.sync.data

internal class UnfinishedMergeException :
    IllegalStateException("This vault was left in the middle of a merge: repair it before syncing again")
