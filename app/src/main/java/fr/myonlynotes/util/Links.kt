package fr.myonlynotes.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import fr.myonlynotes.R

/**
 * Ouvre un lien http/https dans l'application externe choisie par
 * l'utilisateur (navigateur par défaut ou sélecteur Android).
 *
 * Aucun WebView n'est utilisé : les liens quittent volontairement MyOnlyNotes.
 */
fun openExternalLink(context: Context, rawUrl: String) {
    val uri = runCatching { rawUrl.toUri() }.getOrNull()
    val scheme = uri?.scheme?.lowercase()
    if (uri == null || (scheme != "http" && scheme != "https") || uri.host.isNullOrBlank()) {
        return
    }

    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
    }

    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.open_link_error, Toast.LENGTH_LONG).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, R.string.open_link_error, Toast.LENGTH_LONG).show()
    }
}

fun shareNote(context: Context, title: String, body: String) {
    val subject = title.ifBlank { context.getString(R.string.untitled) }
    val text = buildString {
        appendLine(subject)
        if (body.isNotBlank()) {
            appendLine()
            append(body)
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(
        Intent.createChooser(intent, context.getString(R.string.share_note)),
    )
}
