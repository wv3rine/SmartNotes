package ru.hse.smartnotes.domain.recommendation

data class CandidateNote(
    val id: Long,
    val title: String
)

data class RecommendationContext(
    val currentNoteId: Long,
    val content: String,
    val candidates: List<CandidateNote>
)