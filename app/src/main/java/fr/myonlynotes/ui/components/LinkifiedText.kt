package fr.myonlynotes.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import fr.myonlynotes.util.openExternalLink

private val URL_REGEX = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
private const val TRAILING_PUNCTUATION = ".,;:!?)]}»\"'"
private const val MIN_URL_LENGTH = 7

/**
 * Affiche un texte brut en transformant les URL http/https en liens cliquables.
 * Les liens sont ouverts par le gestionnaire externe (navigateur choisi par
 * l'utilisateur), jamais dans l'application.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun LinkifiedText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val context = LocalContext.current
    val linkColor = MaterialTheme.colorScheme.primary
    val linkStyles = remember(linkColor) {
        TextLinkStyles(
            style = SpanStyle(
                color = linkColor,
                textDecoration = TextDecoration.Underline,
            ),
        )
    }

    val annotatedText = remember(text, linkStyles) {
        buildAnnotatedString {
            var index = 0
            URL_REGEX.findAll(text).forEach { match ->
                append(text.substring(index, match.range.first))

                var url = match.value
                var trailing = ""
                while (url.isNotEmpty() && url.last() in TRAILING_PUNCTUATION) {
                    trailing = url.last() + trailing
                    url = url.dropLast(1)
                }

                if (url.length > MIN_URL_LENGTH) {
                    withLink(LinkAnnotation.Url(url, linkStyles)) {
                        append(url)
                    }
                } else {
                    append(url)
                }
                append(trailing)
                index = match.range.last + 1
            }
            append(text.substring(index))
        }
    }

    val uriHandler = remember(context) {
        object : UriHandler {
            override fun openUri(uri: String) {
                openExternalLink(context, uri)
            }
        }
    }

    CompositionLocalProvider(LocalUriHandler provides uriHandler) {
        Text(
            text = annotatedText,
            modifier = modifier,
            style = style,
        )
    }
}
