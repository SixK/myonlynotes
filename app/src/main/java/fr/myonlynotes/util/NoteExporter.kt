package fr.myonlynotes.util

import fr.myonlynotes.data.Note
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONObject

/**
 * Sérialisation des notes vers des formats de fichiers ouverts.
 *
 * Le module est volontairement pur (aucune dépendance Android) afin de pouvoir
 * être testé sur le JVM et réutilisé pour l'import.
 */
object NoteExporter {

    private const val UNTITLED = "Sans titre"
    private const val UNCATEGORIZED = "Sans catégorie"

    fun suggestedBaseName(now: Long = System.currentTimeMillis()): String =
        "mes-notes-${formatFileStamp(now)}"

    fun suggestedNoteFileName(note: Note): String {
        val fallback = "note-${note.id}"
        val base = sanitizePathPart(note.title.ifBlank { fallback }, fallback).take(60)
        return "$base.md"
    }

    /** Toutes les notes dans un seul fichier Markdown lisible. */
    fun toMarkdown(
        notes: List<Note>,
        exportedAt: Long = System.currentTimeMillis(),
    ): String = buildString {
        appendLine("# Mes notes")
        appendLine()
        appendLine("_Exporté le ${formatExportDate(exportedAt)}_")
        appendLine()
        if (notes.isEmpty()) {
            appendLine("_Aucune note._")
            return@buildString
        }
        notes.forEach { note ->
            appendLine("---")
            appendLine()
            appendLine("## ${displayTitle(note)}")
            appendLine()
            appendLine("**Catégorie :** ${displayCategory(note)}  ")
            appendLine(
                "**Créée le :** ${formatExportDate(note.createdAt)} · " +
                    "**Modifiée le :** ${formatExportDate(note.updatedAt)}",
            )
            appendLine()
            val body = note.body.trimEnd()
            if (body.isNotEmpty()) {
                appendLine(body)
                appendLine()
            }
        }
    }.trimEnd() + "\n"

    /** Une note seule, au format Markdown. */
    fun toSingleMarkdown(note: Note): String = buildString {
        appendLine("# ${displayTitle(note)}")
        appendLine()
        appendLine("**Catégorie :** ${displayCategory(note)}  ")
        appendLine("**Créée le :** ${formatExportDate(note.createdAt)}  ")
        appendLine("**Modifiée le :** ${formatExportDate(note.updatedAt)}")
        val body = note.body.trimEnd()
        if (body.isNotEmpty()) {
            appendLine()
            appendLine(body)
        }
    }.trimEnd() + "\n"

    /** Sauvegarde complète et sans perte, destinée à un futur import. */
    fun toJson(
        notes: List<Note>,
        exportedAt: Long = System.currentTimeMillis(),
    ): String = buildString {
        append("{\n")
        append("  \"application\": \"MyOnlyNotes\",\n")
        append("  \"formatVersion\": 1,\n")
        append("  \"exportedAt\": ").append(exportedAt).append(",\n")
        append("  \"notes\": [")
        notes.forEachIndexed { index, note ->
            if (index > 0) append(',')
            append("\n    {\n")
            append("      \"id\": ").append(note.id).append(",\n")
            append("      \"title\": ").appendJsonString(note.title).append(",\n")
            append("      \"body\": ").appendJsonString(note.body).append(",\n")
            append("      \"category\": ").appendJsonString(note.category).append(",\n")
            append("      \"createdAt\": ").append(note.createdAt).append(",\n")
            append("      \"updatedAt\": ").append(note.updatedAt).append('\n')
            append("    }")
        }
        if (notes.isNotEmpty()) append('\n')
        append("  ]\n")
        append("}\n")
    }

    /**
     * Archive ZIP contenant un fichier Markdown par note, rangé dans un dossier
     * par catégorie, plus un index global.
     */
    fun toZip(
        notes: List<Note>,
        exportedAt: Long = System.currentTimeMillis(),
    ): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            writeEntry(zip, "index.md", toMarkdown(notes, exportedAt))

