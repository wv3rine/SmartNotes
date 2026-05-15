package ru.hse.smartnotes.domain.recommendation

interface RecommendationStrategy {
    val name: String
    fun recommend(ctx: RecommendationContext): List<LinkRecommendation>
}