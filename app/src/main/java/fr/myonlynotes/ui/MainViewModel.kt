package fr.myonlynotes.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.myonlynotes.data.CategoryCount
import fr.myonlynotes.data.Note
import fr.myonlynotes.data.NotesDatabase
import fr.myonlynotes.data.NotesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = NotesRepository(
        NotesDatabase.getInstance(application).noteDao(),
    )

    val searchQuery = MutableStateFlow("")

    /** null = toutes les notes, "" = sans catégorie, sinon nom de catégorie. */
    val selectedCategory = MutableStateFlow<String?>(null)

    val notes: StateFlow<List<Note>> =
        combine(selectedCategory, searchQuery) { category, query -> category to query }
            .flatMapLatest { (category, query) -> repository.observeNotes(category, query) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    val categories: StateFlow<List<CategoryCount>> =
        repository.observeCategories()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    val uncategorizedCount: StateFlow<Int> =
        repository.observeUncategorizedCount()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = 0,
            )

    fun setSearchQuery(query: String) {
        searchQuery.update { query }
    }

    fun selectCategory(category: String?) {
        selectedCategory.value = category
    }

    fun observeNote(id: Long) = repository.observeNote(id)

    suspend fun loadNote(id: Long): Note? = repository.getNote(id)

    suspend fun loadAllNotes(): List<Note> = repository.getAllNotes()

    suspend fun saveNote(
        noteId: Long,
        title: String,
        body: String,
        category: String,
    ) {
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim()
        val cleanBody = body.trimEnd()
        val cleanCategory = category.trim()

        if (noteId == 0L) {
            repository.insert(
                Note(
                    title = cleanTitle,
                    body = cleanBody,
                    category = cleanCategory,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            // Après une création, on retire les filtres pour que la nouvelle
            // note soit immédiatement visible au retour sur la liste.
            selectedCategory.value = null
            searchQuery.value = ""
        } else {
            val existing = repository.getNote(noteId) ?: return
            repository.update(
                existing.copy(
                    title = cleanTitle,
                    body = cleanBody,
                    category = cleanCategory,
                    updatedAt = now,
                ),
            )
        }
    }

    suspend fun deleteNote(id: Long) {
        repository.delete(id)
    }

    suspend fun importNotes(notes: List<Note>) = repository.importAll(notes)

    suspend fun renameCategory(oldName: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty() || cleanName == oldName) return

        repository.renameCategory(oldName, cleanName)
        if (selectedCategory.value == oldName) {
            selectedCategory.value = cleanName
        }
    }

    suspend fun deleteCategory(name: String) {
        repository.clearCategory(name)
        if (selectedCategory.value == name) {
            selectedCategory.value = null
        }
    }
}
