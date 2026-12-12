package de.strix.marxversion

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.Matrix
import de.strix.marxversion.ui.MarxTheme
import de.strix.marxversion.ui.StammtischChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 🍺 D-100: public room · rules on top · hold stranger = report · hold own = delete · cool-down aftr send · closed room says so */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = android.app.Application::class)
class StammtischTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>(effectRule)
    private val now = System.currentTimeMillis()
    private val list = listOf(
        Matrix.Event("e1", "m.room.message", "@clara-ab12:scagent.de", "Clara", "buy cheap watches", now - 60_000, null),
        Matrix.Event("e2", "m.room.message", "@me", "Rosa", "hallo alle", now - 30_000, null),
    )
    private val reports = mutableListOf<String>()
    private val deletes = mutableListOf<String>()
    private var sends = 0
    private val blocks = mutableListOf<String>()

    private fun chat(closed: Boolean = false, l: List<Matrix.Event> = list, draft: String = "", blockOk: Boolean = true) = rule.setContent {
        MarxTheme(Lang.EN, null) {
            StammtischChat(l, me = "@me", writer = "Rosa", draft = draft, onDraft = {}, canSend = true, busy = false, failed = false,
                closed = closed, onSend = { sends++ }, onDelete = { deletes += it }, onReport = { id, done -> reports += id; done(true) }, onRefresh = {},
                onBlock = { u, done -> blocks += u; done(blockOk) })
        }
    }

    /** 🙈 D-105: hold stranger ➡ same dialog ➡ "Hide everything from Clara" = their user id (not th event, not th spoofable name) · no report sent */
    @Test fun holdStrangerCanHideThem() {
        chat()
        hold("buy cheap watches")
        rule.onNodeWithText("Hide everything from Clara", substring = true).performClick(); rule.waitForIdle()
        assertEquals(listOf("@clara-ab12:scagent.de"), blocks)
        assertTrue(reports.isEmpty())
        rule.onNodeWithText("Hidden. Show again", substring = true).assertExists()
        rule.onNodeWithText("Report this message?").assertDoesNotExist()
    }

    @Test fun hideFailureSaysSo() {
        chat(blockOk = false)
        hold("buy cheap watches")
        rule.onNodeWithText("Hide everything from", substring = true).performClick(); rule.waitForIdle()
        rule.onNodeWithText("Hiding didn't work", substring = true).assertExists()
    }
    private fun hold(t: String) = rule.onNodeWithText(t).performTouchInput { longClick() }

    @Test fun rulesShowAndStrangerHasRealId() {
        chat()
        rule.onNodeWithText("Public · every app reader", substring = true).assertExists()
        rule.onNodeWithText("clara-ab12", substring = true).assertExists()   // D-077
    }

    @Test fun holdStrangerReports_holdOwnDeletes() {
        chat()
        hold("buy cheap watches"); rule.onNodeWithText("Report").performClick(); rule.waitForIdle()
        assertEquals(listOf("e1"), reports)
        rule.onNodeWithText("Reported", substring = true).assertExists()
        hold("hallo alle"); rule.waitForIdle()
        assertEquals(listOf("e2"), deletes)
        assertEquals(listOf("e1"), reports)
    }

    @Test fun sendCoolsDown() {
        rule.mainClock.autoAdvance = false
        chat(draft = "hi")
        val send = { rule.onNodeWithTag("chatSend") }   // #618 ➤ icon btn (was a "Send" pill) · TalkBack still says "Send"
        rule.onNodeWithContentDescription("Send").assertExists()
        send().performClick(); rule.mainClock.advanceTimeBy(100); rule.waitForIdle()
        assertEquals(1, sends)
        send().assertIsNotEnabled()
        rule.mainClock.advanceTimeBy(Matrix.PUB_GAP_MS + 100); rule.waitForIdle()
        send().assertIsEnabled()
    }

    /** 😊 #618 Telegram-ish composer: emoji panel opens, a tap adds th emoji 2 th draft, ➤ greyed on blank */
    @Test fun emojiPanelAddsToDraft() {
        var draft by androidx.compose.runtime.mutableStateOf("")
        rule.setContent { MarxTheme(Lang.EN, null) { de.strix.marxversion.ui.ChatComposer(draft, { draft = it }, "Message …", {}) } }
        rule.onNodeWithTag("chatSend").assertIsNotEnabled()
        rule.onNodeWithTag("chatEmojiPanel").assertDoesNotExist()
        rule.onNodeWithContentDescription("Emoji").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("chatEmojiPanel").assertExists()
        rule.onNodeWithText("✊").performClick(); rule.waitForIdle()
        assertEquals("✊", draft)
        rule.onNodeWithTag("chatSend").assertIsEnabled()
    }

    @Test fun closedRoomSaysSo() {
        chat(closed = true, l = emptyList())
        rule.onNodeWithText("Can't reach the common room", substring = true).assertExists()
        rule.onNodeWithText("Quiet here", substring = true).assertDoesNotExist()
    }

    @Test fun emptyOpenRoomInvites() {
        chat(l = emptyList())
        rule.onNodeWithText("Quiet here", substring = true).assertExists()
        rule.onNodeWithText("Can't reach", substring = true).assertDoesNotExist()
    }

    @Test fun throttleIsUnderDraupnirsFloodLine() {
        assertFalse(Matrix.pubMayPost(10_000, 6_000))
        assertTrue(Matrix.pubMayPost(11_000, 6_000))
        assertTrue(60_000 / Matrix.PUB_GAP_MS < 15)   // chat_mod.md § 🚦: app ≤ 12 / min < Draupnir N 15
    }
}
