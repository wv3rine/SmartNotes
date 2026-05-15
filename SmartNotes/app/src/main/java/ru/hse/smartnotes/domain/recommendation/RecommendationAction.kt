package ru.hse.smartnotes.domain.recommendation

sealed class RecommendationAction {
    data class AddHyperlink(val start: Int, val end: Int, val matchedText: String) : RecommendationAction()
    object AddLink : RecommendationAction()
}