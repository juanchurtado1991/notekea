package app.notekea.feature.sync.data

internal class LeftByGitException :
    IllegalStateException("Git has this vault in a state that Notekea does not finish")
