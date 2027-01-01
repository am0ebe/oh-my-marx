package de.strix.marxversion.ui.ds

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import de.strix.marxversion.R
import de.strix.marxversion.data.Lang
import de.strix.marxversion.ui.LocalLang

/**
 * 🔤 21 sizes ➡ 9 (design_system.md § 3) · weights 400 · 500 · 700 only · serif = Marx, sans = app + ppl
 * 🔑 a full sentence is nvr < 14sp · label-s 11 = floor (refs · timestamps · legal)
 * D-033 b ✔️ @1120 (D-058): Marx voice = bundled **Literata** (OFL, assets/licenses) · variable wght + opsz ➡ 1 file per style
 *   non-Latin glyphs (zh · ar · hi · bn · ur) fall back 2 th system font per glyph · book body = justified + hyphenated
 */
private val base = Typography()

/** 📖 Literata: roman cut at opsz 12 (17sp text) · italic at opsz 18 (quotes) · was 2 variable files + FontVariation til #218 */
// @1120 #218: 5 static instances, Latin + Greek + Cyrillic only (bin/font_subset.sh · same weights + opsz as th variable setup) · −748 KB
val BookSerif = FontFamily(
    Font(R.font.literata_regular, FontWeight.Normal, FontStyle.Normal), Font(R.font.literata_medium, FontWeight.Medium, FontStyle.Normal),
    Font(R.font.literata_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.literata_italic, FontWeight.Normal, FontStyle.Italic), Font(R.font.literata_bold_italic, FontWeight.Bold, FontStyle.Italic),
)
private fun TextStyle.set(size: Int, line: Int, w: FontWeight) = copy(fontSize = size.sp, lineHeight = line.sp, fontWeight = w)

/** ✂️ D-137: a word longer than its line (big font, narrow label) breaks at a syllable w "-", not mid-letter ("Abonnem|ent") ·
 *  a word th fits whole on th nxt line still goes there (only `bookBody` fills its lines w hyphens, LineBreak.Paragraph)
 *  · rules = th shown lang's, not th fon's */
fun TextStyle.inLang(l: Lang) = copy(hyphens = Hyphens.Auto, localeList = LocaleList(l.locale.toLanguageTag()))

/** evy slot, M3's own ones 2 · MarxTheme hands it 2 MaterialTheme ➡ evy Text() inherits it */
fun Typography.inLang(l: Lang) = copy(
    displayLarge.inLang(l), displayMedium.inLang(l), displaySmall.inLang(l),
    headlineLarge.inLang(l), headlineMedium.inLang(l), headlineSmall.inLang(l),
    titleLarge.inLang(l), titleMedium.inLang(l), titleSmall.inLang(l),
    bodyLarge.inLang(l), bodyMedium.inLang(l), bodySmall.inLang(l),
    labelLarge.inLang(l), labelMedium.inLang(l), labelSmall.inLang(l))

val MarxTypography = Typography(
    displaySmall = base.displaySmall.set(28, 34, FontWeight.Bold),     // streak number · fx
    titleLarge = base.titleLarge.set(22, 28, FontWeight.Bold),         // screen title
    titleMedium = base.titleMedium.set(18, 24, FontWeight.Bold),       // panel + dialog title
    titleSmall = base.titleSmall.set(16, 22, FontWeight.Bold),         // section heading
    bodyLarge = base.bodyLarge.set(16, 24, FontWeight.Normal),         // main UI sentences
    bodyMedium = base.bodyMedium.set(14, 20, FontWeight.Normal),       // 2nd sentences · bubbles · callouts
    labelLarge = base.labelLarge.set(14, 20, FontWeight.Medium),       // btn txt
    labelMedium = base.labelMedium.set(12, 16, FontWeight.Medium),     // chips · action labels · tags · counters
    labelSmall = base.labelSmall.set(11, 16, FontWeight.Medium),       // floor
    headlineSmall = base.headlineSmall.set(24, 30, FontWeight.Bold).copy(fontFamily = BookSerif),  // book-title
)

/** 📖 book styles M3 has no slot 4 · `bookBody` × readScale at th call site */
object OmmType {
    val bookTitle @Composable @ReadOnlyComposable get() = MarxTypography.headlineSmall.inLang(LocalLang.current)
    /** section title i th book = red rubric (colour set by caller: Ds.red) */
    val bookHead @Composable @ReadOnlyComposable get() = HEAD.inLang(LocalLang.current)
    private val HEAD = TextStyle(fontFamily = BookSerif, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 24.sp)
    /** 🖨️ D-058 (🦠 @1120 "like a printed book"): block-justified + auto hyphens (Paragraph line breaker = fewer rivers)
     *  ⚠️ hyphenation follows th txt's locale ➡ callers set `localeList` 2 th shown lang (VerseView · NoteBubble) */
    val bookBody = TextStyle(fontFamily = BookSerif, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 26.sp,
        textAlign = TextAlign.Justify, hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph)
    val quote @Composable @ReadOnlyComposable get() = QUOTE.inLang(LocalLang.current)
    private val QUOTE = TextStyle(fontFamily = BookSerif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 30.sp)
    /** running head · folio — th only all-caps (caller uppercases) */
    val bookMeta @Composable @ReadOnlyComposable get() = META.inLang(LocalLang.current)
    private val META = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp)
    /** Primary-L label (16 bold, D-030 gallery @1113) */
    val primaryL @Composable @ReadOnlyComposable get() = MarxTypography.labelLarge.set(16, 20, FontWeight.Bold).inLang(LocalLang.current)
    val primaryS @Composable @ReadOnlyComposable get() = MarxTypography.labelLarge.copy(fontWeight = FontWeight.Bold).inLang(LocalLang.current)
    /** streak number on th star etc. */
    val display @Composable @ReadOnlyComposable get() = MarxTypography.displaySmall.inLang(LocalLang.current)
}
