package de.strix.marxversion

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.doubleClick
import androidx.activity.compose.setContent
import de.strix.marxversion.ui.AppVm
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import de.strix.marxversion.playback.BookPlayer
import de.strix.marxversion.ui.BookAskDialog
import de.strix.marxversion.ui.BookWishDialog
import de.strix.marxversion.data.AudioBook
import de.strix.marxversion.ui.BookBar
import de.strix.marxversion.ui.speedLabel
import de.strix.marxversion.ui.BookMobileDialog
import de.strix.marxversion.ui.BookTap
import de.strix.marxversion.ui.MarxTheme
import de.strix.marxversion.ui.bookTap
import de.strix.marxversion.ui.planTap
import de.strix.marxversion.data.Lang
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * 🎧 D-097 plain player, reader side (real app, Robolectric): no manifest = no 🎧 · DE ➡ 1st 🎧 asks (MB fr th manifest),
 * "Später" loads nothing · non-DE ➡ wish dialog (mail) · playback itself = MediaSessionService ➡ fon tst (🦠🧪)
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class BookUiTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>(effectRule)
    /** 🐛 th VM's app, not th activity's: AndroidViewModelFactory keeps th 1st tst's Application static ➡ i a class run
     *  th VM reads ANOTHER filesDir than `rule.activity.application` (2nd reader tst saw no manifest) · 1 app on a fon */
    private val app get() = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java].getApplication<MarxApp>()
    /** 1 dir per book lang (#568: EN UI ➡ book/en · DE ➡ book/de) */
    private fun dir(l: String = "en") = File(app.filesDir, "book/$l")

    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun tap(t: String, exact: Boolean = false) {
        rule.waitUntil(30_000) { rule.onAllNodesWithText(t, substring = !exact).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(t, substring = !exact).onFirst().performClick()
    }
    private fun chip() = rule.onAllNodesWithTag("bookChip").fetchSemanticsNodes().isNotEmpty()
    private fun settle() { rule.mainClock.advanceTimeBy(1500); rule.waitForIdle() }

    /** a cached manifest (as if fetched) · `tried` = now ➡ no network GET i th tst */
    private fun manifest(l: String = "en") {
        val dir = dir(l).apply { mkdirs() }
        File(dir, "manifest.json").writeText("""{"v":1,"lang":"$l","persona":"scholar-lite","label":"KI-Stimme · scholar-lite","kbps":12,
            "base":"https://scagent.de/oh-my-marx/voice/book/$l/","bytes":138000000,"sec":88900,"chapters":[
            {"n":7,"kap":"1","title":"Die Ware","file":"07_1.zip","bytes":9100000,"sha256":"${"a".repeat(64)}","items":142,"sec":5844}]}""")
        File(dir, "manifest.tried").apply { writeText(""); setLastModified(System.currentTimeMillis()) }
    }

    /** files only: `runBlocking { prefs.setX() }` i @After = known test-JVM hang (mem robolectric_state_leak · prob. CI 1335's 3 h) */
    @After fun reset() { AudioBook.LANGS.forEach { dir(it).deleteRecursively() } }
    /** 🐛 CI 1331: a leftover dir fr an earlier tst (shared VM app) o a LIVE fetch (th book is online since @1203) showed th chip
     *  ➡ evy tst starts empty + "just tried" ➡ 0 network GETs i this class */
    @org.junit.Before fun clean() {
        AudioBook.LANGS.forEach { l -> val dir = dir(l); dir.deleteRecursively(); dir.mkdirs()
            File(dir, "manifest.tried").apply { writeText(""); setLastModified(System.currentTimeMillis()) } }
    }

    @Test fun noManifest_noChip() {
        tap("Read", true); tap("p. 49"); settle()
        rule.waitUntil(10_000) { has("wealth of those societies") }
        assertFalse("no book online ➡ reader looks as b4", chip())
    }

    /** a lang flip mid-tst = Robolectric race (prefs DE, screen still EN) ➡ th tap rule = pure fn, th DE dialog = own composition */
    @Test fun tapRule() {
        val none = AppVm.BookUi()
        assertEquals(BookTap.WISH, bookTap(Lang.FR, "1", none.copy(loaded = setOf("1"))))
        assertEquals(BookTap.ASK, bookTap(Lang.DE, "1", none))
        assertEquals("#568 EN = own book", BookTap.ASK, bookTap(Lang.EN, "1", none))
        assertEquals(BookTap.WAIT, bookTap(Lang.DE, "1", none.copy(loading = "V1")))
        assertEquals(BookTap.PLAY, bookTap(Lang.DE, "1", none.copy(loaded = setOf("1"), loading = "2")))
        // 🐛 #616 Leseplan 🎧: EN reader w th EN book loaded got th wish mail ("Ask for it in English")
        val all = none.copy(loaded = setOf("1", "2"))
        assertEquals(BookTap.PLAY, planTap(Lang.EN, listOf("1", "2"), all))
        assertEquals(BookTap.PLAY, planTap(Lang.DE, listOf("1", "2"), all))
        assertEquals(BookTap.WISH, planTap(Lang.FR, listOf("1"), all))
        assertEquals("1 chapter missing = ask", BookTap.ASK, planTap(Lang.EN, listOf("1", "3"), all))
        assertEquals(BookTap.WAIT, planTap(Lang.EN, listOf("3"), all.copy(loading = "3")))
        // #618 Leseplan = th 1 book player: its ¶ i THIS day ➡ tint + Stop · th book elsewhere / a title clip / idle ➡ not this plan's voice
        val day = listOf("1,3", "1,4")
        assertEquals("1,4", de.strix.marxversion.ui.planVoiced("b:1,4", day))
        assertNull(de.strix.marxversion.ui.planVoiced("b:7,2", day))
        assertNull(de.strix.marxversion.ui.planVoiced("b:1:t", day))
        assertNull(de.strix.marxversion.ui.planVoiced(null, day))
    }

    /** 🔗 #618 book link: parse (web + app scheme) · i a chat bubble = "📖 Capital 1,3 …" ➡ tap opens THAT ¶ · unknown id stays plain */
    @Test fun bookLink_inChat_opensThatVerse() {
        assertEquals("https://scagent.de/oh-my-marx/b/?v=13,105", de.strix.marxversion.ui.bookLink("13,105"))
        assertEquals(listOf("1,3", "V1,2", "25,34"), de.strix.marxversion.ui.bookLinks(
            "look https://scagent.de/oh-my-marx/b/?v=1,3 + ohmymarx://b/V1,2 · http://scagent.de/oh-my-marx/b?v=25,34"))
        assertEquals("no paths / junk", emptyList<String>(), de.strix.marxversion.ui.bookLinks("ohmymarx://b/../x https://evil.example/b/?v=1,3"))
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java]
        rule.waitUntil(30_000) { vm.loaded.value }
        var opened: String? = null
        val links = de.strix.marxversion.ui.VerseLinks(vm.content::verse) { opened = it.id }
        rule.activity.setContent { MarxTheme(Lang.EN, null) {
            androidx.compose.runtime.CompositionLocalProvider(de.strix.marxversion.ui.LocalVerseLinks provides links) {
                androidx.compose.foundation.layout.Column {
                    de.strix.marxversion.ui.ChatText("read this: " + de.strix.marxversion.ui.bookLink("1,3"))
                    de.strix.marxversion.ui.ChatText("bad: ohmymarx://b/99,9999")
                }
            } } }
        rule.waitUntil(10_000) { has("📖 Capital 1,3") }
        assertFalse("raw url hidden behind th ref", has("scagent.de/oh-my-marx/b/"))
        assert(has("ohmymarx://b/99,9999")) { "unknown ¶ = plain txt" }
        rule.onAllNodesWithText("📖 Capital 1,3", substring = true).onFirst().performClick(); settle()
        assertEquals("1,3", opened)
    }

    /** 🐛 #616 quote card 🔊 asked "load th AI voice?" w th whole book on th fon ➡ th card finds th book's ¶ clip, DE + EN, i th card's lang */
    @Test fun quoteCard_findsBookClip_deAndEn() {
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java]
        val v = vm.content.verse("1,1")!!
        fun put(l: String, raw: String) {
            val d = File(dir(l), v.kap).apply { mkdirs() }
            File(d, "aaaaaaaa00000002.opus").writeBytes(ByteArray(200) { 3 })
            File(d, "index.json").writeText("""{"v":1,"kap":"${v.kap}","created":"2026-12-11","order":["b:1,1"],"items":{
                "b:1,1":{"f":"aaaaaaaa00000002.opus","sec":9.0,"sha":"${de.strix.marxversion.data.VoicePacks.sha12(raw)}"}}}""")
        }
        try {
            assertNull("no book on th fon", vm.bookClip("1,1", Lang.EN))
            put("de", v.de); put("en", v.en); manifest("en")
            assertEquals("en", vm.bookClip("1,1", Lang.EN)?.first?.parentFile?.parentFile?.name)
            assertEquals("de", vm.bookClip("1,1", Lang.DE)?.first?.parentFile?.parentFile?.name)
            assertEquals("voice name fr th manifest label", "scholar-lite", vm.bookClip("1,1", Lang.EN)?.second)
            assertNull("no FR book", vm.bookClip("1,1", Lang.FR))
            assertNull("¶ not i th pack", vm.bookClip("1,2", Lang.EN))
        } finally { app.book(Lang.EN).delete(); app.book(Lang.DE).delete() }
    }

    @Test fun german_askDialog_sizeFromManifest_laterLoadsNothing() {
        manifest("de")
        val m = app.book(Lang.DE).manifest(System.currentTimeMillis())!!
        var later = 0; var load = 0
        rule.activity.setContent { MarxTheme(Lang.DE, null) { BookAskDialog(m, { load++ }) { later++ } } }
        rule.waitUntil(10_000) { has("Hörbuch laden?") }
        assert(has("Laden · 138 MB")) { "size = manifest bytes" }
        assert(has("Band 1 auf Deutsch, 25 Stunden")) { "pack lang i th UI lang (#568)" }
        tap("Später", true); settle()
        assertEquals(1 to 0, later to load)
        assertFalse("0 audio bytes on th fon", dir("de").walkTopDown().any { it.extension == "opus" })
    }

    /** 📶 🦠 #481: not on Wi-Fi ➡ "sure?" w MB · "nicht mehr fragen" ➡ onLoad(remember = true) · "Später" = nothing */
    @Test fun mobileData_asksAndCanRemember() {
        var got: Boolean? = null; var later = 0
        rule.activity.setContent { MarxTheme(Lang.DE, null) { BookMobileDialog(139, { got = it }) { later++ } } }
        rule.waitUntil(10_000) { has("Über mobile Daten?") }
        assert(has("139 MB"))
        rule.onAllNodesWithTag("bookMobileRemember").onFirst().performClick(); settle()
        tap("Ja, laden"); settle()
        assertEquals(true, got)
        assertEquals(0, later)
    }

    /** #568: EN reader = EN book (own manifest, book/en) ➡ ask dialog "in English", no wish */
    @Test fun english_ownBook_asks() {
        manifest("en")
        tap("Read", true); tap("p. 49"); settle()
        rule.waitUntil(10_000) { chip() }
        rule.onAllNodesWithTag("bookChip").onFirst().performClick(); settle()
        rule.waitUntil(10_000) { has("Load the audiobook") }
        assert(has("Volume 1 in English, 25 hours"))
        assertFalse("EN has its book, no wish", has("If enough people ask"))
    }

    /** a DE pack only (EN not online) ➡ EN reader sees no 🎧 (manifest = per lang) */
    @Test fun english_noChipWithGermanPackOnly() {
        manifest("de")
        tap("Read", true); tap("p. 49"); settle()
        rule.waitUntil(10_000) { has("wealth of those societies") }
        assertFalse(chip())
    }

    /** oth langs: no book ➡ wish dialog (mail) */
    @Test fun otherLanguage_wishInsteadOfDownload() {
        rule.activity.setContent { MarxTheme(Lang.FR, null) { BookWishDialog(Lang.FR) {} } }
        rule.waitUntil(10_000) { has("Français") }
        assertFalse("no download offer", has("Load the audiobook"))
    }

    /** ⏩ 🌙 UX r1 (#490): cycles wrap · unknown stored speed ➡ back 2 1× */
    @Test fun speedAndSleepCycles() {
        val sp = generateSequence(1f) { BookPlayer.nextSpeed(it) }.take(6).toList()
        assertEquals("#616 + 2× · #618 3× out (breaks th voice)", listOf(1f, 1.25f, 1.5f, 2f, 0.8f, 1f), sp)
        assertEquals("a stored 3× (DEV 1212.0352) ➡ back 2 1×", 1f, BookPlayer.nextSpeed(3f))
        // lock-screen ⏩ icon: evy speed i th cycle hs its own label PNG (no silent "1×" on 2× / 3×)
        assertEquals(BookPlayer.SPEEDS.size, BookPlayer.SPEEDS.map { de.strix.marxversion.playback.speedIcon(it) }.toSet().size)
        assertEquals(R.drawable.ic_speed_200, de.strix.marxversion.playback.speedIcon(2f))
        assertEquals("2×", speedLabel(2f, Lang.EN))
        assertEquals(listOf(15, 30, 60, BookPlayer.SLEEP_KAP, null), listOf(null, 15, 30, 60, BookPlayer.SLEEP_KAP).map { BookPlayer.nextSleep(it) })
        assertEquals("1,25×", speedLabel(1.25f, Lang.DE))
        assertEquals("1.5×", speedLabel(1.5f, Lang.EN))
        assertEquals("1×", speedLabel(1f, Lang.DE))
    }

    /** 🎧 tint (BOOK_TINT): th ¶ being read says so (TalkBack state) · off ➡ plain ¶ as b4 */
    @Test fun voicedParagraph_isMarked() {
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java]
        val v = vm.content.chapter("1").first()
        val on = androidx.compose.runtime.mutableStateOf(true)
        val m = androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription, "being read aloud")
        rule.activity.setContent { MarxTheme(Lang.EN, null) { de.strix.marxversion.ui.VerseView(vm, v, showRef = false, voiced = on.value) } }
        rule.waitUntil(10_000) { rule.onAllNodes(m).fetchSemanticsNodes().isNotEmpty() }
        on.value = false; settle()
        assertEquals(0, rule.onAllNodes(m).fetchSemanticsNodes().size)
    }

    /** 📸 4 🦠 (DEV blocked by CI): 3 ¶ (2nd = being read) + bar w 1,25× + 🌙 30 ➡ build/shots/book_tint_bar_de.png · `-Pshots` only */
    @Test fun shot_tintAndBar() {
        org.junit.Assume.assumeTrue(System.getProperty("shots") == "1")
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java]
        val vs = vm.content.chapter("1").drop(1).take(3)
        rule.activity.setContent { MarxTheme(Lang.DE, null) {
            androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.fillMaxSize().background(de.strix.marxversion.ui.ds.Ds.page)) {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.weight(1f).padding(horizontal = 20.dp, vertical = 16.dp)) {
                    vs.forEachIndexed { i, v -> de.strix.marxversion.ui.VerseView(vm, v, showRef = false, voiced = i == 1) }
                }
                BookBar("b:${vs[1].id}", true, AppVm.BookUi(), null, {}, {}, 1.25f, {}, 30, {}) {}
            }
        } }
        rule.waitUntil(10_000) { has("1,25×") }
        settle()
        val view = rule.activity.window.decorView
        val b = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(b)) }
        val d = File(System.getProperty("shotsDir") ?: "build/shots").apply { mkdirs() }
        File(d, "book_tint_bar_de.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** #610: AppVm wiring ➡ a chapter on th fon older than th manifest's `created` = todo 1 (feeds th ⚙️ Update btn below) */
    @Test fun refresh_countsRepackedChapterAsTodo() {
        app.book(Lang.EN).delete()   // th app's AudioBook outlives tsts ➡ its installed() cache too
        val dir = dir("en").apply { mkdirs() }
        File(dir, "manifest.tried").apply { writeText(""); setLastModified(System.currentTimeMillis()) }   // no live GET
        File(dir, "manifest.json").writeText("""{"v":1,"lang":"en","chapters":[{"n":7,"kap":"1","file":"07_1.zip",
            "bytes":9100000,"sha256":"${"a".repeat(64)}","created":"2026-12-11T06:05"}]}""")
        File(dir, "1").mkdirs(); File(dir, "1/index.json").writeText("""{"v":1,"kap":"1","created":"2026-12-11"}""")
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java]
        try {
            vm.refreshBook()
            rule.waitUntil(30_000) { rule.mainClock.advanceTimeBy(500); vm.book.value.manifest != null }
            assertEquals(setOf("1") to (1 to 9_100_000L), vm.book.value.let { it.loaded to (it.todo to it.todoBytes) })
        } finally { app.book(Lang.EN).delete(); vm.refreshBook() }   // cache would make "1" look loaded i later tsts
    }

    /** #596: all chapters on th fon but re-packed ➡ ⚙️ "Update · N MB" (was: no btn once all loaded) · header = pack lang (#568) */
    @Test fun mineRow_offersUpdateWhenRepacked() {
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java]
        val m = de.strix.marxversion.data.BookManifest(v = 1, lang = "en",
            chapters = listOf(de.strix.marxversion.data.BookChapter(kap = "1", bytes = 9_100_000)))
        val ui = androidx.compose.runtime.mutableStateOf(AppVm.BookUi(m, loaded = setOf("1"), bytes = 9_000_000, todo = 1, todoBytes = 9_100_000))
        rule.activity.setContent { MarxTheme(Lang.EN, null) { de.strix.marxversion.ui.BookRow(vm, ui.value) } }
        rule.waitUntil(10_000) { has("Audiobook (English)") }
        assert(has("Update · 10 MB")) { "re-pack ➡ update btn w its size" }
        assertFalse("all there ➡ not 'Load the rest'", has("Load the rest"))
        ui.value = ui.value.copy(todo = 0, todoBytes = 0); settle()
        assertFalse("up to date ➡ no btn", has("Update"))
        ui.value = ui.value.copy(manifest = m.copy(chapters = m.chapters + m.chapters[0].copy(kap = "2")), todo = 1); settle()
        assert(has("Load the rest")) { "1 missing ➡ 'Load the rest'" }
    }

    /** dflt bar = 1× + 🌙 off (plays as b4) · taps reach th VM callbacks · set values show */
    @Test fun bar_speedAndSleepButtons() {
        var speed = 1f; var sleep: Int? = null; var sp = 0; var sl = 0
        rule.activity.setContent { MarxTheme(Lang.DE, null) {
            BookBar("b:1,3", true, AppVm.BookUi(), null, {}, {}, speed, { sp++; speed = BookPlayer.nextSpeed(speed) },
                sleep, { sl++; sleep = BookPlayer.nextSleep(sleep) }) {}
        } }
        rule.waitUntil(10_000) { has("¶ 1,3") }
        assert(has("1×")) { "dflt speed shown" }
        assert(rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Schlaf-Timer")
            and androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription, "aus"))
            .fetchSemanticsNodes().size == 1) { "TalkBack: 🌙 = 'Schlaf-Timer, aus', not 'crescent moon'" }
        rule.onAllNodesWithTag("bookSpeed").onFirst().performClick(); settle()
        rule.onAllNodesWithTag("bookSleep").onFirst().performClick(); settle()
        assertEquals(1 to 1, sp to sl)
        assertEquals(1.25f to 15, speed to sleep)
    }

    /** 🦠 @1205: ⏮ = back 1 ¶ · 🌙 tap ➡ short float "stoppt in 15 Min", gone aftr ~2 s */
    @Test fun bar_backAndSleepFloat() {
        val sleep = androidx.compose.runtime.mutableStateOf<Int?>(null); var back = 0
        rule.activity.setContent { MarxTheme(Lang.DE, null) {
            BookBar("b:1,3", true, AppVm.BookUi(), null, {}, {}, 1f, {}, sleep.value, { sleep.value = BookPlayer.nextSleep(sleep.value) },
                onBack = { back++ }) {}
        } }
        rule.waitUntil(10_000) { has("¶ 1,3") }
        rule.onAllNodesWithTag("bookBack").onFirst().performClick(); settle()
        assertEquals(1, back)
        assertFalse("no float b4 a 🌙 tap", has("Schlaf-Timer:"))
        rule.mainClock.autoAdvance = false
        rule.onAllNodesWithTag("bookSleep").onFirst().performClick()
        rule.mainClock.advanceTimeBy(300)
        assert(has("stoppt in 15 Min")) { "🌙 says wh it's set 2" }
        rule.mainClock.advanceTimeBy(3000)
        assertFalse("float goes away", has("stoppt in 15 Min"))
        rule.mainClock.autoAdvance = true
        // 🌙 Kapitelende (🦠 @1205): 15 ➡ 30 ➡ 60 ➡ Kap.
        repeat(3) { rule.onAllNodesWithTag("bookSleep").onFirst().performClick(); settle() }
        assertEquals(BookPlayer.SLEEP_KAP, sleep.value)
        assert(has("🌙 Kap.")) { "bar shows th chapter-end mode" }
    }

    /** ♿ QA @1223: evy bar btn hs a spoken name (was: ▶ ⏭ ✕ = "black right-pointing triangle") · ▶ ⬄ ⏸ says its state */
    @Test fun bar_everyButtonHasASpokenName() {
        val playing = androidx.compose.runtime.mutableStateOf(true)
        rule.activity.setContent { MarxTheme(Lang.EN, null) { BookBar("b:1,3", playing.value, AppVm.BookUi(), null, {}, {}) {} } }
        rule.waitUntil(10_000) { has("¶ 1,3") }
        fun said(tag: String) = rule.onAllNodesWithTag(tag).onFirst().fetchSemanticsNode().config
            .getOrElse(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { emptyList() }.firstOrNull()
        assertEquals(listOf("Previous paragraph", "Pause", "Next paragraph", "Speed", "Sleep timer", "Stop"),
            listOf("bookBack", "bookToggle", "bookSkip", "bookSpeed", "bookSleep", "bookStop").map { said(it) })
        playing.value = false; settle()
        assertEquals("Play", said("bookToggle"))
    }

    /** 🎯 🦠 @1205: tap "🎧 ¶ 1,3" i th bar = jump 2 th part being read */
    @Test fun bar_whereTapJumps() {
        var where = 0
        rule.activity.setContent { MarxTheme(Lang.DE, null) {
            BookBar("b:1,3", true, AppVm.BookUi(), null, {}, {}, onWhere = { where++ }) {}
        } }
        rule.waitUntil(10_000) { has("¶ 1,3") }
        rule.onAllNodesWithTag("bookWhere").onFirst().performClick(); settle()
        assertEquals(1, where)
    }

    /** 🧵 #727: th nxt chapter's clips come back fr th IO thread later ➡ added only if th queue still ends w th chapter th asked */
    @Test fun nextChapterIsAddedOnlyIfTheQueueStillEndsThere() {
        assertTrue("still on chapter 1's tail", BookPlayer.appendOk("b:1,99", "1", follow = true))
        assertTrue("tail = a heading clip", BookPlayer.appendOk("b:V2:s1", "V2", follow = true))
        assertFalse("alr added (2 asks 4 th same tail) ➡ not twice", BookPlayer.appendOk("b:2,40", "1", follow = true))
        assertFalse("a new ▶ on anoth chapter meanwhile", BookPlayer.appendOk("b:13,5", "1", follow = true))
        assertFalse("stopped meanwhile = empty queue", BookPlayer.appendOk(null, "1", follow = true))
        assertFalse("a Leseplan day ends aftr its last ¶", BookPlayer.appendOk("b:1,99", "1", follow = false))
        assertFalse("chapter 1 ≠ chapter 13 (prefix)", BookPlayer.appendOk("b:13,1", "1", follow = true))
    }

    /** ▶ fr a verse = its clip, o th title / heading(s) right b4 it · unknown / null = chapter start */
    @Test fun startAt_includesHeadingsBefore() {
        val ids = listOf("b:1:t", "b:1:s1.1", "b:1,1", "b:1,2", "b:1:s1.2", "b:1,3")
        assertEquals(0, BookPlayer.startAt(ids, "1,1"))
        assertEquals(3, BookPlayer.startAt(ids, "1,2"))
        assertEquals(4, BookPlayer.startAt(ids, "1,3"))
        assertEquals(0, BookPlayer.startAt(ids, null))
        assertEquals(0, BookPlayer.startAt(ids, "9,9"))
    }

    private fun openMenu() {
        val p = rule.onAllNodesWithText("wealth of those societies", substring = true).onFirst()
        p.performTouchInput { doubleClick() }; settle()
        rule.waitUntil(10_000) { has("Note") }
    }

    /** D-101 (🦠 @1205 "no Android TTS ANYwhere"): ¶ menu "Listen" = th audiobook's door (here EN ➡ ask, #568), nvr th phone voice */
    @Test fun passageListen_goesToTheBook() {
        manifest()
        tap("Read", true); tap("p. 49"); settle()
        rule.waitUntil(10_000) { chip() }
        openMenu()
        tap("Listen", true); settle()
        rule.waitUntil(10_000) { has("Load the audiobook") }   // #568 EN = own book ➡ ask (was: wish)
    }

    /** no book online ➡ no "Listen" i th ¶ menu (nothing 2 play, no TTS fallback) */
    @Test fun passageListen_hiddenWithoutBook() {
        tap("Read", true); tap("p. 49"); settle()
        openMenu()
        assertFalse(has("Listen"))
    }
}
