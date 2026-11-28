package fr.myonlynotes.data

import kotlinx.coroutines.flow.Flow

class NotesRepository(private val dao: NoteDao) {

    fun observeNotes(category: String?, query: String): Flow<List<Note>> =
        dao.observeNotes(category, query.trim())

    fun observeAllNotes(): Flow<List<Note>> = dao.observeAllNotes()

    fun observeNote(id: Long): Flow<Note?> = dao.observeNote(id)

    fun observeCategories(): Flow<List<CategoryCount>> = dao.observeCategories()

    fun observeUncategorizedCount(): Flow<Int> = dao.observeUncategorizedCount()

    suspend fun getAllNotes(): List<Note> = dao.getAllNotes()

    suspend fun getNote(id: Long): Note? = dao.getNote(id)

    suspend fun insert(note: Note): Long = dao.insert(note)

    suspend fun update(note: Note) = dao.update(note)

    suspend fun delete(id: Long) = dao.deleteById(id)

    /** Remplace le contenu complet de la base (utilisé par l'import de sauvegarde). */
    suspend fun importAll(notes: List<Note>) {
        dao.clearAll()
        notes.forEach { insert(it) }
    }

    suspend fun renameCategory(oldName: String, newName: String) =
        dao.renameCategory(oldName, newName, System.currentTimeMillis())

    suspend fun clearCategory(name: String) =
        dao.clearCategory(name, System.currentTimeMillis())
}
