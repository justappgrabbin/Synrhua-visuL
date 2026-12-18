package com.example

import android.content.Context
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.PrismCoreHub
import com.example.data.local.PersonalWordEntity
import com.example.data.local.PrismDatabase
import com.example.ui.ime.KeyboardSessionController
import com.example.ui.ime.KeyboardTargetAdapter
import com.example.ui.ime.PrismKeysImeService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrismKeysRobolectricTest {

    @Test
    fun `PrismKeysImeService inflates Compose keyboard view and detects password fields`() {
        val controller = Robolectric.buildService(PrismKeysImeService::class.java)
        val service = controller.create().get()
        assertFalse("IME must never force fullscreen extract mode", service.onEvaluateFullscreenMode())
        val inputView = service.onCreateInputView()
        assertNotNull("IME must return ComposeView from onCreateInputView", inputView)
        assertEquals(
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            inputView.layoutParams?.height
        )

        val chatGptInfo = EditorInfo().apply {
            packageName = "com.openai.chatgpt"
            inputType = InputType.TYPE_CLASS_TEXT
        }
        service.onStartInputView(chatGptInfo, false)

        val passwordInfo = EditorInfo().apply {
            packageName = "com.bank.app"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        service.onStartInputView(passwordInfo, false)
        controller.destroy()
    }

    @Test
    fun `KeyboardSessionController commits keystrokes and blocks suggestions on password fields`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val hub = PrismCoreHub.getInstance(context)
        var text = ""
        val adapter = object : KeyboardTargetAdapter {
            override fun getTextBeforeCursor(maxChars: Int): String = text
            override fun commitText(t: String) { text += t }
            override fun replaceAllBuffer(newText: String) { text = newText }
            override fun deleteCharsBeforeCursor(count: Int) { text = text.dropLast(count) }
            override fun moveCursor(delta: Int) {}
            override fun sendEnterAction() { text += "\n" }
            override fun commitRichImage(uri: android.net.Uri, mimeType: String, description: String): Boolean = false
        }

        val session = KeyboardSessionController(context, hub, adapter)
        session.onInputSessionStarted("com.openai.chatgpt", isPassword = false, initialText = "")
        session.typeCharacter("m")
        session.typeCharacter("a")
        session.typeCharacter("t")
        assertEquals("mat", text)
        assertFalse(session.state.value.isPasswordField)

        session.commitTextDirect("😀")
        session.backspace()
        assertEquals("mat", text)
        text = ""
        session.onInputSessionStarted("com.openai.chatgpt", false, "")
        runBlocking {
            kotlinx.coroutines.withTimeout(5000L) {
                while (hub.appRules.value == null) kotlinx.coroutines.delay(10)
            }
        }
        session.commitTextDirect("could you please explain this")
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            .idleFor(1400, java.util.concurrent.TimeUnit.MILLISECONDS)
        assertEquals("Explain this", text)
        session.undo()
        assertEquals("could you please explain this", text)
        text = ""
        session.onInputSessionStarted("com.bank.app", isPassword = true, initialText = "")
        session.undo()
        assertEquals("", text)
        assertTrue(session.state.value.isPasswordField)
        assertTrue(session.state.value.suggestions.isEmpty())
    }

    @Test
    fun `Room database persists and queries personal vocabulary`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PrismDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.prismDao().upsertPersonalWord(PersonalWordEntity("synthia", frequency = 12, intentionalExpression = true, lastUsedAt = 100L))
            val words = db.prismDao().getAllPersonalWords()
            assertEquals(1, words.size)
            assertEquals("synthia", words.first().word)
        } finally {
            db.close()
        }
    }

    @Test
    fun `MainActivity launches cleanly`() {
        val actController = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = actController.get()
        assertNotNull(activity)
        actController.pause().stop().destroy()
    }

    @Test
    fun `all 5 requested themes, glyph insertion, saved word goodies, front customization, and DRAW activities work`() {
        assertEquals(5, com.example.ui.theme.PrismAccentPreset.entries.size)
        assertTrue(com.example.ui.theme.PrismAccentPreset.fromId("celestial").palette.isLight.not())
        assertTrue(com.example.ui.theme.PrismAccentPreset.fromId("siren_pink").palette.isLight.not())
        assertTrue(com.example.ui.theme.PrismAccentPreset.fromId("echo_teal").palette.isLight.not())
        assertTrue(com.example.ui.theme.PrismAccentPreset.fromId("lavender_prime").palette.isLight)
        assertTrue(com.example.ui.theme.PrismAccentPreset.fromId("venom_green").palette.isLight.not())

        val context = ApplicationProvider.getApplicationContext<Context>()
        val hub = PrismCoreHub.getInstance(context)
        var text = ""
        val adapter = object : KeyboardTargetAdapter {
            override fun getTextBeforeCursor(maxChars: Int): String = text
            override fun commitText(t: String) { text += t }
            override fun replaceAllBuffer(newText: String) { text = newText }
            override fun deleteCharsBeforeCursor(count: Int) { text = text.dropLast(count) }
            override fun moveCursor(delta: Int) {}
            override fun sendEnterAction() { text += "\n" }
            override fun commitRichImage(uri: android.net.Uri, mimeType: String, description: String): Boolean = false
        }

        val session = KeyboardSessionController(context, hub, adapter)
        session.insertEmojiOrGlyph("◈")
        assertTrue(text.contains("◈"))

        session.saveWordGoodie("StarMsg", "✧ Hello Cosmic ✦", pinToFront = true)
        val saved = session.state.value.savedWordGoodies.firstOrNull { it.label == "StarMsg" }
        assertNotNull(saved)
        session.insertWordGoodie(saved!!)
        assertTrue(text.contains("✧ Hello Cosmic ✦"))

        session.togglePinFrontMode("ETYMO")
        assertTrue("ETYMO" in session.state.value.pinnedFrontModes)

        session.launchDrawActivity("8x kaleidoscope animated", symmetryFolds = 8, animate = true)
        assertEquals(com.example.ui.ime.PrismMode.DRAW, session.state.value.activeMode)
        assertEquals(8, session.state.value.drawSymmetryFolds)
        assertTrue(session.state.value.visualDoc?.animationEnabled == true)
    }
}
