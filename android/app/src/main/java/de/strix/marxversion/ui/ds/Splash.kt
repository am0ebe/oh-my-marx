package de.strix.marxversion.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val DISC = 160.dp                 // = th icon size o Android 12+'s own splash
internal const val SPLASH_PATIENCE = 700  // ms · th book is normally parsed long b4 (~120 ms)

/**
 * 🎬 while th book loads (#826, was a bare spinner) · th same picture Android 12+ alr shows while th app starts: launcher icon,
 * same size, same spot, on paper ➡ th hand-over isn't seen · a slow fon gets th spinner under it, Marx doesn't move
 * always th plain head: th launcher icon knows no feasts either
 */
@Composable
fun MarxSplash(name: String, dev: Boolean) {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(SPLASH_PATIENCE.toLong()); slow = true }
    Box(Modifier.fillMaxSize().background(Ds.paper), contentAlignment = Alignment.Center) {
        Box(Modifier.size(DISC).clip(CircleShape).background(if (dev) Ds.dev else Ds.red).semantics { contentDescription = name }) {
            // launcher icons show th inner 72 o a 108 canvas ➡ × 1.5 (as EggBadge)
            MarxHead(null, Modifier.graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }, DISC)
        }
        if (slow) CircularProgressIndicator(Modifier.offset(y = DISC / 2 + Space.xxxl), color = Ds.red)
    }
}
