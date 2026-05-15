package ru.hse.smartnotes.domain.recommendation

data class LinkRecommendation(
    val source: String,          // e.g., "TitleMatchStrategy"
    val reason: String,          // human-readable explanation
    val score: Double,           // for ranking
    val targetNoteId: Long,
    val targetTitle: String,
    val action: RecommendationAction
)