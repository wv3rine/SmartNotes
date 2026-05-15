package ru.hse.smartnotes.domain.recommendation

interface RecommendationEngine {
    fun recommend(ctx: RecommendationContext): List<LinkRecommendation>
}