package ru.hse.smartnotes.core


import NotesRepository
import NotesRepositoryImpl
import android.content.Context
import androidx.room.Room
import ru.hse.smartnotes.data.local.AppDatabase
import ru.hse.smartnotes.domain.recommendation.CompositeRecommendationEngine
import ru.hse.smartnotes.domain.recommendation.RecommendationEngine
import ru.hse.smartnotes.domain.recommendation.TitleMatchStrategy
import ru.hse.smartnotes.domain.graph.BuildGraphUseCase

class AppContainer(context: Context) {
    val userPrefs = UserPrefs(context)
    val buildGraphUseCase = BuildGraphUseCase()
    val recommendationEngine: RecommendationEngine =
        CompositeRecommendationEngine(
            strategies = listOf(
                TitleMatchStrategy()
            )
        )

    private val db: AppDatabase = Room.databaseBuilder(
        context,
        AppDatabase::class.java,
        "smartnotes.db"
    ).build()

    val notesRepository: NotesRepository =
        NotesRepositoryImpl(db.noteDao(), db.noteLinkDao(), db.noteAnchorDao())
}