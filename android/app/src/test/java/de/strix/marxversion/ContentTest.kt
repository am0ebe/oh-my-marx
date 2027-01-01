package de.strix.marxversion

import de.strix.marxversion.data.Chapter
import de.strix.marxversion.data.DayLog
import de.strix.marxversion.data.Note
import de.strix.marxversion.data.Plan
import de.strix.marxversion.data.Verse
import de.strix.marxversion.logic.Cell
import de.strix.marxversion.logic.Feast
import de.strix.marxversion.logic.StampCard
import de.strix.marxversion.logic.cardJustFilled
import de.strix.marxversion.logic.chain
import de.strix.marxversion.logic.stampCard
import de.strix.marxversion.logic.chapterDone
import de.strix.marxversion.logic.dailyPool
import de.strix.marxversion.logic.marxoskop
import de.strix.marxversion.logic.streak
import de.strix.marxversion.logic.verseOfDay
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** plain JVM tests (no phone needed): `./gradlew test` — checks th Python-built JSON matches th Kotlin classes */
class ContentTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun asset(name: String) = File("src/main/assets/content/$name").readText()

    private val verses by lazy { json.decodeFromString<List<Verse>>(asset("verses.json")) }

    @Test fun contentParses() {
        val plans = json.decodeFromString<List<Plan>>(asset("plans.json"))
        val chapters = json.decodeFromString<List<Chapter>>(asset("chapters.json"))
        val notes = json.decodeFromString<List<Note>>(asset("notes.json"))
        assertTrue("verses", verses.size > 1500)
        assertEquals(31, chapters.size)  // 6 Vorworte + 25 Kap
        assertTrue("notes", notes.size > 1000)
        val ids = verses.map { it.id }.toSet()
        plans.forEach { p ->
            assertTrue("${p.id} has days", p.days.isNotEmpty())
            p.days.flatMap { it.verseIds }.forEach { assertTrue("${p.id}: $it exists", it in ids) }
        }
    }

    /** big round #1 + #4: EN reader = real EN (not th chapter TOC, not "no English paragraph here" walls), EN section titles */
    @Test fun englishReaderData() {
        assertTrue("1,1 EN = th opening, not th TOC", verses.first { it.id == "1,1" }.en.startsWith("The wealth of those societies"))
        assertTrue("no TOC lines as body", verses.none { Regex("""^(A\. Elementary|Section 1 [—-])""").containsMatchIn(it.en) })
        // qa_1116 #12 "German passages i EN": 199 ➡ 7 ➡ 0 @1116 (align.py: quote-aware sentences · Mr. · 📌 PIN · 🏷️ labels)
        //   a blank one = app shows "(no English paragraph here — German original:)" ➡ fix i align.py, don't raise this
        assertEquals("verses wo EN (was 199)", emptyList<String>(), verses.filter { it.en.isBlank() }.map { it.id })
        assertTrue("20,13 = Redgrave's comparison (was glued 2 20,14)", verses.first { it.id == "20,13" }.en.startsWith("“This comparison"))
        val titled = verses.filter { it.secTitle.isNotBlank() }
        assertTrue("evy DE section title hs an EN one", titled.all { it.secTitleEn.isNotBlank() })
        assertEquals("4. The Fetishism of Commodities and the Secret Thereof", verses.first { it.sec == "1.4" }.secTitleEn)
    }

    @Test fun verseOfDayIsStablePerDay() {
        val pool = dailyPool(verses)
        assertTrue(pool.isNotEmpty())
        assertEquals(verseOfDay(pool, "2026-10-28"), verseOfDay(pool, "2026-10-28"))
        assertNotNull(marxoskop(verses, "ueberstunden"))
    }

    /** D-139: evy quote o th day hs both langs + a short plain sentence */
    @Test fun everyQuoteOfTheDayHasItsPlainSentence() {
        val pool = dailyPool(verses)
        assertTrue("pool ${pool.size}", pool.size >= 90)
        assertEquals(emptyList<String>(), pool.filter { it.quoteDe.isBlank() || it.quoteEn.isBlank() || it.plainEn.isBlank() ||
            maxOf(it.plainDe.length, it.plainEn.length) > 135 }.map { it.id })
        assertTrue("day 1's vampire", pool.any { it.id == "8,9" })
    }

    /** review_1225: th tst above compares a pure fn w itself · wh matters: a year o days = a year o dif quotes */
    @Test fun verseOfDayChangesWithTheDay_notWithTheCall() {
        val pool = dailyPool(verses)
        val year = (0 until 365).map { java.time.LocalDate.of(2026, 1, 1).plusDays(it.toLong()).toString() }
        val picks = year.map { verseOfDay(pool, it)!!.id }
        // D-139: a shuffled deck, 1 a day ➡ a year shows evy quote · inside 1 deck nothing comes twice (was a new draw per day)
        assertEquals("a year shows th whole pool", pool.size, picks.toSet().size)
        val deck = Math.floorDiv(java.time.LocalDate.of(2027, 1, 2).toEpochDay(), pool.size.toLong()) * pool.size
        assertEquals("no repeat i 1 deck", pool.size,
            (0 until pool.size).map { verseOfDay(pool, java.time.LocalDate.ofEpochDay(deck + it).toString())!!.id }.toSet().size)
        assertTrue("same quote 2 days i a row = only where 2 decks meet", picks.zipWithNext().count { (a, b) -> a == b } <= 1)
        assertTrue("🧪 reroll gives anoth one", (1..5).any { verseOfDay(pool, "2026-10-28", reroll = it) != verseOfDay(pool, "2026-10-28") })
        assertEquals(null, verseOfDay(emptyList(), "2026-10-28"))
    }

    /** 🔍 "Chef" = 1233/1511 quotes ≈ random (padded `t`) ➡ retag `tw` weight ≥ 2 · < 30 ➡ ≥ 1 · none ➡ old `t` */
    @Test fun marxoskopPoolPrefersAboutTopicsWithGuard() {
        fun v(i: Int, tw: Map<String, Int>, t: List<String> = listOf("kapitalist")) =
            Verse("9,$i", "9", de = "x", quoteDe = "q$i", juice = 3, tags = t, topics = tw)
        val strong = (1..30).map { v(it, mapOf("ausbeutung" to 2)) }
        val weak = (31..60).map { v(it, mapOf("kapitalist" to 1)) }
        val none = (61..90).map { v(it, emptyMap()) }
        assertEquals("30 w weight ≥ 2 = th pool", strong, de.strix.marxversion.logic.marxoskopPool(strong + weak + none, "chef"))
        assertEquals("29 strong < guard ➡ weight ≥ 1", 59, de.strix.marxversion.logic.marxoskopPool(strong.drop(1) + weak + none, "chef").size)
        assertEquals("no retag data ➡ old tags (today's behaviour)", 30, de.strix.marxversion.logic.marxoskopPool(none, "chef").size)
        assertEquals("unknown chip", 0, de.strix.marxversion.logic.marxoskopPool(strong, "nope").size)
    }

    @Test fun streakAndChain() {
        val now = LocalDate.parse("2026-10-28")
        val d = { s: String -> DayLog(s, "p", 0) }
        assertEquals(0, streak(emptyList(), now))
        assertEquals(2, streak(listOf(d("2026-10-27"), d("2026-10-26")), now))      // today not done yet ➡ still alive
        // 🕊️ Sabbat-Joker: 25th missing (wk 43) is bridged, not counted
        assertEquals(4, streak(listOf(d("2026-10-28"), d("2026-10-27"), d("2026-10-26"), d("2026-10-24")), now))
        // 2 gaps i th same ISO week (29 + 27, wk 44) ➡ only 1 joker ➡ breaks at 27
        assertEquals(2, streak(listOf(d("2026-10-30"), d("2026-10-28"), d("2026-10-26")), LocalDate.parse("2026-10-30")))
        assertEquals(listOf(Cell.DONE), chain(listOf(d("2026-10-28")), now).takeLast(1))
        assertEquals(Cell.REST, chain(listOf(d("2026-10-28"), d("2026-10-26")), now)[12])
    }

    @Test fun stampCardEndowed() {
        assertEquals(StampCard(1, 2, 2), stampCard(0))   // 2 gift stamps on day 0
        assertEquals(StampCard(1, 9, 2), stampCard(7))
        assertEquals(StampCard(2, 0, 0), stampCard(8))   // card 1 full aft 8 real days
        assertTrue(cardJustFilled(8) && cardJustFilled(18) && !cardJustFilled(9))
    }

    @Test fun feasts() {
        assertEquals(LocalDate.parse("2026-04-05"), Feast.easter(2026))
        assertEquals(LocalDate.parse("2026-11-27"), Feast.blackFriday(2026))
        assertEquals(Feast.HALLOWEEN, Feast.on(LocalDate.parse("2026-10-31")))
        assertEquals(null, Feast.on(LocalDate.parse("2026-11-01")))
        val ids = verses.map { it.id }.toSet()
        Feast.entries.forEach { f ->
            assertTrue("${f.name}: ${f.verse} exists", f.verse in ids)
            assertTrue("${f.name}: has quote", verses.first { it.id == f.verse }.quoteDe.isNotBlank())
        }
    }

    @Test fun endowedProgress() {
        val done = chapterDone(verses, emptySet())
        assertEquals("prefaces nobody read = no ✔ (D-135)", false, done["V"])
        assertEquals(true, done["8"])  // "schon gelebt"
        assertEquals(1, done.values.count { it })
        // 1 preface read ➡ its own row ticks, th count (all 6 = 1 chapter) doesn't yet
        val v1 = verses.filter { it.kap == "V1" }.map { it.id }.toSet()
        assertEquals(setOf("V1", "8"), chapterDone(verses, v1, each = true).filterValues { it }.keys)
        assertEquals(setOf("8"), chapterDone(verses, v1).filterValues { it }.keys)
    }

    /** ✂️ D-135: where th book hs a table / line th app lacks, th ¶ b4 it says so */
    @Test fun leftOutPlacesAreMarked() {
        val v = verses.associateBy { it.id }
        assertEquals("l" to "l", v["8,2"]!!.let { it.gap to it.gapEn })        // "… we have 3 other lines:"
        assertEquals("t" to "t", v["8,23"]!!.let { it.gap to it.gapEn })
        assertEquals("EN hs it i th nxt ¶", "l" to "", v["1,119"]!!.let { it.gap to it.gapEn })
        assertTrue("no title / date / signature", verses.none { it.kap.startsWith("V") && it.gap.isNotEmpty() })
        assertEquals("", v["3,100"]!!.gap)   // Part head aftr it ≠ a gap
    }

    /** 🧷 D-136: 5 half sentences stand b4 their ¶ i all 13 langs, no "left out" line there · audiobook clips stay keyed by th ¶ alone */
    @Test fun halfSentencesAreShown() {
        val v = verses.associateBy { it.id }
        val start = mapOf("13,109" to "andrerseits als \"einen", "13,135" to "In einer Manchester Feinspinnerei wurde \"vermittelst",
            "18,14" to "Die Bestimmung des Arbeitspreises durch Tageswert", "23,102" to "Als allgemeines Resultat ergab sich, daß \"nur",
            "23,159" to "Derselbe Zustand der Dinge dauerte ruhig fort, bis \"die Swing")
        start.forEach { (id, s) -> assertTrue("$id: ${v[id]!!.de.take(60)}", v[id]!!.de.startsWith(s)) }
        assertTrue(v["23,102"]!!.en.startsWith("As a general result it was found that “in only one"))
        listOf("13,107", "13,133", "18,12", "23,100", "23,157").forEach { assertEquals(it, "" to "", v[it]!!.let { x -> x.gap to x.gapEn }) }
        assertTrue(v["13,109"]!!.said(false).startsWith("\"einen ungeheuren"))
        assertTrue("EN hs th words i th ¶ alr", v["13,109"]!!.let { it.said(true) == it.en && it.en.startsWith("on the other hand, as") })
        assertTrue(v["18,14"]!!.said(true).startsWith("daily value"))
        assertEquals("only these 5", start.keys, verses.filter { it.leadDe > 0 || it.leadEn > 0 }.map { it.id }.toSet())
    }
}
