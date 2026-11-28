package fr.myonlynotes.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

suspend fun writeTextToUri(context: Context, uri: Uri, content: String) {
    writeBytesToUri(context, uri, content.toByteArray(Charsets.UTF_8))
}

suspend fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray) {
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val stream = listOf("wt", "rwt", "w").firstNotNullOfOrNull { mode ->
            runCatching { resolver.openOutputStream(uri, mode) }.getOrNull()
        } ?: throw IOException("Impossible d'ouvrir le fichier de destination")
        stream.use { it.write(bytes) }
    }
}

/** Lit le contenu d'un fichier déjà existant (point d'entrée d'un import). */
suspend fun readBytesFromUri(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    val stream = context.contentResolver.openInputStream(uri)
        ?: throw IOException("Impossible d'ouvrir le fichier source")
    stream.use { it.readBytes() }
}
