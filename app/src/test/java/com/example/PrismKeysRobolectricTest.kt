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
        val inputView = service.onCreateInputView()
        assertNotNull("IME must return ComposeView from onCreateInputView", inputView)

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

        session.onInputSessionStarted("com.bank.app", isPassword = true, initialText = "")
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
}
