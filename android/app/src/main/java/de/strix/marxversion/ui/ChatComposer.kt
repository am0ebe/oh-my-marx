package de.strix.marxversion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import de.strix.marxversion.R
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.DsField
import de.strix.marxversion.ui.ds.Space

/** 😊 panel: th emoji a reading circle uses most · keyboard emoji still work · full picker = 🔵 (needs a lib) */
val CHAT_EMOJI = listOf("☭", "✊", "📖", "📚", "👍", "👎", "❤️", "🔥", "😂", "😊", "😍", "🤔", "😮", "😢", "😡", "🙏",
    "👏", "🎉", "💡", "✅", "❌", "⭐", "🌹", "🍺", "☕", "🌱", "⚒️", "💰", "💸", "🏭", "🚩", "✍️", "👀", "🤝", "😴", "😅", "🤯", "🙃")

/** 🖼️ #618 a chat photo: downloads once (cache/mx), ≤ 240 dp wide · loading / failed = a small 🖼️ */
@Composable
fun ChatPhoto(mxc: String, load: suspend (String) -> java.io.File?) {
    val bmp by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, mxc) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            load(mxc)?.let { f -> runCatching {
                // ≤ ~1000 px decoded (th app sends ≤ 1600 · a bubble is ~240 dp)
                val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(f.path, o)
                var s = 1; while (maxOf(o.outWidth, o.outHeight) / (s * 2) >= 1000) s *= 2
                android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap()
            }.getOrNull() }
        }
    }
    val b = bmp
    if (b == null) Text("🖼️", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(Space.xs))
    else androidx.compose.foundation.Image(b, tr("Bild", "Image"),
        Modifier.widthIn(max = 240.dp).clip(MaterialTheme.shapes.medium), contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
}

/**
 * 💬 chat composer à la Telegram (🦠 #618): 😊 emoji panel · field · round ➤ send (was: field + "Senden" pill)
 *  Kreis + Stammtisch · panel opens below, field tap / send closes it · 🖼️ image = nxt slice
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatComposer(draft: String, onDraft: (String) -> Unit, placeholder: String, onSend: () -> Unit,
                 modifier: Modifier = Modifier, busy: Boolean = false, enabled: Boolean = true,
                 /** 🖼️ photo btn (Kreis only · Stammtisch = ❓ 🦠, public images = moderation) · null = no btn */
                 onImage: (() -> Unit)? = null) {
    var emoji by remember { mutableStateOf(false) }
    val kb = LocalSoftwareKeyboardController.current
    val canSend = enabled && draft.isNotBlank() && !busy
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(vertical = Space.s)) {
            val emojiCd = tr("Emoji", "Emoji")
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { emoji = !emoji; if (emoji) kb?.hide() }
                .semantics { contentDescription = emojiCd }.testTag("chatEmoji"), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_mood), null, tint = if (emoji) Ds.red else Ds.inkMuted, modifier = Modifier.size(24.dp))
            }
            DsField(draft, onDraft, modifier = Modifier.weight(1f).onFocusChanged { if (it.hasFocus) emoji = false }, singleLine = false,
                placeholder = placeholder, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            if (onImage != null) {
                val imgCd = tr("Bild", "Image")
                Box(Modifier.size(48.dp).clip(CircleShape).clickable(enabled = !busy, role = Role.Button) { emoji = false; onImage() }
                    .semantics { contentDescription = imgCd }.testTag("chatImage"), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_image), null, tint = Ds.inkMuted, modifier = Modifier.size(24.dp))
                }
            }
            val sendCd = tr("Senden", "Send")
            Box(Modifier.padding(start = Space.xs).size(48.dp).clip(CircleShape).background(if (canSend) Ds.red else Ds.line)
                .clickable(enabled = canSend, role = Role.Button) { emoji = false; onSend() }
                .semantics { contentDescription = sendCd }.testTag("chatSend"), contentAlignment = Alignment.Center) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Ds.paper, strokeWidth = 2.dp)
                else Icon(painterResource(R.drawable.ic_send), null, tint = Ds.paper, modifier = Modifier.size(22.dp))
            }
        }
        if (emoji) FlowRow(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Ds.paperHi).padding(Space.xs)
            .testTag("chatEmojiPanel"), horizontalArrangement = Arrangement.SpaceBetween) {
            CHAT_EMOJI.forEach { e ->
                // ♿ 44 wide (8 a row stay 8) × 48 high: rows sat 44 apart = each cell's 48 dp target ran into th row below
                Box(Modifier.size(width = 44.dp, height = Space.tap).clip(CircleShape).clickable(role = Role.Button) { onDraft(draft + e) }, contentAlignment = Alignment.Center) {
                    Text(e, style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
    }
}
