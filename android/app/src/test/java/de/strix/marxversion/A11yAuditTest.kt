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
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.test.core.app.ActivityScenario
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

    private fun audit(screen: String) {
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
                val whole = shown.width >= n.size.width - 2 && shown.height >= n.size.height - 2
                if (big || !whole || (shown.width >= min48 && shown.height >= min48)) return@forEach
                val mine = room(n)
                val hit = taps.firstOrNull { o -> o !== n && !inside(shown, o.boundsInRoot) && !inside(o.boundsInRoot, shown) &&
                    room(o).let { r -> min(mine.right, r.right) - max(mine.left, r.left) > 2f && min(mine.bottom, r.bottom) - max(mine.top, r.top) > 2f } }
                if (hit != null) add("target", n, "${dp(shown.width)} × ${dp(shown.height)} dp · its 48 dp box runs into “${label(hit)}”")
            }
        }
        if (!big && headings == 0) found += F("heading", screen, "no heading on th screen", screen)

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
    }

    private fun run(scale: Float) {
        big = scale > 1f
        RuntimeEnvironment.setFontScale(scale)
        ActivityScenario.launch(MainActivity::class.java).use { walk(it) }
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
