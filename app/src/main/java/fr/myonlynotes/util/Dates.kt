package fr.myonlynotes.util

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val displayFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.FRENCH)

private val exportFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRENCH)

private val fileStampFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd-HHmm", Locale.FRENCH)

fun formatDisplayDate(epochMillis: Long): String =
    displayFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))

fun formatExportDate(epochMillis: Long): String =
    exportFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))

fun formatFileStamp(epochMillis: Long = System.currentTimeMillis()): String =
    fileStampFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))

/** Relit une date d'export au format `dd/MM/yyyy à HH:mm` (voir [formatExportDate]). */
fun parseExportDate(raw: String): Long? =
    runCatching {
        LocalDateTime.parse(
            raw.trim(),
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRENCH),
        ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.getOrNull()
