package com.rimnova.rimpilot.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONArray
import org.json.JSONObject

data class StoredChatMessage(
    val id: String,
    val role: String,
    val content: String
)

/**
 * Optional encrypted conversation history. Only user and final assistant text is stored;
 * tool results and screen snapshots are deliberately excluded.
 */
class ConversationStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("rimpilot_history", Context.MODE_PRIVATE)

    @Synchronized
    fun load(): List<StoredChatMessage> {
        val ivValue = preferences.getString(KEY_IV, null) ?: return emptyList()
        val dataValue = preferences.getString(KEY_DATA, null) ?: return emptyList()
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(128, Base64.decode(ivValue, Base64.NO_WRAP))
            )
            val raw = String(cipher.doFinal(Base64.decode(dataValue, Base64.NO_WRAP)), StandardCharsets.UTF_8)
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val role = item.optString("role")
                    val content = item.optString("content")
                    if (role !in ALLOWED_ROLES || content.isBlank()) continue
                    add(
                        StoredChatMessage(
                            id = item.optString("id").ifBlank { "restored-$index" },
                            role = role,
                            content = content.take(MAX_MESSAGE_CHARS)
                        )
                    )
                }
            }.takeLast(MAX_MESSAGES)
        }.getOrElse {
            clear()
            emptyList()
        }
    }

    @Synchronized
    fun save(messages: List<StoredChatMessage>) {
        val json = JSONArray()
        messages.takeLast(MAX_MESSAGES)
            .filter { it.role in ALLOWED_ROLES && it.content.isNotBlank() }
            .forEach { message ->
                json.put(
                    JSONObject()
                        .put("id", message.id)
                        .put("role", message.role)
                        .put("content", message.content.take(MAX_MESSAGE_CHARS))
                )
            }

        if (json.length() == 0) {
            clear()
            return
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(json.toString().toByteArray(StandardCharsets.UTF_8))
        check(
            preferences.edit()
                .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .putString(KEY_DATA, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .commit()
        ) { "Could not save encrypted conversation history." }
    }

    @Synchronized
    fun clear() {
        preferences.edit().clear().commit()
        runCatching {
            val store = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
            if (store.containsAlias(ALIAS)) store.deleteEntry(ALIAS)
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val ALIAS = "com.rimnova.rimpilot.conversation.aes.v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_IV = "history_iv"
        const val KEY_DATA = "history_ciphertext"
        const val MAX_MESSAGES = 100
        const val MAX_MESSAGE_CHARS = 8_000
        val ALLOWED_ROLES = setOf("user", "assistant")
    }
}
