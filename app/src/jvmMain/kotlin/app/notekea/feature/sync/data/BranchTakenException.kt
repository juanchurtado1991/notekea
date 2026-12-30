package app.notekea.feature.sync.data

internal class BranchTakenException(val current: String, val taken: String) :
    IllegalStateException("The vault is on $current and has a branch called $taken too")
