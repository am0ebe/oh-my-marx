package de.strix.marxversion

import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.test.core.app.ActivityScenario
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import de.strix.marxversion.data.BookChapter
import de.strix.marxversion.data.BookManifest
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.Matrix
import de.strix.marxversion.data.PackInfo
import de.strix.marxversion.data.Plan
import de.strix.marxversion.logic.Cell
import de.strix.marxversion.logic.Orden
import de.strix.marxversion.logic.stampCard
import de.strix.marxversion.ui.AppVm
import de.strix.marxversion.ui.BookAskDialog
import de.strix.marxversion.ui.BookBar
import de.strix.marxversion.ui.BookMobileDialog
import de.strix.marxversion.ui.BookWishDialog
import de.strix.marxversion.ui.CommentsPanel
import de.strix.marxversion.ui.HookedUnlockDialog
import de.strix.marxversion.ui.MarxTheme
import de.strix.marxversion.ui.MilestoneScreen
import de.strix.marxversion.ui.NewOrdenDialog
import de.strix.marxversion.ui.PlanUnlockedDialog
import de.strix.marxversion.ui.PromotionScreen
import de.strix.marxversion.ui.RELEASES
import de.strix.marxversion.ui.ShareAppPanel
import de.strix.marxversion.ui.StammtischChat
import de.strix.marxversion.ui.StempeluhrPane
import de.strix.marxversion.ui.TimeWheelDialog
import de.strix.marxversion.ui.VoiceAskDialog
import de.strix.marxversion.ui.WhatsNewDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * ♿ #693 a11y audit = th real app walked screen by screen (Robolectric, real Compose, real pixels), evy screen checked:
 *   name      evy thing u can tap says sth 2 TalkBack (txt o contentDescription)
 *   target    evy thing u can tap is ≥ 48 × 48 dp 2 th finger (touch bounds, incl. th invisible padding)
 *   contrast  evy txt vs th pixels behind it: ≥ 4.5 : 1 · big txt (≥ 18 sp · ≥ 14 sp bold) ≥ 3 : 1 (WCAG AA) · measured, not fr tokens
 *   clip      font scale 200 %: no txt cut off (clip) o shortened ("…")
 *   heading   evy screen hs ≥ 1 heading (TalkBack jumps by headings)
 * ratchet: findings not i src/test/resources/a11y_baseline.txt ➡ ❌ · a fixed one still listed = printed 🧹 (no fail: th
 *   screens depend on app state) · report + 200 % PNGs ➡ app/build/a11y/ (eyeball: parent-clipped txt is only visible there)
 * not covered here: TalkBack's real speech + focus order (needs a fon) · dialogs th need a server (Kreis detail · comments)
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class A11yAuditTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)

    private data class F(val kind: String, val label: String, val detail: String, val screen: String) {
        val key get() = "$kind | $label"
    }
    private val found = mutableListOf<F>()
    private val out = File(System.getProperty("shotsDir")?.let { File(it).parentFile } ?: File("build"), "a11y")
    private var big = false          // th 200 % pass
    private var shotNr = 0

    // ── walking ──
    private fun pump() { repeat(3) { shadowOf(Looper.getMainLooper()).idle() }; rule.mainClock.advanceTimeBy(1500); rule.waitForIdle() }
    private fun has(t: String, exact: Boolean = false) = rule.onAllNodesWithText(t, substring = !exact).fetchSemanticsNodes().isNotEmpty()
    private fun scroll() {
        val r = rule.onAllNodes(isRoot()).fetchSemanticsNodes().withIndex().maxBy { it.value.size.height }.index   // th activity, not a popup
        rule.onAllNodes(isRoot())[r].performTouchInput { swipeUp(startY = height * 0.75f, endY = height * 0.25f) }; pump()
    }
    /** not composed yet (lazy list · 200 % pushes it down) ➡ scroll 2 it */
    private fun tap(text: String, exact: Boolean = false) {
        repeat(8) { if (!has(text, exact)) scroll() }
        rule.waitUntil(15_000) { has(text, exact) }
        rule.onAllNodesWithText(text, substring = !exact).onFirst().performClick(); pump()
    }
    private fun tapDesc(d: String) {
        rule.waitUntil(15_000) { rule.onAllNodesWithContentDescription(d, substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithContentDescription(d, substring = true).onFirst().performClick(); pump()
    }

    /** 📖 page 2 = a recto page: its running head is th chapter title i caps (page 1 shows "CAPITAL") · CI run 1676 saw
     *  that head only bcs th pager hd pre-composed page 2, th dev box hdn't ➡ walk there, so evy run audits th same pages */
    private fun turnPage() {
        val head = "COMMODITIES"
        repeat(3) {
            if (has(head)) return
            val r = rule.onAllNodes(isRoot()).fetchSemanticsNodes().withIndex().maxBy { it.value.size.height }.index
            rule.onAllNodes(isRoot())[r].performTouchInput { click(Offset(width - 60f, centerY)) }; pump()
            if (runCatching { rule.waitUntil(3_000) { has(head) } }.isSuccess) return
        }
        throw AssertionError("📖 3 right-taps, no page 2 (running head \"$head\" missing) ➡ th audit can't see th recto page")
    }

    // ── th checks ──
    private fun label(n: SemanticsNode): String {
        val c = n.config
        val t = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ").orEmpty().ifBlank {
            c.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty() }
            .ifBlank { c.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty() }
        return t.replace(Regex("\\s+"), " ").replace(Regex("\\d+"), "#").trim().take(48)
    }
    private fun all(n: SemanticsNode, into: MutableList<SemanticsNode> = mutableListOf()): List<SemanticsNode> {
        into += n; n.children.forEach { all(it, into) }; return into
    }
    private fun tappable(n: SemanticsNode) = n.config.contains(SemanticsActions.OnClick) ||
        n.config.contains(SemanticsProperties.ToggleableState) || n.config.contains(SemanticsProperties.Selected)

    private fun lum(c: Int): Double {
        fun ch(v: Int) = (v / 255.0).let { if (it <= 0.03928) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * ch(c shr 16 and 255) + 0.7152 * ch(c shr 8 and 255) + 0.0722 * ch(c and 255)
    }
    private fun ratio(a: Int, b: Int) = (max(lum(a), lum(b)) + 0.05) / (min(lum(a), lum(b)) + 0.05)

    /** th txt's box i th rendered screen: background = th most common colour · txt = th colour furthest fr it th is really
     *  there (≥ 0.4 % o th box, so 1 stray anti-alias pixel doesn't count) ➡ their contrast (same idea as Accessibility Scanner) */
    private fun contrastIn(bmp: Bitmap, r: Rect): Pair<Double, String>? {
        val l = r.left.toInt().coerceIn(0, bmp.width); val t = r.top.toInt().coerceIn(0, bmp.height)
        val w = min(r.width.toInt(), bmp.width - l); val h = min(r.height.toInt(), bmp.height - t)
        if (w < 6 || h < 6) return null
        val px = IntArray(w * h); bmp.getPixels(px, 0, w, l, t, w, h)
        val hist = HashMap<Int, Int>()
        for (p in px) { val q = p and 0xF8F8F8; hist[q] = (hist[q] ?: 0) + 1 }   // 5 bits / channel
        val bg = hist.maxBy { it.value }.key
        val need = max(4, px.size / 250)
        val fg = hist.filter { it.value >= need && it.key != bg }.maxByOrNull { ratio(it.key, bg) }?.key ?: return null
        return ratio(fg, bg) to "txt #%06X on #%06X".format(fg, bg)
    }

    private fun shotOf(n: SemanticsNode): Bitmap? {
        val v = (n.root as? androidx.compose.ui.platform.ViewRootForTest)?.view ?: return null
        if (v.width == 0 || v.height == 0) return null
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(b))
        return b
    }

    /** `heading` = false: a piece o a screen (th 🎧 bar · a chat th sits under th app's titled top bar), not a screen */
    private fun audit(screen: String, heading: Boolean = true) {
        pump()
        val min48 = with(rule.density) { 47.5.dp.toPx() }
        fun add(kind: String, n: SemanticsNode, detail: String) { found += F(if (big) "$kind@200%" else kind, label(n).ifBlank { "(no name)" }, detail, screen) }
        fun dp(px: Float) = with(rule.density) { px.toDp().value.toInt() }

        // merged tree = wh TalkBack focuses
        val roots = rule.onAllNodes(isRoot()).fetchSemanticsNodes()
        var headings = 0
        roots.forEach { root ->
            val nodes = all(root)
            headings += nodes.count { it.config.contains(SemanticsProperties.Heading) }
            // a link inside a txt = a marker node wo a name: TalkBack gets links fr th txt's spans, not fr this node ➡ not a target
            val taps = nodes.filter { n -> tappable(n) && !n.config.contains(SemanticsProperties.Disabled) &&
                n.config.none { it.key.name == "LinkTestMarker" } && n.boundsInRoot.let { it.width > 1f && it.height > 1f } }
            // Compose widens evy hit area 2 48 dp, so "box < 48" alone flags Material's own 40 dp icon btn · wh counts = is th
            // room really there: th 48 dp box o a small target must not run into th nxt target's (else both get less than 48)
            fun room(n: SemanticsNode): Rect = n.boundsInRoot.let { b ->
                val dx = max(0f, (min48 - b.width) / 2); val dy = max(0f, (min48 - b.height) / 2)
                Rect(b.left - dx, b.top - dy, b.right + dx, b.bottom + dy) }
            fun inside(a: Rect, b: Rect) = a.left >= b.left - 1 && a.top >= b.top - 1 && a.right <= b.right + 1 && a.bottom <= b.bottom + 1
            taps.forEach { n ->
                val shown = n.boundsInRoot
                if (!big && label(n).isBlank()) found += F("name", "(no name) at ${dp(shown.left)},${dp(shown.top)} · ${dp(shown.width)} × ${dp(shown.height)} dp", "tappable, says nothing", screen)
                // partly scrolled under a bar = clipped bounds, not a small target ➡ only judge wh is fully there
                //   same 4 th neighbour (#761 flake: a DEV line fr th live server shifts ⚙️ ➡ a row half under th head "ran into" Back)
                fun whole(x: SemanticsNode) = x.boundsInRoot.let { it.width >= x.size.width - 2 && it.height >= x.size.height - 2 }
                if (big || !whole(n) || (shown.width >= min48 && shown.height >= min48)) return@forEach
                val mine = room(n)
                val hit = taps.firstOrNull { o -> o !== n && whole(o) && !inside(shown, o.boundsInRoot) && !inside(o.boundsInRoot, shown) &&
                    room(o).let { r -> min(mine.right, r.right) - max(mine.left, r.left) > 2f && min(mine.bottom, r.bottom) - max(mine.top, r.top) > 2f } }
                if (hit != null) add("target", n, "${dp(shown.width)} × ${dp(shown.height)} dp · its 48 dp box runs into “${label(hit)}”")
            }
        }
        if (!big && heading && headings == 0) found += F("heading", screen, "no heading on th screen", screen)

        // unmerged tree = evy txt node, w its real layout
        val uroots = rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
        uroots.forEach { root ->
            val bmp = if (big) null else shotOf(root)
            fun walk(n: SemanticsNode, off: Boolean) {
                val disabled = off || n.config.contains(SemanticsProperties.Disabled)
                val txt = n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()
                val box = n.boundsInRoot
                if (txt.isNotBlank() && box.width > 1f && box.height > 1f) {
                    val res = mutableListOf<TextLayoutResult>()
                    n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(res)
                    val tl = res.firstOrNull()
                    if (big && tl != null) {
                        val dots = (0 until tl.lineCount).any { tl.isLineEllipsized(it) }
                        // hasVisualOverflow alone = true 4 nearly evy txt at 200 % (a px o line-height rounding) ➡ count only a real cut:
                        //   ≥ ¼ line o height missing · o wider than its box
                        val line = if (tl.lineCount > 0) tl.getLineBottom(0) - tl.getLineTop(0) else 0f
                        val cutH = tl.multiParagraph.height - tl.size.height
                        val cutW = tl.multiParagraph.width - tl.size.width
                        val lostLines = tl.multiParagraph.didExceedMaxLines && tl.layoutInput.overflow != TextOverflow.Ellipsis
                        if (!dots && (cutH > line / 4 || (!tl.layoutInput.softWrap && cutW > line / 4) || lostLines))
                            add("clip", n, "txt cut off (%.0f px o height · max %s lines)".format(cutH, tl.layoutInput.maxLines.let { if (it == Int.MAX_VALUE) "∞" else "$it" }))
                        else if (dots) add("dots", n, "shortened w … (max ${tl.layoutInput.maxLines} lines)")
                    }
                    if (!big && bmp != null && !disabled && txt.any { it.isLetterOrDigit() }) {
                        val whole = box.width >= n.size.width - 2 && box.height >= n.size.height - 2
                        val st = tl?.layoutInput?.style
                        val sp = st?.fontSize?.takeIf { it.isSpecified }?.value ?: 14f
                        val bold = (st?.fontWeight ?: FontWeight.Normal) >= FontWeight.Bold
                        val need = if (sp >= 18f || (sp >= 14f && bold)) 3.0 else 4.5
                        if (whole) contrastIn(bmp, box)?.let { (r, how) -> if (r < need) add("contrast", n, "%.1f : 1 < %.1f (%s · %.0f sp%s)".format(r, need, how, sp, if (bold) " bold" else "")) }
                    }
                }
                n.children.forEach { walk(it, disabled) }
            }
            walk(root, false)
            if (big) shotOf(root)?.let { b -> out.mkdirs(); File(out, "200_%02d_%s.png".format(++shotNr, screen)).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            bmp?.recycle()
        }
    }

    /** wh TalkBack says on Today — th things th audit's "has a name" can't judge (a name ≠ th right name) · PLAIN_DAY = a Tuesday */
    private fun spoken() {
        fun said(d: String) = rule.onAllNodesWithContentDescription(d).fetchSemanticsNodes()
        // week row: day + state, not "M, T, W…" (th letter alone = which T?)
        assertEquals("today's disc", 1, said("Tuesday, today, still open").size)
        assertEquals("a past day wo a read", 1, said("Monday, not read").size)
        assertEquals("a day still 2 come = just its name", 1, said("Friday").size)
        // top bar: th Marx head is a btn w a name · th app name = th screen's heading
        val head = said("Today").filter { it.config.contains(SemanticsActions.OnClick) }
        assertEquals("Marx head = 1 named btn", 1, head.size)
        assertEquals(androidx.compose.ui.semantics.Role.Button, head[0].config.getOrNull(SemanticsProperties.Role))
        assertTrue("app name = heading", rule.onAllNodesWithText("Oh My Marx", substring = true).fetchSemanticsNodes()
            .any { it.config.contains(SemanticsProperties.Heading) })
    }

    /** 🔍 #710 leftover: th book search's 3 states (hits · "Showing results for …" · nothing) were not i th walk
     *  · th search runs on a worker thread ➡ wait i real time · ends w th field empty = th chapter list again */
    private fun searchStates() {
        fun type(t: String) { rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextReplacement(t); pump() }
        fun waitFor(t: String) = rule.waitUntil(20_000) { pump(); has(t) }
        type("immense accumulation"); waitFor("Passages found: "); audit("search_hits")
        type("labuor power"); waitFor("Showing results for"); audit("search_typo")
        type("xyzzyqwert"); waitFor("Nothing found"); audit("search_none")
        rule.onNodeWithTag("bookSearchClear").performClick(); pump()
        rule.waitUntil(15_000) { pump(); has("Prefaces") }
    }

    /** th same walk as ShotsTest.screens · read-only (no Amen, no note) so it leaves no state 4 oth tsts */
    private fun walk(sc: ActivityScenario<MainActivity>) {
        fun back() { sc.onActivity { it.onBackPressedDispatcher.onBackPressed() }; pump() }
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }
        rule.waitUntil(30_000) { has("Today") }
        if (!big) spoken()
        audit("today"); scroll(); audit("today_2"); scroll(); audit("today_3")
        tap("Plans", true); audit("plans"); scroll(); audit("plans_2")
        tap("Luddites & AI"); audit("plan_detail"); back()
        tap("Read", true); audit("read")
        searchStates()
        tap("p. 49"); audit("chapter")
        rule.onAllNodesWithText("wealth of those societies", substring = true).onFirst().performTouchInput { doubleClick() }; pump()
        audit("verse_menu")
        rule.onAllNodesWithText("wealth of those societies", substring = true).onFirst().performTouchInput { doubleClick() }; pump()
        tapDesc("Endless scroll"); audit("chapter_scroll"); tapDesc("Read as a book")
        turnPage(); audit("chapter_p2")
        back()
        tap("Circle", true); audit("kreis")
        tap("My Capital", true); audit("mine"); scroll(); audit("mine_2"); scroll(); audit("mine_3")
        tapDesc("Settings"); audit("settings"); scroll(); audit("settings_2"); scroll(); audit("settings_3"); scroll(); audit("settings_4")
        back()
        tap("Today", true)
        tapDesc("Language"); audit("lang_menu")
        tap("✓ English")   // pick th lang alr set = th menu closes (a back press doesn't reach a popup here)
        walkVm(sc, ::back)
    }

    /** #710 th screens th walk above can't reach by tapping (they need a server o a mode): th real app, state set on its
     *  own ViewModel · evy change undone at th end (prefs outlive a tst method) */
    private fun walkVm(sc: ActivityScenario<MainActivity>, back: () -> Unit) {
        lateinit var vm: de.strix.marxversion.ui.AppVm
        sc.onActivity { vm = androidx.lifecycle.ViewModelProvider(it)[de.strix.marxversion.ui.AppVm::class.java] }
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<MarxApp>()
        val room = "!a11y:tst"; val now = System.currentTimeMillis()
        try {
            // 👥 a circle w a chat (no account ➡ loadKreis = no-op, th lists below stay)
            kotlinx.coroutines.runBlocking { app.prefs.addKreis(de.strix.marxversion.data.Kreis(room, "K7M2Q9", "Reading circle Rosa")) }
            vm.kreisMembers.value = mapOf(room to mapOf("@clara-ab12:scagent.de" to "Clara", "@rosa-cd34:scagent.de" to "Rosa"))
            vm.kreisTimeline.value = mapOf(room to listOf(
                Matrix.Event("\$1", "m.room.message", "@clara-ab12:scagent.de", "Clara", "Who reads chapter one with me tonight?", now - 120_000, null),
                Matrix.Event("\$2", "m.room.message", "@rosa-cd34:scagent.de", "Rosa", "Me. The fetish part is the best bit of the whole book, bring coffee.", now - 60_000, null),
                Matrix.Event("\$3", Matrix.AMEN, "@clara-ab12:scagent.de", "Clara", "", now - 30_000, de.strix.marxversion.logic.today())))
            tap("Circle", true); tap("Reading circle Rosa"); audit("kreis_chat")
            tap("Leave circle"); audit("kreis_leave"); tap("Stay", true)
            back()
            // 🎧 bar while a chapter loads (th playing bar = parts(), it needs a player)
            tap("Today", true)
            vm.bookWant.value = "1" to null; pump(); audit("book_bar_wait"); vm.bookWant.value = null
            // 🆕 update dialog ("u hv th newest" = no server i tsts)
            vm.showUpdate.value = true; pump(); audit("update_dialog"); vm.showUpdate.value = false; pump()
            // 🪝 Hooked screen (🧪 test mode shows its door i th top bar)
            vm.setTestMode(true); pump()
            tapDesc("Hooked mode"); audit("hooked"); scroll(); audit("hooked_2"); scroll(); audit("hooked_3")
            back()
        } finally {
            kotlinx.coroutines.runBlocking { app.prefs.dropKreis(room); app.prefs.setTestMode(false) }
            vm.kreisMembers.value = emptyMap(); vm.kreisTimeline.value = emptyMap(); vm.bookWant.value = null; vm.showUpdate.value = false
            pump()
        }
    }

    /** #710 dialogs + moments + chat pieces th need a server o a reward 2 show up i th app ➡ mounted alone, i th app's theme */
    private fun parts() {
        fun show(name: String, heading: Boolean = true, then: () -> Unit = {}, content: @Composable () -> Unit) {
            ActivityScenario.launch(androidx.activity.ComponentActivity::class.java).use { sc ->
                // th app's page colour behind it (a bare window = black ➡ evy contrast wd be measured vs black)
                sc.onActivity { it.setContent { MarxTheme(Lang.EN, null) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() } } } }
                pump(); audit(name, heading); then()
            }
        }
        val now = System.currentTimeMillis()
        val chat = listOf(
            Matrix.Event("e1", "m.room.message", "@clara-ab12:scagent.de", "Clara", "Anyone else stuck on the value form?", now - 60_000, null),
            Matrix.Event("e2", "m.room.message", "@me", "Rosa", "Read it twice, then it clicks.", now - 30_000, null))
        // 🎧 th bar while it plays (speed + sleep timer set) · tap 🌙 ➡ th float above it
        show("book_bar", heading = false, then = { rule.onNodeWithTag("bookSleep").performClick(); rule.mainClock.advanceTimeBy(300); rule.waitForIdle(); audit("book_bar_float", false) }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                BookBar("b:1,3", true, AppVm.BookUi(), null, {}, {}, 1.25f, {}, 15, {}, {}, {}, {}) } }
        show("book_bar_failed", heading = false) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            BookBar(null, false, AppVm.BookUi(failed = true), null, {}, {}, onStop = {}) } }
        // 🍺 Stammtisch + hold a stranger's msg ➡ report / hide dialog
        show("stammtisch", heading = false, then = {
            rule.onNodeWithText("Anyone else stuck on the value form?").performTouchInput { longClick() }; pump(); audit("stammtisch_report") }) {
            StammtischChat(chat, me = "@me", writer = "Rosa", draft = "", onDraft = {}, canSend = true, busy = false, failed = true,
                closed = false, onSend = {}, onDelete = {}, onReport = { _, d -> d(true) }, onRefresh = {}, onBlock = { _, d -> d(true) }) }
        show("stammtisch_closed", heading = false) {
            StammtischChat(emptyList(), me = null, writer = "Rosa", draft = "", onDraft = {}, canSend = false, busy = false, failed = false,
                closed = true, onSend = {}, onDelete = {}, onReport = { _, d -> d(false) }, onRefresh = {}) }
        // 💬 Lesesaal (comments on a book page)
        val notes = listOf(Matrix.Comment("c1", "@clara-ab12:scagent.de", "Clara", "So the coat is worth two shirts. Why not three?", now - 60_000, 49),
            Matrix.Comment("c2", "@me", "Rosa", "Because of the labour time in it, see the next page.", now - 30_000, 49))
        show("comments", then = {
            rule.onNodeWithText("So the coat is worth two shirts. Why not three?").performTouchInput { longClick() }; pump(); audit("comments_report") }) {
            CommentsPanel(49, notes, me = "@me", writer = "Rosa", draft = "", onDraft = {}, canSend = true, busy = false, failed = true,
                onSend = {}, onDelete = {}, onClose = {}, onOlder = {}, onReport = { _, d -> d(true) }, onBlock = { _, d -> d(true) }) }
        // dialogs
        show("dlg_whats_new") { WhatsNewDialog(RELEASES.first()) {} }
        show("dlg_new_badge") { NewOrdenDialog(Orden.entries.take(2)) {} }
        show("dlg_hooked_unlock") { HookedUnlockDialog({}) {} }
        show("dlg_plan_unlocked") { PlanUnlockedDialog(listOf(Plan("x", "🤖", "Maschinenstürmer & KI", "Luddites & AI",
            "Sieben Tage über Maschinen, die Menschen ersetzen.", "Seven days on machines that replace people.", emptyList())), {}) {} }
        val manifest = BookManifest(v = 1, lang = "en", persona = "omm-en-d", label = "AI voice · omm-en-d",
            chapters = listOf(BookChapter(1, "1", "Commodities", "01.zip", bytes = 312L shl 20)), bytes = 312L shl 20)
        show("dlg_book_ask") { BookAskDialog(manifest, {}) {} }
        show("dlg_book_mobile") { BookMobileDialog(312, {}) {} }
        show("dlg_book_wish") { BookWishDialog(Lang.FR) {} }
        show("dlg_voice_ask") { VoiceAskDialog(PackInfo(lang = "en", label = "AI voice · omm-en-d", bytes = 28L shl 20), {}) {} }
        show("dlg_time") { TimeWheelDialog(8, 30, {}) { _, _ -> } }
        show("dlg_share_app") { ShareAppPanel("Read Marx with me") {} }
        // 🏆 moments
        val chain = List(14) { if (it == 5) Cell.REST else if (it == 9) Cell.STRIKE else Cell.DONE }
        show("moment_shift") { StempeluhrPane(stampCard(5), 1, 12, 2, "Quota met — no overseer.", "Why does money breed young?", more = false, hooked = false) {} }
        show("moment_milestone") { MilestoneScreen(14, 2, best = true, chain = chain, strikeEarned = true, hooked = false) {} }
        show("moment_rank") { PromotionScreen(2, 28, milestone = 30, hooked = false) {} }
    }

    private fun run(scale: Float) {
        big = scale > 1f
        RuntimeEnvironment.setFontScale(scale)
        ActivityScenario.launch(MainActivity::class.java).use { walk(it) }
        parts()
    }

    @Test fun everyScreen() {
        run(1f)
        run(2f)
        RuntimeEnvironment.setFontScale(1f)
        val baseline = File("src/test/resources/a11y_baseline.txt").takeIf { it.exists() }?.readLines().orEmpty()
            .map { it.substringBefore("  #").trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toSet()
        val byKey = found.groupBy { it.key }.toSortedMap()
        val report = byKey.entries.joinToString("\n") { (k, l) ->
            "${if (k in baseline) "  " else "🆕"} $k  ➡ ${l.first().detail}  [${l.map { it.screen }.distinct().joinToString(" ")}]" }
        out.mkdirs(); File(out, "report.txt").writeText(report + "\n")
        println("♿ a11y audit: ${byKey.size} findings (${byKey.keys.count { it !in baseline }} new)\n$report")
        val gone = baseline - byKey.keys
        if (gone.isNotEmpty()) println("🧹 i th baseline, not found this run (fixed? ➡ drop th line):\n" + gone.joinToString("\n") { "  $it" })
        val new = byKey.keys - baseline
        assertTrue("♿ new a11y findings (fix, o add th line 2 src/test/resources/a11y_baseline.txt w a `  # why`):\n" +
            new.joinToString("\n") { k -> "$k  ➡ ${byKey[k]!!.first().detail}  [${byKey[k]!!.map { it.screen }.distinct().joinToString(" ")}]" }, new.isEmpty())
    }
}
