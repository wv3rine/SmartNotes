package ru.hse.smartnotes.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.hse.smartnotes.core.AppContainer
import ru.hse.smartnotes.presentation.note_detail.NoteEditScreen
import ru.hse.smartnotes.presentation.notes_list.NotesListScreen
import ru.hse.smartnotes.presentation.graph.GraphScreen

@Composable
fun AppNavHost(container: AppContainer, modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.NOTES, modifier = modifier) {
        composable(Routes.NOTES) {
            NotesListScreen(
                container = container,
                onCreate = { navController.navigate("${Routes.NOTE_EDIT}/0") },
                onOpen = { id -> navController.navigate("${Routes.NOTE_EDIT}/$id") },
                onOpenGraph = { navController.navigate(Routes.GRAPH) }
            )
        }

        composable(
            route = "${Routes.NOTE_EDIT}/{noteId}",
            arguments = listOf(navArgument("noteId") { type = NavType.LongType })
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
            NoteEditScreen(
                container = container,
                noteId = noteId,
                onBack = { navController.popBackStack() },
                onOpenNote = { id -> navController.navigate("${Routes.NOTE_EDIT}/$id") }
            )
        }

        composable(Routes.GRAPH) {
            GraphScreen(
                container = container,
                onBack = { navController.popBackStack() },
                onOpenNote = { id -> navController.navigate("${Routes.NOTE_EDIT}/$id") }
            )
        }
    }
}