            val usedPaths = mutableSetOf<String>()
            notes.forEach { note ->
                val folder = sanitizePathPart(
                    note.category.ifBlank { UNCATEGORIZED },
                    fallback = "Sans catégorie",
                )
                val base = sanitizePathPart(
                    note.title.ifBlank { "note-${note.id}" },
                    fallback = "note-${note.id}",
                ).take(80)

                var candidate = "$folder/$base.md"
                var suffix = 2
                while (!usedPaths.add(candidate.lowercase(Locale.ROOT))) {
                    candidate = "$folder/$base-$suffix.md"
                    suffix++
                }

                writeEntry(zip, candidate, toSingleMarkdown(note))
            }
        }
        return output.toByteArray()
    }

    /**
     * Reprise des notes à partir d'une sauvegarde Markdown (document global
     * exporté, ou note unique).
     */
    fun fromMarkdown(markdown: String, now: Long = System.currentTimeMillis()): List<Note> {
        val normalized = markdown.trim()
        if (normalized.isBlank()) return emptyList()
        val blocks = Regex("(?m)^[ \t]*---[ \t]*\r?\n").split(normalized)
        val noteBlocks = if (blocks.size > 1) blocks.drop(1) else listOf(normalized)
        return noteBlocks.mapNotNull { it.toImportedNote(now) }.map { it.copy(id = 0L) }
    }

    /** Reprise des notes à partir d'une sauvegarde JSON complète. */
    fun fromJson(json: String): List<Note> {
        val root = JSONObject(json)
        val rawNotes = root.optJSONArray("notes") ?: return emptyList()
        val notes = mutableListOf<Note>()
        for (index in 0 until rawNotes.length()) {
            val obj = rawNotes.optJSONObject(index) ?: continue
            notes += Note(
                id = 0L,
                title = obj.optString("title", ""),
                body = obj.optString("body", ""),
                category = obj.optString("category", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
        return notes
    }

    /** Reprise des notes à partir d'une archive ZIP exportée. */
    fun fromZip(bytes: ByteArray, now: Long = System.currentTimeMillis()): List<Note> {
        val notes = mutableListOf<Note>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name != "index.md") {
                    val content = zip.readBytes().toString(Charsets.UTF_8)
                    val category = entry.name.substringBefore('/').ifBlank { UNCATEGORIZED }
                    content.toImportedNote(now, category)?.let { notes += it }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return notes.map { it.copy(id = 0L) }
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun displayTitle(note: Note): String =
        note.title.ifBlank { UNTITLED }

    private fun displayCategory(note: Note): String =
        note.category.ifBlank { UNCATEGORIZED }

    private fun sanitizePathPart(raw: String, fallback: String): String {
        val cleaned = raw
            .replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F\\u007F]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.', ' ')
            .take(80)
            .trim()
        return if (cleaned.isBlank() || cleaned == "." || cleaned == "..") fallback else cleaned
    }

    private fun StringBuilder.appendJsonString(value: String): StringBuilder {
        append('"')
        value.forEach { char ->
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (char < ' ') {
                    append("\\u")
                    append(char.code.toString(16).padStart(4, '0'))
                } else {
                    append(char)
                }
            }
        }
        append('"')
        return this
    }

    /**
     * Parse un bloc Markdown (note unique ou note d'une sauvegarde exportée)
     * et retourne null si le bloc ne décrit pas une note exploitable.
     */
    private fun String.toImportedNote(now: Long, fallbackCategory: String = ""): Note? {
        val lines = split("\n")
        var title: String? = null
        var category: String? = null
        var createdAt = now
        var updatedAt = now
        var bodyLines = mutableListOf<String>()
        var capturingBody = false

        for (rawLine in lines) {
            val line = rawLine.trim()
            val hashCount = line.count { it == '#' }
            if (hashCount > 0) {
                if (title != null) return null
                title = line.substring(hashCount).trim()
                capturingBody = false
                continue
            }
            if (title == null) continue
            if (line.contains("**Catégorie")) {
                val marker = "**Catégorie"
                val markerEnd = line.indexOf(marker) + marker.length
                val colonIdx = line.indexOf(':', markerEnd)
                category = line.substring(colonIdx + 1).trim().trimStart('*').trim()
                continue
            }
            if (line.contains("**Créée le")) {
                val marker = "**Créée le"
                val markerEnd = line.indexOf(marker) + marker.length
                val colonIdx = line.indexOf(':', markerEnd)
                parseExportDate(line.substring(colonIdx + 1).trim().trimStart('*').trim().substringBefore('·').trim())?.let { createdAt = it }
                continue
            }
            if (line.contains("**Modifiée le")) {
                val marker = "**Modifiée le"
                val markerEnd = line.indexOf(marker) + marker.length
                val colonIdx = line.indexOf(':', markerEnd)
                parseExportDate(line.substring(colonIdx + 1).trim().trimStart('*').trim())?.let { updatedAt = it }
                continue
            }
            capturingBody = true
            bodyLines += line
        }

        if (category == null) return null
        val finalTitle = title?.trim().orEmpty().ifBlank { "Sans titre" }
        val finalCategory = category.trim().ifBlank { fallbackCategory }
        val finalCreatedAt = createdAt
        val finalUpdatedAt = if (updatedAt > 0L) updatedAt else finalCreatedAt

        return Note(
            id = 0L,
            title = finalTitle,
            body = bodyLines.joinToString("\n").trim(),
            category = finalCategory,
            createdAt = finalCreatedAt,
            updatedAt = finalUpdatedAt,
        )
    }
}
