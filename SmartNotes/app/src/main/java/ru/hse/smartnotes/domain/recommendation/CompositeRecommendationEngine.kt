package ru.hse.smartnotes.domain.recommendation

class CompositeRecommendationEngine(
    private val strategies: List<RecommendationStrategy>
) : RecommendationEngine {

    override fun recommend(ctx: RecommendationContext): List<LinkRecommendation> {
        val all = strategies.flatMap { it.recommend(ctx) }

        // Deduplicate: same action+target+range (for hyperlink)
        val dedup = LinkedHashMap<String, LinkRecommendation>()
        for (r in all.sortedByDescending { it.score }) {
            val key = buildKey(r)
            if (!dedup.containsKey(key)) dedup[key] = r
        }
        return dedup.values.toList()
    }

    private fun buildKey(r: LinkRecommendation): String {
        return when (val a = r.action) {
            is RecommendationAction.AddLink ->
                "LINK:${r.targetNoteId}"
            is RecommendationAction.AddHyperlink ->
                "HYP:${r.targetNoteId}:${a.start}:${a.end}"
        }
    }
}