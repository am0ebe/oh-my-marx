package de.strix.marxversion.ui.ds

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ♿ screen / section title ➡ TalkBack's heading nav (reading control "headings": swipe = jump title 2 title, not line by line)
 * evy screen has ≥ 1 (A11yAuditTest `heading`) · a title th only looks big is no heading 4 a screen reader
 */
fun Modifier.asHeading(): Modifier = semantics { heading() }

/** ♿ a tappable row is ≥ 48 dp high (WCAG 2.5.8 / Android touch target) · put it b4 th row's own padding */
fun Modifier.minRow(): Modifier = heightIn(min = 48.dp)

/** biggest font scale a compact label (under an icon · i a fixed cell) follows — above it th label wd be cut o wrap mid-word */
const val COMPACT_SCALE = 1.3f

/**
 * ♿ font scale 200 %: txt i a slot th can't grow (1 o 5 nav tabs = 82 dp · a 64 dp action · a week-day disc) follows th usr's
 * size up 2 [max], then stops — a label cut 2 "My" o broken as "Shar / e" helps nobody · body txt is nvr capped
 */
@Composable
fun CompactScale(max: Float = COMPACT_SCALE, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    if (d.fontScale <= max) content() else CompositionLocalProvider(LocalDensity provides Density(d.density, max), content = content)
}

/** a 1-line label i a slot th can't grow: shrinks (down 2 10 sp) b4 it is cut · `Text(…, maxLines = 1, autoSize = shrinkToFit(style.fontSize))` */
fun shrinkToFit(max: androidx.compose.ui.unit.TextUnit) = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = max, stepSize = 0.5.sp)

/** label o a bottom-nav tab: 1 line, nvr cut — capped scale + shrinks th last bit 2 fit its tab ("Mein Kapital" · "Мой капитал") */
@Composable
fun NavLabel(text: String, color: Color = LocalContentColor.current) = CompactScale {
    val st = MaterialTheme.typography.labelMedium
    Text(text, color = color, style = st, maxLines = 1, softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = st.fontSize, stepSize = 0.5.sp))
}
