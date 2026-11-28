package fr.myonlynotes.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Une note strictement textuelle.
 *
 * [category] est une chaîne libre : une chaîne vide signifie « sans catégorie ».
 * Les catégories sont dérivées des notes, ce qui évite de maintenir une table
 * séparée et garantit qu'une catégorie vide n'existe jamais.
 */
@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String = "",
    val body: String = "",
    val category: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
