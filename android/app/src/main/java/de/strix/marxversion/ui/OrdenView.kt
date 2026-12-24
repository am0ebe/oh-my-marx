package de.strix.marxversion.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import de.strix.marxversion.ui.ds.Shapes
import de.strix.marxversion.ui.ds.asHeading
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.strix.marxversion.data.f
import de.strix.marxversion.logic.Orden
import de.strix.marxversion.logic.OrdenGroup

/** 🎖️ 1 medal: red/gold ribbon on top + gold disc w th emoji · locked = grey (secret + locked = "?") */
@Composable
fun Medal(o: Orden, have: Boolean, size: Dp = 56.dp) {
    val grey = Color(0xFFB9B2A6)
    Box(Modifier.size(size, size * 1.25f), contentAlignment = Alignment.BottomCenter) {
        // ribbon: 2 tails (red · gold) meeting under th disc
        Canvas(Modifier.size(size * 0.7f, size * 0.55f).align(Alignment.TopCenter)) {
            val w = this.size.width; val h = this.size.height
            val l = Path().apply { moveTo(0f, 0f); lineTo(w * 0.5f, 0f); lineTo(w * 0.62f, h); lineTo(w * 0.18f, h); close() }
            val r = Path().apply { moveTo(w * 0.5f, 0f); lineTo(w, 0f); lineTo(w * 0.82f, h); lineTo(w * 0.38f, h); close() }
            drawPath(l, if (have) Blue else grey)   // @1112: blue/gold ribbon (red = too Soviet)
            drawPath(r, if (have) Gold else grey.copy(alpha = 0.7f))
            drawLine(Color.White.copy(alpha = 0.5f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h * 0.9f), strokeWidth = 2f)
        }
        Box(
            Modifier.size(size).clip(CircleShape).background(if (have) Gold else Color(0xFFE6E0D4))
                .border(3.dp, if (have) Color(0xFFB8860B) else grey, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (have || !o.hidden) Text(o.emoji, fontSize = (size.value * 0.45f).sp, modifier = Modifier.alpha(if (have) 1f else 0.3f))
            else Text("?", fontSize = (size.value * 0.45f).sp, fontWeight = FontWeight.Bold, color = grey)
        }
    }
}

/** Mein Kapital ➡ 🎖️ Orden: per group, 3 per row · tap = what it's 4 */
@Composable
fun OrdenSection(earned: Set<Orden>, hooked: Boolean) {
    var open by remember { mutableStateOf<Orden?>(null) }
    Text(tr("🏅 Abzeichen  %d / %d", "🏅 Badges  %d / %d").f(earned.size, Orden.entries.size), fontWeight = FontWeight.Bold, fontSize = 17.sp,
        modifier = Modifier.padding(top = 16.dp).asHeading())
    OrdenGroup.entries.forEach { g ->
        Text(tr(g.label), fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Orden.entries.filter { it.group == g }.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { o ->
                    val have = o in earned
                    Column(Modifier.width(100.dp).clickable { open = o }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Medal(o, have)
                        Text(if (have || !o.hidden) tr(o.title) else "???", fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 13.sp,
                            fontWeight = if (have) FontWeight.Bold else FontWeight.Normal,
                            color = if (have) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 2.dp))
                    }
                }
                repeat(3 - row.size) { Box(Modifier.width(100.dp)) }
            }
        }
    }
    HookNote(Hook.ORDEN, hooked)
    open?.let { o ->
        val have = o in earned
        MarxDialog({ open = null },
            title = if (have || !o.hidden) tr(o.title) else "???",
            icon = {
                Box(Modifier.clip(Shapes.l).background(Brush.verticalGradient(listOf(Color(0xFF2B1B4F), Color(0xFF14284A))))
                    .border(2.dp, if (have) Gold else Color(0xFFB9B2A6), Shapes.l).padding(12.dp)) { Medal(o, have, 72.dp) }
            },
        ) {
            Text(when {
                have -> tr(o.how)
                o.hidden -> tr("Geheimes Abzeichen. Lies weiter, dann findest du es.", "Secret badge. Keep reading and you'll find it.")
                else -> tr("Noch nicht verdient: ", "Not earned yet: ") + tr(o.how)
            }, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** 🎉 "Neuer Orden!" — pops once per medal (MainActivity) · several at once (1st start aft update) ➡ all i 1 dialog */
@Composable
fun NewOrdenDialog(new: List<Orden>, onDone: () -> Unit) {
    Confetti {}   // 1st = behind th dialog (removes itself aft 1.8 s)
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { Sounds.play(ctx, Snd.CHIME) }   // 🔊 D-035 (no-op while ⚙️ off)
    MarxDialog(onDone,
        title = if (new.size == 1) tr("🏅 Neues Abzeichen!", "🏅 New badge!") else tr("🏅 %d neue Abzeichen!", "🏅 %d new badges!").f(new.size),
        actions = { androidx.compose.material3.Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text(tr("Weiter so!", "Keep going!"), fontSize = 16.sp) } },
    ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                // medals on a dark "velvet cushion" (gold on th white dialog looked washed out @1107)
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(Shapes.l)
                        .background(Brush.verticalGradient(listOf(Color(0xFF2B1B4F), Color(0xFF14284A))))
                        .border(2.dp, Gold, Shapes.l).padding(horizontal = 18.dp, vertical = 12.dp)) {
                    new.take(6).chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { Medal(it, true, 52.dp) } }
                    }
                }
                val names = new.take(6).map { tr(it.title) }   // tr = @Composable ➡ not inside joinToString's lambda
                Text(names.joinToString(" · ") + if (new.size > 6) " …" else "",
                    textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                if (new.size == 1) Text(tr(new[0].how), textAlign = TextAlign.Center, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                Text(tr("Alle Abzeichen: Mein Kapital", "All badges: My Capital"), fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 8.dp))
            }
    }
}
