package app.notekea.feature.clips.domain.clip

import app.notekea.feature.clips.domain.article.Article
import app.notekea.feature.clips.domain.article.PageVideo

data class WebClip(
    val url: String,
    val title: String,
    val notes: String,
    val article: Article,
    val videos: List<PageVideo> = emptyList(),
    val isWhole: Boolean = true
)
