package de.strix.marxversion.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * 🗣️ 4 voices (design_system.md § 7 · "others" went w th chat, D-130):
 * Marx = serif, bare on paper · me = NoteCard, blue · app = Callout (Surfaces.kt) · Hooked = post-it · gold = earned
 */

/** Marx (Kapital txt): serif, no box, ink · × readScale by caller */
@Composable
fun MarxVoice(text: String, modifier: Modifier = Modifier, scale: Float = 1f) =
    Text(text, color = Ds.ink, modifier = modifier,
        style = OmmType.bookBody.let { it.copy(fontSize = it.fontSize * scale, lineHeight = it.lineHeight * scale,
            localeList = androidx.compose.ui.text.intl.LocaleList(de.strix.marxversion.ui.LocalLang.current.locale.toLanguageTag())) })

/**
 * ✍️ NoteCard (C5 · D-054 b · design § 14.4): margin note = paperHi card + 1dp blue 30 % hairline + 3dp blue ruler (start)
 * head: initial disc 24 + "name · kind · time" label-s · ✎ = edit (optional)
 * `tail` = 8dp notch at th top-start pointing up at th verse (margin notes only)
 */
@Composable
fun NoteCard(
    name: String, meta: String?, modifier: Modifier = Modifier, tail: Boolean = false,
    onEdit: (() -> Unit)? = null, editLabel: String = "Edit", content: @Composable ColumnScope.() -> Unit,
) {
    val bg = Ds.paperHi
    val edge = Ds.blue.copy(alpha = .3f)
    Column(modifier) {
        if (tail) androidx.compose.foundation.Canvas(Modifier.padding(start = Space.xl).width(16.dp).height(8.dp)) {
            val p = androidx.compose.ui.graphics.Path().apply { moveTo(0f, size.height); lineTo(size.width / 2, 0f); lineTo(size.width, size.height); close() }
            drawPath(p, bg)
            drawPath(p, edge, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            drawLine(bg, androidx.compose.ui.geometry.Offset(1f, size.height), androidx.compose.ui.geometry.Offset(size.width - 1f, size.height), 2.dp.toPx())
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(Radius.m)).background(bg)
            .border(1.dp, edge, RoundedCornerShape(Radius.m))) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(Ds.blue))
            Row(Modifier.padding(horizontal = Space.m, vertical = Space.s)) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(Ds.blue), contentAlignment = Alignment.Center) {
                    Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = Ds.white, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                Column(Modifier.weight(1f).padding(start = Space.s)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name + (meta?.let { " · $it" } ?: ""), color = Ds.inkMuted, style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f))
                        // ♿ QA @1223: was a ~20 dp glyph wo a name ➡ 48 target (drawn size unchanged) + "Edit" 4 TalkBack
                        onEdit?.let { Box(Modifier.size(Space.tap).clip(CircleShape)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = editLabel, onClick = it)
                            .semantics { contentDescription = editLabel }, contentAlignment = Alignment.Center) {
                            Text("✎", color = Ds.blue, style = MaterialTheme.typography.labelLarge) } }
                    }
                    CompositionLocalProvider(LocalContentColor provides Ds.ink, LocalTextStyle provides MaterialTheme.typography.bodyMedium) { content() }
                }
            }
        }
    }
}

/** 🪝 Hooked = th app showing its own tricks · yellow post-it r12 body-m */
@Composable
fun HookPostIt(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(Radius.m)).background(Ds.hook).padding(Space.m)) {
        CompositionLocalProvider(LocalContentColor provides Ds.onHook, LocalTextStyle provides MaterialTheme.typography.bodyMedium) { content() }
    }
}
