package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.crypto.EncryptionManager
import com.example.data.ReactionCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ترسال", appName)
    }

    @Test
    fun `aes gcm encryption roundtrip preserves arabic text`() {
        val key = EncryptionManager.generateConversationKeyBase64()
        val plaintext = "مرحباً بك في تطبيق ترسال المشفر 🔐"
        val ciphertext = EncryptionManager.encrypt(plaintext, key)
        assertNotEquals(plaintext, ciphertext)
        assertEquals(plaintext, EncryptionManager.decrypt(ciphertext, key))
    }

    @Test
    fun `reaction codec toggles emoji counts accurately`() {
        val added = ReactionCodec.toggleReaction("", "❤️")
        val decoded = ReactionCodec.decode(added)
        assertEquals(1, decoded.size)
        assertEquals("❤️", decoded.first().emoji)
        assertTrue(decoded.first().reactedByMe)

        val removed = ReactionCodec.toggleReaction(added, "❤️")
        assertTrue(ReactionCodec.decode(removed).isEmpty())
    }

    @Test
    fun `phone normalization strips formatting spaces and dashes`() {
        val raw = "+966 55-412 8901"
        assertEquals("+966554128901", com.example.data.ContactsSyncHelper.normalizePhone(raw))
    }
}
