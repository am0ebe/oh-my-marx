package de.strix.marxversion.logic

import de.strix.marxversion.data.DayLog
import de.strix.marxversion.data.Plan

/**
 * 🔒 1 plan 1st (D-133, 🦠 "maybe just 1 at first, then unlock 3 more, then more, cuz THEN we know th user is committed")
 *  start = 1 plan · 3 more aftr 7 days o real reading · th rest aftr 1 finished plan o 21 days (numbers: bin/build.py `LOCKS`)
 *  a plan u once started stays urs · DEV switch = all open · plan.lock == null = open fr day 1
 */
data class UnlockStats(val plansDone: Int = 0, val readDays: Int = 0)

fun isOpen(p: Plan, s: UnlockStats, opened: Set<String>, dev: Boolean): Boolean {
    val l = p.lock ?: return true
    return dev || p.id in opened || (l.plans > 0 && s.plansDone >= l.plans) || (l.days > 0 && s.readDays >= l.days)
}

/** til @1230 an Amen on th quote was logged as a reading day under this name · old rows stay + count 4 th streak (D-132), new ones r nvr written */
const val OLD_AMEN = "losung"

/** days w a plan part read = "real reading" (th unlock rule · an old Amen isn't one) */
fun planReadDays(days: List<DayLog>) = days.filter { it.planId != OLD_AMEN }.map { it.date }.distinct().size

/** plans u hv read i o picked ➡ alw open 4 u */
fun startedPlans(days: List<DayLog>, active: String?): Set<String> = days.mapTo(mutableSetOf()) { it.planId }.also { s -> active?.let { s += it } } - OLD_AMEN

/** th 1 quiet line under th list: th nxt lock 2 open + how many plans it holds · null = all open */
data class NextUnlock(val plans: Int, val daysLeft: Int, val orAPlan: Boolean)
fun nextUnlock(plans: List<Plan>, open: Set<String>, s: UnlockStats): NextUnlock? {
    val l = plans.filter { it.lockedFor(open) }.mapNotNull { it.lock }.minByOrNull { it.days } ?: return null
    return NextUnlock(plans.count { it.lockedFor(open) && it.lock == l }, (l.days - s.readDays).coerceAtLeast(1), l.plans > 0)
}

/** nothing left 2 read i this plan (= [planIndex] has no nxt part) ➡ "Start plan" wd be a dead btn */
fun planOver(doneDays: Set<Int>, planSize: Int): Boolean = (doneDays.maxOrNull() ?: -1) + 1 >= planSize

/**
 * 🔁 D-135 read a finished plan again: old days stay i th log (streak · badges · unlocks count them), `again` = "plan|last day o th round b4"
 *  ➡ th plan's own place counts only days aftr it · sets only grow ("bring it back" merges) ➡ th newest date wins
 */
fun planLog(days: List<DayLog>, planId: String, again: Set<String>): List<DayLog> {
    val after = again.filter { it.substringBefore('|') == planId }.mapNotNull { dateOrNull(it.substringAfter('|')) }.maxOrNull()?.toString()
    return days.filter { it.planId == planId && (after == null || it.date > after) }
}

/** th mark 2 store · null = not yet: not finished, o finished today (1 log row per plan + day ➡ part 1 wd overwrite th last part) */
fun againMark(log: List<DayLog>, planId: String, planSize: Int, now: String = today()): String? =
    log.maxOfOrNull { it.date }?.takeIf { it < now && planOver(log.map { d -> d.planDay }.toSet(), planSize) }?.let { "$planId|$it" }

/** finished = evy day o ANY cut logged (a re-cut plan doesn't un-finish ppl) */
fun plansDone(plans: List<Plan>, done: Map<String, Int>): Int =
    plans.count { p -> (done[p.id] ?: 0) >= (listOf(p.days.size) + p.old.values.map { it.size }).min() }
