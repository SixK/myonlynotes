package fr.myonlynotes.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Query(
        """
        SELECT * FROM notes
        WHERE (:category IS NULL OR category = :category)
          AND (
            :query = ''
            OR title LIKE '%' || :query || '%' COLLATE NOCASE
            OR body LIKE '%' || :query || '%' COLLATE NOCASE
            OR category LIKE '%' || :query || '%' COLLATE NOCASE
          )
        ORDER BY updatedAt DESC
        """,
    )
    fun observeNotes(category: String?, query: String): Flow<List<Note>>

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<Note>>

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun getAllNotes(): List<Note>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeNote(id: Long): Flow<Note?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNote(id: Long): Note?

    @Insert
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notes")
    suspend fun clearAll()

    @Query(
        """
        SELECT category AS name, COUNT(*) AS count
        FROM notes
        WHERE category != ''
        GROUP BY category
        ORDER BY category COLLATE NOCASE
        """,
    )
    fun observeCategories(): Flow<List<CategoryCount>>

    @Query("SELECT COUNT(*) FROM notes WHERE category = ''")
    fun observeUncategorizedCount(): Flow<Int>

    @Query("UPDATE notes SET category = :newName, updatedAt = :now WHERE category = :oldName")
    suspend fun renameCategory(oldName: String, newName: String, now: Long)

    @Query("UPDATE notes SET category = '', updatedAt = :now WHERE category = :name")
    suspend fun clearCategory(name: String, now: Long)
}
