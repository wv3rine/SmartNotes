package ru.hse.smartnotes.domain.recommendation

class TitleMatchStrategy : RecommendationStrategy {
    override val name: String = "TitleMatchStrategy"

    override fun recommend(ctx: RecommendationContext): List<LinkRecommendation> {
        val content = ctx.content
        if (content.isBlank()) return emptyList()

        val candidates = ctx.candidates
            .filter { it.title.isNotBlank() }
            .sortedByDescending { it.title.length }

        val out = mutableListOf<LinkRecommendation>()
        val contentTokens = tokenize(content)
        val usedTargets = mutableSetOf<Long>()

        for (candidate in candidates) {
            val title = candidate.title.trim()
            if (title.length < 3) continue

            val directMatch = findTitleOccurrence(content, title)
            if (directMatch != null) {
                val matched = content.substring(directMatch.first, directMatch.last + 1)
                out += LinkRecommendation(
                    source = name,
                    reason = "В тексте найдено упоминание этой заметки",
                    score = 1.0 + (title.length.coerceAtMost(40) / 100.0),
                    targetNoteId = candidate.id,
                    targetTitle = candidate.title,
                    action = RecommendationAction.AddHyperlink(directMatch.first, directMatch.last + 1, matched)
                )
                usedTargets += candidate.id
                continue
            }

            val titleTokens = tokenize(title)
            if (titleTokens.size >= 2) {
                val overlap = titleTokens.intersect(contentTokens)
                val ratio = overlap.size.toDouble() / titleTokens.size.toDouble()
                if (overlap.size >= 2 && ratio >= 0.5 && candidate.id !in usedTargets) {
                    out += LinkRecommendation(
                        source = name,
                        reason = "Найдены общие ключевые слова",
                        score = 0.55 + ratio,
                        targetNoteId = candidate.id,
                        targetTitle = candidate.title,
                        action = RecommendationAction.AddLink
                    )
                    usedTargets += candidate.id
                }
            }
        }

        return out
    }

    private fun findTitleOccurrence(content: String, title: String): IntRange? {
        val pattern = Regex("(?<![\\p{L}\\p{N}])${Regex.escape(title)}(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
        return pattern.find(content)?.range
    }

    private fun tokenize(text: String): Set<String> = text
        .lowercase()
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .map { it.trim() }
        .filter { it.length >= 4 && it !in stopWords }
        .toSet()

    private val stopWords = setOf(
        "это", "как", "или", "для", "при", "что", "если", "также", "этот", "эта", "эти",
        "note", "notes", "with", "from", "this", "that"
    )
}
