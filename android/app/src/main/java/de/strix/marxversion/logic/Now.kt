package de.strix.marxversion.logic

import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * 🕰️ th 1 wall clock o th app (#693) · evy "wh day / hour is it?" asks here, nvr `LocalDate.now()` direct
 * y: 30 feasts + day times + th 00-04 h night badge change wh th app shows ➡ UI tsts were red on a feast day
 *   (🎄 1224: gift-plan dialog = a 2nd window ate th taps) + aftr midnight (night badge dialog · "Midnight" greeting)
 *   = th "flaky" ReaderGestureTest reds since @1126 · tsts pin [clock] (ShotsApp), th app nvr sets it
 * null = system clock, read fresh evy call (a fixed Clock.systemDefaultZone() wd freeze th zone at app start)
 * guard: ClockGuardTest (no `.now()` i main outside this file)
 */
object Now {
    @Volatile var clock: Clock? = null

    fun date(): LocalDate = clock?.let { LocalDate.now(it) } ?: LocalDate.now()
    fun time(): LocalTime = clock?.let { LocalTime.now(it) } ?: LocalTime.now()
    fun dateTime(): LocalDateTime = clock?.let { LocalDateTime.now(it) } ?: LocalDateTime.now()
}
