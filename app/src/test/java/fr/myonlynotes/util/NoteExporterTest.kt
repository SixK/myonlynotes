package fr.myonlynotes.util

import fr.myonlynotes.data.Note
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class NoteExporterTest {

    private val createdAt = 1_700_000_000_000L
    private val updatedAt = 1_700_000_100_000L

    private val note = Note(
        id = 42,
        title = "Idées \"vrac\"",
        body = "Lien : https://example.com/path?q=1&x=2\nDeuxième ligne.",
        category = "Travail",
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private val emptyNote = Note(
        id = 43,
        title = "",
        body = "",
        category = "",
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    @Test
    fun markdownContientLeTitreLeCorpsEtLaCategorie() {
        val markdown = NoteExporter.toMarkdown(listOf(note), exportedAt = createdAt)

        assertTrue(markdown.contains("# Mes notes"))
        assertTrue(markdown.contains("## ${note.title}"))
        assertTrue(markdown.contains("**Catégorie :** Travail"))
        assertTrue(markdown.contains(note.body))
    }

    @Test
    fun markdownDUneNoteVideResteLisible() {
        val markdown = NoteExporter.toSingleMarkdown(emptyNote)

        assertTrue(markdown.contains("# Sans titre"))
        assertTrue(markdown.contains("**Catégorie :** Sans catégorie"))
    }

    @Test
    fun jsonEstValideEtSansPerte() {
        val json = JSONObject(
            NoteExporter.toJson(listOf(note, emptyNote), exportedAt = createdAt),
        )

        assertEquals("MyOnlyNotes", json.getString("application"))
        assertEquals(1, json.getInt("formatVersion"))
        assertEquals(createdAt, json.getLong("exportedAt"))

        val notes = json.getJSONArray("notes")
        assertEquals(2, notes.length())

        val first = notes.getJSONObject(0)
        assertEquals(note.id, first.getLong("id"))
        assertEquals(note.title, first.getString("title"))
        assertEquals(note.body, first.getString("body"))
        assertEquals(note.category, first.getString("category"))
        assertEquals(createdAt, first.getLong("createdAt"))
        assertEquals(updatedAt, first.getLong("updatedAt"))

        val second = notes.getJSONObject(1)
        assertEquals("", second.getString("title"))
        assertEquals("", second.getString("category"))
    }

    @Test
    fun zipContientUnFichierParNoteEtUnIndex() {
        val zipBytes = NoteExporter.toZip(listOf(note, emptyNote), exportedAt = createdAt)

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        assertTrue(entries.containsKey("index.md"))
        assertTrue(entries.keys.any { it.startsWith("Travail/") && it.endsWith(".md") })
        assertTrue(entries.keys.any { it.startsWith("Sans catégorie/") && it.endsWith(".md") })
        assertTrue(entries.values.any { it.contains("Deuxième ligne.") })
        assertTrue(entries.getValue("index.md").contains("# Mes notes"))
    }

    @Test
    fun lesNomsDeFichiersSontAssainis() {
        val dangerous = note.copy(title = "../../etc/passwd", category = "..")
        val zipBytes = NoteExporter.toZip(listOf(dangerous), exportedAt = createdAt)

        val names = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                names += entry.name
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        assertTrue(names.none { name -> name.split("/").any { it == ".." } })
        assertTrue(names.any { it.startsWith("Sans catégorie/") })
    }

    @Test
    fun fromMarkdownRecupereLesNotesExportees() {
        val markdown = NoteExporter.toMarkdown(listOf(note, emptyNote), exportedAt = createdAt)
        val restored = NoteExporter.fromMarkdown(markdown, now = createdAt)

        assertEquals(2, restored.size)
        val restoredNote = restored.first { it.title == note.title }
        assertEquals(note.body, restoredNote.body)
        assertEquals(note.category, restoredNote.category)
        assertTrue(restoredNote.createdAt > 0L)
        assertTrue(restoredNote.updatedAt > 0L)

        val restoredEmpty = restored.first { it.title == "Sans titre" }
        assertEquals("", restoredEmpty.body)
        assertEquals("Sans catégorie", restoredEmpty.category)
    }

    @Test
    fun fromJsonRecupereLesNotesSansPerte() {
        val restored = NoteExporter.fromJson(NoteExporter.toJson(listOf(note, emptyNote), exportedAt = createdAt))

        assertEquals(2, restored.size)
        val restoredNote = restored.first { it.title == note.title }
        assertEquals(note.body, restoredNote.body)
        assertEquals(note.category, restoredNote.category)
        assertEquals(note.createdAt, restoredNote.createdAt)
        assertEquals(note.updatedAt, restoredNote.updatedAt)

        val restoredEmpty = restored.first { it.title == "" }
        assertEquals("", restoredEmpty.body)
        assertEquals("", restoredEmpty.category)
    }

    @Test
    fun fromZipRecupereLesNotesEtLeursCategories() {
        val zipBytes = NoteExporter.toZip(listOf(note, emptyNote), exportedAt = createdAt)
        val restored = NoteExporter.fromZip(zipBytes, now = createdAt)

        assertEquals(2, restored.size)
        val restoredNote = restored.first { it.body.contains("Deuxième ligne.") }
        assertEquals(note.category, restoredNote.category)
        assertTrue(restoredNote.createdAt > 0L)
        assertTrue(restoredNote.updatedAt > 0L)

        val restoredEmpty = restored.first { it.title == "Sans titre" }
        assertEquals("Sans catégorie", restoredEmpty.category)
    }
}
