package de.strix.marxversion.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import de.strix.marxversion.data.Full
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.Verse
import de.strix.marxversion.data.f
import de.strix.marxversion.logic.BookSearch
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.DsField
import de.strix.marxversion.ui.ds.Space
import de.strix.marxversion.ui.ds.TextBtn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ── 🔍 #710 search i th book (D-116 · logic/BookSearch.kt): a field on top o th 📚 Read list · typing swaps th chapter list
//    4 th hits (¶ ref + a cut around th hit, hit i bold) · tap = th reader opens at that ¶ · Back / ✕ = th chapters again ──

/** 1 switch (crew default ❓ D-116): false = th Read tab as it was */
const val SEARCH_ON = true

/** from here on a query is searched (1 letter = half th book) */
const val SEARCH_MIN = 2

/** th ¶ as th reader shows it i `lang` (= [verseText] wo a composition): DE · EN · th lang's own book, else EN, else DE */
fun searchText(v: Verse, lang: Lang, full: Full?): String = when {
    lang == Lang.DE -> v.de
    lang != Lang.EN && full?.v?.containsKey(v.id) == true -> full.v.getValue(v.id)
    v.en.isNotBlank() -> v.en.replace(" ¶ ", " ")
    else -> v.de
}

/** wh was searched ([query], aftr a typo fix = [BookSearch.Result.used]) + wh came back */
data class Found(val query: String, val result: BookSearch.Result) {
    /** th words 2 put i bold */
    val shown get() = result.used ?: query
}

/**
 * th hits 4 `q` i th lang on screen · null = not searching (shorter than [SEARCH_MIN]) o th 1st answer isn't there yet
 * th book is folded once per search session, off th main thread, + dropped when th field is empty again (it's a 2nd copy o th txt)
 * typing: th old hits stay up til th new ones r there (no blank flash) · 150 ms wait = 1 search per pause, not per key
 */
@Composable
fun rememberBookSearch(verses: List<Verse>, q: String): Found? {
    val lang = LocalLang.current
    val full = LocalFull.current
    val on = q.trim().length >= SEARCH_MIN
    val index by produceState<BookSearch?>(null, lang, full, on) {
        value = if (!on) null else withContext(Dispatchers.Default) { BookSearch.of(verses, { it.id }, { it.page }) { searchText(it, lang, full) } }
    }
    val found by produceState<Found?>(null, index, q) {
        val ix = index
        if (ix == null) { value = null; return@produceState }
        if (value != null) delay(150)
        value = withContext(Dispatchers.Default) { Found(q.trim(), ix.find(q)) }
    }
    return found.takeIf { on }
}

/** 🔍 th field · ✕ (only w txt i it) empties it · keyboard's 🔍 key = keyboard away, hits stay */
@Composable
fun SearchField(q: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    val hint = tr("Im Buch suchen", "Search the book")
    val clearCd = tr("Suche leeren", "Clear search")
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        DsField(q, { onChange(it.take(80).replace('\n', ' ')) }, Modifier.weight(1f).testTag("bookSearch"), placeholder = "🔍 $hint",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }))
        if (q.isNotEmpty()) TextBtn("✕", { onChange(""); focus.clearFocus() }, Modifier.testTag("bookSearchClear").semantics { contentDescription = clearCd }, tight = true)
    }
}

/** th hits as list items (inside ReadScreen's LazyColumn, instead o th chapters) */
fun LazyListScope.searchHits(found: Found?, verse: (String) -> Verse?, open: (Verse) -> Unit) {
    item(key = "searchHead") {
        val r = found?.result
        val line = when {
            r == null -> "…"
            r.total == 0 -> tr("Nichts gefunden — anderes Wort?", "Nothing found — try another word?")
            r.total > r.hits.size -> tr("Fundstellen: %d · gezeigt: %d", "Passages found: %d · shown: %d").f(r.total, r.hits.size)
            else -> tr("Fundstellen: %d", "Passages found: %d").f(r.total)
        }
        Column(Modifier.padding(horizontal = Space.gutter, vertical = Space.s)) {
            // ♿ TalkBack says th count when it changes (th list below changes silently)
            Text(line, style = MaterialTheme.typography.labelMedium, color = Ds.inkMuted,
                modifier = Modifier.testTag("searchCount").semantics { liveRegion = LiveRegionMode.Polite })
            r?.used?.let { Text(tr("Zeige Treffer für „%s“", "Showing results for “%s”").f(it), style = MaterialTheme.typography.labelMedium, color = Ds.ink) }
        }
    }
    val hits = found?.result?.hits.orEmpty()
    items(hits, key = { "hit" + it.id }) { h -> verse(h.id)?.let { v -> HitRow(v, found?.shown.orEmpty()) { open(v) } } }
}

@Composable
private fun HitRow(v: Verse, query: String, onClick: () -> Unit) {
    val text = searchText(v, LocalLang.current, LocalFull.current)
    val mark = SpanStyle(fontWeight = FontWeight.Bold, color = Ds.redDeep)
    val body = remember(v.id, query, text) {
        val sn = BookSearch.snippet(text, query)
        buildAnnotatedString { append(sn.text); sn.marks.forEach { addStyle(mark, it.first, it.last + 1) } }
    }
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp)
        .padding(horizontal = Space.gutter, vertical = Space.s)) {
        Text(ref(v), style = MaterialTheme.typography.labelMedium, color = Ds.inkMuted)
        Text(body, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif), color = Ds.ink)
    }
    HorizontalDivider(color = Ds.line, modifier = Modifier.padding(horizontal = Space.gutter))
}
