package de.strix.marxversion.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 📍 D-134: a ~10 min part gets interrupted (oth tab · phone call · Android kills th app) ➡ back where u were, not at th top
 *  stored = "plan|day|¶|how far into it (0..1)" ➡ holds aftr a font / language change · anoth day o a finished one = top
 */
class PlanSpot {
    /** "plan|day" while today's part is still open · null = nothing 2 remember (done · no plan · not loaded yet) */
    var part by mutableStateOf<String?>(null)
    private var card by mutableStateOf<LayoutCoordinates?>(null)
    private val paras = mutableStateMapOf<String, LayoutCoordinates>()

    val cardMark get() = Modifier.onGloballyPositioned { card = it }
    fun mark(id: String) = Modifier.onGloballyPositioned { paras[id] = it }

    /** ¶ top inside th card, px · null = not laid out */
    private fun top(id: String): Float? {
        val c = card?.takeIf { it.isAttached } ?: return null
        val p = paras[id]?.takeIf { it.isAttached } ?: return null
        return c.localPositionOf(p, Offset.Zero).y
    }

    fun at(y: Int): String? {
        val key = part ?: return null
        val (id, t) = paras.keys.mapNotNull { id -> top(id)?.let { id to it } }.filter { it.second <= y }.maxByOrNull { it.second } ?: return null
        val h = paras[id]?.size?.height?.coerceAtLeast(1) ?: return null
        return "$key|$id|${((y - t) / h).coerceIn(0f, 1f)}"
    }

    fun y(saved: String): Int? {
        val (plan, day, id, into) = saved.split("|").takeIf { it.size == 4 } ?: return null
        if ("$plan|$day" != part) return null
        return ((top(id) ?: return null) + (into.toFloatOrNull() ?: 0f) * (paras[id]?.size?.height ?: 0)).toInt()
    }
}

/** opens th list at th saved spot, then notes evy place th reader stops at · th part = th list's item 0 */
@Composable
fun KeepPlanSpot(vm: AppVm, list: LazyListState, spot: PlanSpot) {
    LaunchedEffect(list, spot) {
        vm.planPos()?.let { saved ->
            // th day log comes a moment aftr th screen ➡ short wait · th reader alr scrolls = leave them alone
            val y = withTimeoutOrNull(1_500) { snapshotFlow { spot.y(saved) }.first { it != null } }
            if (y != null && list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0) list.scrollToItem(0, y)
        }
        snapshotFlow { list.isScrollInProgress }.drop(1).filter { !it }.collect {
            if (list.firstVisibleItemIndex == 0 && spot.part != null) vm.setPlanPos(spot.at(list.firstVisibleItemScrollOffset))
        }
    }
}
