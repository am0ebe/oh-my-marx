package de.strix.marxversion

import de.strix.marxversion.data.Lang
import de.strix.marxversion.ui.bookFlips
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 🎧 D-104 (🔵 "tst: UI lang flip DE ⬄ EN stops th player + swaps book", closed #679): th trigger rule as a plain fn —
 * a flip i th real UI = Robolectric race (prefs DE, screen still EN · BookUiTest) ➡ no Activity here
 */
class BookFlipTest {
    /** = MarxApp.book(): DE + EN hv a book · evy oth lang listens 2 th German one */
    private fun book(l: Lang) = if (l == Lang.EN) "en" else "de"
    private fun flips(vararg l: Lang) = runBlocking { bookFlips(flowOf(*l), ::book).toList() }

    @Test fun appStartStopsNothing() = assertEquals(emptyList<String>(), flips(Lang.DE))

    @Test fun deToEnAndBackStopsTwice() = assertEquals(listOf("en", "de"), flips(Lang.DE, Lang.EN, Lang.DE))

    /** IT · FR = th German book too ➡ th voice keeps playing while th UI lang changes */
    @Test fun sameBookKeepsPlaying() {
        assertEquals(emptyList<String>(), flips(Lang.DE, Lang.IT, Lang.FR, Lang.DE))
        assertEquals(listOf("en"), flips(Lang.IT, Lang.EN, Lang.EN))
    }
}
