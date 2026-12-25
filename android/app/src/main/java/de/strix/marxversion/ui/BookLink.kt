package de.strix.marxversion.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import de.strix.marxversion.data.Verse
import de.strix.marxversion.ui.ds.Ds

/**
 * 🔗 book links (🦠 #618 "share book link i chat ➡ opens at th exact same place")
 *  link = `https://scagent.de/oh-my-marx/b/?v=<verse id>` (outside th app: landing page `bin/book.html` ➡ `ohmymarx://b/<id>`)
 *  i a chat bubble ([ChatText]) th link shows as "📖 Kapital 1,3 · MEW S. 49" ➡ tap = reader at that ¶ (no browser)
 */
const val BOOK_LINK = "https://scagent.de/oh-my-marx/b/?v="
fun bookLink(verse: String) = BOOK_LINK + verse

/** verse ids: "1,3" · "13,105" · "V1,2" (Vorworte) · "25,34" */
private val BOOK_RX = Regex("""(?:https?://scagent\.de/oh-my-marx/b/?\?v=|ohmymarx://b/)([A-Za-z]?[0-9]{1,2},[0-9]{1,4})""")
private val BOOK_ID = Regex("[A-Za-z]?[0-9]{1,2},[0-9]{1,4}")
/** th id out o an `ohmymarx://b/<id>` link · th WHOLE path part must be an id (review_1225: "1,1<anything>" matched its front) */
fun bookId(raw: String?): String? = raw?.takeIf { BOOK_ID.matches(it) }
/** th verse ids linked i a msg, i order */
fun bookLinks(text: String): List<String> = BOOK_RX.findAll(text).map { it.groupValues[1] }.toList()

/** how a screen finds + opens a linked ¶ · MainActivity provides it (nav + content) */
class VerseLinks(val verse: (String) -> Verse?, val open: (Verse) -> Unit)
val LocalVerseLinks = staticCompositionLocalOf<VerseLinks?> { null }

/** chat txt w book links as tappable "📖 <ref>" · unknown id / no provider = plain txt */
@Composable
fun ChatText(text: String, modifier: Modifier = Modifier) {
    val links = LocalVerseLinks.current
    val hits = if (links == null) emptyList() else BOOK_RX.findAll(text).toList()
    if (hits.isEmpty()) { Text(text, modifier); return }
    val verses = hits.map { links!!.verse(it.groupValues[1]) }
    val labels = verses.map { v -> v?.let { "📖 " + ref(it) } }
    val s = buildAnnotatedString {
        var at = 0
        hits.forEachIndexed { i, m ->
            append(text.substring(at, m.range.first))
            val v = verses[i]
            if (v == null) append(m.value)
            else withLink(LinkAnnotation.Clickable("v:${v.id}", TextLinkStyles(SpanStyle(color = Ds.red, fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline))) { links!!.open(v) }) { append(labels[i]!!) }
            at = m.range.last + 1
        }
        append(text.substring(at))
    }
    Text(s, modifier)
}
