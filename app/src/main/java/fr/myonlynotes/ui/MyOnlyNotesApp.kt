package fr.myonlynotes.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.myonlynotes.ui.categories.CategoriesScreen
import fr.myonlynotes.ui.detail.NoteDetailScreen
import fr.myonlynotes.ui.editor.NoteEditorScreen
import fr.myonlynotes.ui.notes.NotesScreen

private object Routes {
    const val Notes = "notes"
    const val Categories = "categories"
    const val NoteDetail = "note/{noteId}"
    const val NoteEditor = "edit?noteId={noteId}&category={category}"

    fun noteDetail(noteId: Long): String = "note/$noteId"

    fun noteEditor(noteId: Long = 0L, category: String = ""): String =
        "edit?noteId=$noteId&category=${Uri.encode(category)}"
}

@Composable
fun MyOnlyNotesApp() {
    val navController = rememberNavController()
    val viewModel: MainViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = Routes.Notes,
    ) {
        composable(Routes.Notes) {
            NotesScreen(
                viewModel = viewModel,
                onOpenNote = { navController.navigate(Routes.noteDetail(it)) },
                onNewNote = { category -> navController.navigate(Routes.noteEditor(category = category)) },
                onOpenCategories = { navController.navigate(Routes.Categories) },
            )
        }

        composable(Routes.Categories) {
            CategoriesScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.NoteDetail,
            arguments = listOf(navArgument("noteId") { type = NavType.LongType }),
        ) { entry ->
            val noteId = entry.arguments?.getLong("noteId") ?: 0L
            NoteDetailScreen(
                noteId = noteId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.noteEditor(noteId = it)) },
            )
        }

        composable(
            route = Routes.NoteEditor,
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.LongType
                    defaultValue = 0L
                },
                navArgument("category") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            NoteEditorScreen(
                noteId = entry.arguments?.getLong("noteId") ?: 0L,
                initialCategory = entry.arguments?.getString("category").orEmpty(),
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
