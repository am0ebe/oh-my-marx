package de.strix.marxversion

import android.graphics.Bitmap
import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import de.strix.marxversion.data.BookChapter
import de.strix.marxversion.data.BookManifest
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.PackInfo
import de.strix.marxversion.data.Tr
import de.strix.marxversion.data.t
import de.strix.marxversion.logic.Cell
import de.strix.marxversion.logic.Orden
import de.strix.marxversion.logic.stampCard
import de.strix.marxversion.ui.AppVm
import de.strix.marxversion.ui.BookAskDialog
import de.strix.marxversion.ui.BookBar
import de.strix.marxversion.ui.BookMobileDialog
import de.strix.marxversion.ui.BookWishDialog
import de.strix.marxversion.ui.HookedUnlockDialog
import de.strix.marxversion.ui.MarxTheme
import de.strix.marxversion.ui.MilestoneScreen
import de.strix.marxversion.ui.NewOrdenDialog
import de.strix.marxversion.ui.PromotionScreen
import de.strix.marxversion.ui.RELEASES
import de.strix.marxversion.ui.ShareAppPanel
import de.strix.marxversion.ui.StempeluhrPane
import de.strix.marxversion.ui.TimeWheelDialog
import de.strix.marxversion.ui.VoiceAskDialog
import de.strix.marxversion.ui.WhatsNewDialog
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * 🌐 #769 evy screen i 13 langs, th real app: is a txt cut off · i a wrong script · still English?
 *   cut     a line lost, o shortened w "…" (font 100 %)
 *   script  a letter th's neither this lang's own nor Latin
 *   english same words as th English walk showed (names, "Marx", numbers = fine ➡ SAME)
 * data files hv their own check (bin/slips.py) · this 1 sees wh th screen makes o them
 * 1 lang only: --tests '*LangWalkTest*AR*' · report ➡ app/build/langs/report_XX.txt · w -Pshots also a PNG per screen + lang
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class LangWalkTest(private val param: Lang) {
    @get:Rule val rule = createEmptyComposeRule(effectRule)

    private val out = File(System.getProperty("shotsDir")?.let { File(it).parentFile } ?: File("build"), "langs")
    private val shots = System.getProperty("shots") == "1"
    private val found = sortedSetOf<String>()
    private lateinit var lang: Lang
    private var table: Tr? = null

    private fun pump() { repeat(3) { shadowOf(Looper.getMainLooper()).idle() }; rule.mainClock.advanceTimeBy(1500); rule.waitForIdle() }
    private fun t(de: String, en: String) = table.t(lang, de, en)
    private fun has(s: String) = rule.onAllNodesWithText(s, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun tab(s: String) {
        rule.waitUntil(20_000) { rule.onAllNodesWithText(s).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(s).fetchSemanticsNodes().let { l -> rule.onAllNodesWithText(s)[l.indices.maxBy { l[it].boundsInRoot.top }].performClick() }
        pump()
    }
    private fun scroll() {
        val r = rule.onAllNodes(isRoot()).fetchSemanticsNodes().withIndex().maxBy { it.value.size.height }.index
        rule.onAllNodes(isRoot())[r].performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.2f, durationMillis = 2000) }; pump()   // slow = no fling past ½ a screen
    }

    private val scripts = mapOf(
        Lang.ZH to setOf("HAN"), Lang.RU to setOf("CYRILLIC"), Lang.AR to setOf("ARABIC"), Lang.UR to setOf("ARABIC"),
        Lang.HI to setOf("DEVANAGARI"), Lang.BN to setOf("BENGALI"))
    private fun alien(s: String) = s.codePoints().toArray().filter { Character.isLetter(it) }.map { Character.UnicodeScript.of(it).name }
        .firstOrNull { it !in setOf("LATIN", "COMMON", "INHERITED") && it !in scripts[lang].orEmpty() }

    /** Marx quotes Greek (¶ 8,13, on Plans since th parts r ~10 min): right only if th English walk showed th very same foreign words on this screen */
    private fun quotedInEnglish(script: String, screen: String, x: String): Boolean {
        val words = Regex("\\p{L}+").findAll(x).map { it.value }.filter { w -> w.codePoints().anyMatch { Character.UnicodeScript.of(it).name == script } }.toList()
        return words.isNotEmpty() && words.all { w -> english[screen].orEmpty().any { w in it } }
    }

    /** a translation th reads like th English on purpose (fr "Pause", es "Capital %s") = i th table · DE hs no table ➡ SAME_DE */
    private val sameHere by lazy { table?.ui.orEmpty().filter { (en, t) -> en == t }.keys.map { en ->
        Regex(en.split(Regex("%(?:\\d+\\$)?[-0]?\\d*[sdf]")).joinToString(".+") { Regex.escape(it) }) }.filter { it.pattern != ".+" } }
    private fun same(x: String) = if (lang == Lang.DE) SAME_DE.containsMatchIn(x) else x.replace(Regex("^\\P{L}+"), "").let { bare -> sameHere.any { it.matches(x) || it.matches(bare) } }

    /** wh th reader wrote is no translation · a note anoth tst saved is still there i th nxt one (CI 1770: "Mehrwert, merken" on My Capital) */
    private var appVm: AppVm? = null
    private fun myNotes() = appVm?.marks?.value.orEmpty().mapNotNull { it.note?.trim() }

    private fun look(screen: String) {
        pump()
        rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEachIndexed { i, root ->
            fun walk(n: SemanticsNode) {
                val s = n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty().trim()
                val said = n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ").orEmpty().trim()
                if (s.isNotEmpty() && n.boundsInRoot.width > 1f && n.boundsInRoot.height > 1f) {
                    val res = mutableListOf<TextLayoutResult>()
                    n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(res)
                    res.firstOrNull()?.let { tl ->
                        val line = if (tl.lineCount > 0) tl.getLineBottom(0) - tl.getLineTop(0) else 0f
                        val dots = (0 until tl.lineCount).any { tl.isLineEllipsized(it) }
                        val lost = tl.multiParagraph.didExceedMaxLines && tl.layoutInput.overflow != TextOverflow.Ellipsis
                        // "Копирова / ть" under an icon: a label too long 4 its column is broken anywhere (long txt = hyphenated, zh = anywhere is right)
                        val torn = s.length < 40 && lang != Lang.ZH && (0 until tl.lineCount - 1).any { i ->
                            val e = tl.getLineEnd(i); val c = tl.layoutInput.text
                            e in 1 until c.length && c[e - 1].isLetter() && c[e].isLetter() }
                        if (torn) add("torn", screen, s)
                        if (dots) add("cut …", screen, s)
                        else if (lost || tl.multiParagraph.height - tl.size.height > line / 4 ||
                            (!tl.layoutInput.softWrap && tl.multiParagraph.width - tl.size.width > line / 4)) add("cut", screen, s)
                    }
                }
                for (x in listOf(s, said)) if (x.isNotEmpty()) {
                    if (lang == Lang.EN) english.getOrPut(screen) { mutableSetOf() } += x
                    else {
                        if (NATIVE.none { it in x }) alien(x)?.takeIf { sc -> !quotedInEnglish(sc, screen, x) }?.let { add("script $it", screen, x) }
                        if (lang in scripts && x.length == 1 && x[0] in 'A'..'Z') add("script LATIN", screen, x)      // Urdu week row: S S F T W T M
                        if (x in english[screen].orEmpty() && Regex("\\p{L}{3,}").containsMatchIn(x) && !SAME.containsMatchIn(x) && !same(x) && x !in myNotes()) add("english", screen, x)
                    }
                }
                n.children.forEach(::walk)
            }
            walk(root)
            if (shots) (root.root as? androidx.compose.ui.platform.ViewRootForTest)?.view?.takeIf { it.width > 0 && it.height > 0 }?.let { v ->
                val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
                v.draw(android.graphics.Canvas(b))
                val small = Bitmap.createScaledBitmap(b, v.width / 3, v.height / 3, true)
                out.mkdirs(); File(out, "${lang.name}_$screen${if (i > 0) "_$i" else ""}.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
                b.recycle(); small.recycle()
            }
        }
    }
    private fun add(kind: String, screen: String, s: String) { found += "$kind | ${lang.name} | $screen | ${s.replace(Regex("\\s+"), " ").take(90)}" }

    private fun app() = ActivityScenario.launch(MainActivity::class.java).use { sc ->
        fun back() { sc.onActivity { it.onBackPressedDispatcher.onBackPressed() }; pump() }
        lateinit var vm: AppVm
        sc.onActivity { vm = ViewModelProvider(it)[AppVm::class.java] }
        appVm = vm
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }
        vm.setLang(lang)
        val today = t("Heute", "Today")
        rule.waitUntil(60_000) { pump(); has(today) && has(t("Pläne", "Plans")) }
        repeat(5) { Thread.sleep(100); pump() }                 // th quote card is painted on a worker ➡ else its shot = th last language's
        look("today"); scroll(); look("today_2"); scroll(); look("today_3")
        tab(t("Pläne", "Plans")); look("plans"); scroll(); look("plans_2")
        rule.onAllNodes(androidx.compose.ui.test.hasScrollToIndexAction()).onFirst()
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("nextUnlock")); pump(); look("plans_3")      // ~10 min o txt above th list
        tab(t("Lesen", "Read")); look("read"); scroll(); look("read_2"); scroll(); look("read_3")
        tab(t("Mein Kapital", "My Capital")); look("mine"); scroll(); look("mine_2"); scroll(); look("mine_3")
        rule.onAllNodesWithContentDescription(t("Einstellungen", "Settings")).onFirst().performClick(); pump()
        look("settings"); repeat(6) { scroll(); look("settings_${it + 2}") }
        back()
        tab(today)                                              // th 🪝 door sits i Today's top bar
        vm.setTestMode(true)
        rule.waitUntil(20_000) { pump(); rule.onAllNodesWithContentDescription(t("Hooked-Modus", "Hooked mode"), substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithContentDescription(t("Hooked-Modus", "Hooked mode"), substring = true).onFirst().performClick(); pump()
        look("hooked"); scroll(); look("hooked_2"); scroll(); look("hooked_3")
        back(); vm.setTestMode(false); pump()
    }

    /** th same dialogs + moments as A11yAuditTest.parts() */
    private fun parts() {
        fun show(name: String, content: @Composable () -> Unit) =
            ActivityScenario.launch(androidx.activity.ComponentActivity::class.java).use { sc ->
                sc.onActivity { it.setContent { MarxTheme(lang, table) { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() } } } }
                look(name)
            }
        show("book_bar") { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            BookBar("b:1,3", true, AppVm.BookUi(), null, {}, {}, 1.25f, {}, 15, {}, {}, {}, {}) } }
        show("book_bar_failed") { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            BookBar(null, false, AppVm.BookUi(failed = true), null, {}, {}, onStop = {}) } }
        show("dlg_whats_new") { WhatsNewDialog(RELEASES.first()) {} }
        Orden.entries.chunked(2).forEachIndexed { i, o -> show("dlg_badge_$i") { NewOrdenDialog(o) {} } }
        show("dlg_hooked_unlock") { HookedUnlockDialog({}) {} }
        val m = BookManifest(v = 1, lang = "en", persona = "omm-en-d", label = "omm-en-d",
            chapters = listOf(BookChapter(1, "1", "Commodities", "01.zip", bytes = 312L shl 20)), bytes = 312L shl 20)
        show("dlg_book_ask") { BookAskDialog(m, {}) {} }
        show("dlg_book_mobile") { BookMobileDialog(312, {}) {} }
        show("dlg_book_wish") { BookWishDialog(lang) {} }
        show("dlg_voice_ask") { VoiceAskDialog(PackInfo(lang = "en", label = "omm-en-d", bytes = 28L shl 20), {}) {} }
        show("dlg_time") { TimeWheelDialog(8, 30, {}) { _, _ -> } }
        show("dlg_share_app") { ShareAppPanel("Marx") {} }
        val chain = List(14) { if (it == 5) Cell.REST else if (it == 9) Cell.STRIKE else Cell.DONE }
        show("moment_shift") { StempeluhrPane(stampCard(5), 1, 12, 2, "Marx", "Marx", more = false, hooked = false) {} }
        show("moment_milestone") { MilestoneScreen(14, 2, best = true, chain = chain, strikeEarned = true, hooked = false) {} }
        show("moment_rank") { PromotionScreen(2, 28, milestone = 30, hooked = false) {} }
    }

    @Test fun everyScreen() {
        val app = ApplicationProvider.getApplicationContext<MarxApp>()
        kotlinx.coroutines.runBlocking { uiApp().prefs.setQuoteDay("-") }   // Amen btn on screen ➡ its translation is ckd evy run (was: only on CI, #840)
        try {
            for (l in setOf(Lang.EN, param).filter { it != Lang.EN || english.isEmpty() }) {
                lang = l; table = app.content.tr(l)
                app(); parts()
            }
        } finally {
            kotlinx.coroutines.runBlocking { app.prefs.setLang(Lang.EN); app.prefs.setTestMode(false) }
        }
        out.mkdirs(); File(out, "report_${param.name}.txt").writeText(found.joinToString("") { "$it\n" })
        assertTrue("🌐 ${found.size} findings (fix th translation: data/i18n/hand_ui.json · o th layout):\n" + found.joinToString("\n"), found.isEmpty())
    }

    companion object {
        /** 1 tst per lang = a fresh app each: 13 whole books i 1 app = more than th fork's 512 MB */
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}") fun langs() = Lang.menu.map { arrayOf(it) }
        private val english = HashMap<String, MutableSet<String>>()      // screen ➡ wh th English walk showed there
        private val NATIVE = Lang.entries.map { it.native }          // th language names i Settings r alw i their own script
        /** right i evy language as it is */
        private val SAME = Regex("^(Oh My Marx.*|.?Marx.?|Rosa|Hooked|Bluesky|Fediverse|Mail|Reddit|Telegram|WhatsApp|🧪 bg update .*)$")
        private val SAME_DE = Regex("^(Pause|Code|Feedback|Name|Emoji|📱 Widget|LEVEL \\d+( ▲)?|⚡ 1 · Trigger|💼 4 · Investment)$")
    }
}
