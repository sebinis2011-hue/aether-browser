package org.aether.browser.persistence

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SavedTabState(
    val id: Long,
    val serializedSessionState: String?
)

data class SavedBrowserState(
    val tabs: List<SavedTabState>,
    val activeTabId: Long?
)

/**
 * Stores the small tab index in private app preferences and encrypts GeckoSession
 * state with an Android Keystore AES-GCM key before writing it to disk.
 *
 * Gecko session state may contain form data, so it must not be written as
 * plaintext. The store is local-only and is excluded from Android backup by
 * the application manifest.
 */
class BrowserStateStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun load(): SavedBrowserState {
        val ids = preferences.getString(KEY_TAB_IDS, "")
            .orEmpty()
            .split(',')
            .mapNotNull { it.toLongOrNull() }
            .distinct()

        val tabs = ids.map { id ->
            val encrypted = preferences.getString(sessionKey(id), null)
            val state = encrypted?.let { decrypt(it, id) }
            if (encrypted != null && state == null) {
                preferences.edit().remove(sessionKey(id)).apply()
            }
            SavedTabState(id, state)
        }

        val activeId = preferences.getString(KEY_ACTIVE_TAB_ID, null)
            ?.toLongOrNull()
            ?.takeIf { id -> tabs.any { it.id == id } }

        return SavedBrowserState(tabs, activeId)
    }

    @Synchronized
    fun saveTabIndex(tabs: List<SavedTabState>, activeTabId: Long?) {
        val ids = tabs.map { it.id }.distinct()
        val validKeys = ids.map(::sessionKey).toSet()
        val editor = preferences.edit()
            .putString(KEY_TAB_IDS, ids.joinToString(","))
            .putString(KEY_ACTIVE_TAB_ID, activeTabId?.takeIf(ids::contains)?.toString())

        preferences.all.keys
            .filter { it.startsWith(SESSION_PREFIX) && it !in validKeys }
            .forEach(editor::remove)

        tabs.forEach { tab ->
            val state = tab.serializedSessionState
            if (state != null) {
                encrypt(state, tab.id)?.let { editor.putString(sessionKey(tab.id), it) }
            }
        }
        editor.apply()
    }

    @Synchronized
    fun saveSessionState(tabId: Long, serializedState: String) {
        if (serializedState.length > MAX_STATE_CHARS) return
        val encrypted = encrypt(serializedState, tabId) ?: return
        preferences.edit().putString(sessionKey(tabId), encrypted).apply()
    }

    @Synchronized
    fun removeTab(tabId: Long) {
        val ids = preferences.getString(KEY_TAB_IDS, "")
            .orEmpty()
            .split(',')
            .mapNotNull { it.toLongOrNull() }
            .filterNot { it == tabId }
        val activeId = preferences.getString(KEY_ACTIVE_TAB_ID, null)
            ?.toLongOrNull()
            ?.takeIf(ids::contains)

        preferences.edit()
            .putString(KEY_TAB_IDS, ids.joinToString(","))
            .putString(KEY_ACTIVE_TAB_ID, activeId?.toString())
            .remove(sessionKey(tabId))
            .apply()
    }

    @Synchronized
    fun clear() {
        preferences.edit().clear().apply()
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private fun encrypt(value: String, tabId: Long): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        cipher.updateAAD(tabId.toString().toByteArray(StandardCharsets.UTF_8))
        val ciphertext = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        val payload = ByteBuffer.allocate(cipher.iv.size + ciphertext.size)
            .put(cipher.iv)
            .put(ciphertext)
            .array()
        VERSION_PREFIX + Base64.encodeToString(payload, Base64.NO_WRAP)
    }.getOrNull()

    private fun decrypt(value: String, tabId: Long): String? = runCatching {
        require(value.startsWith(VERSION_PREFIX))
        val payload = Base64.decode(value.removePrefix(VERSION_PREFIX), Base64.NO_WRAP)
        require(payload.size > GCM_IV_BYTES)
        val iv = ByteArray(GCM_IV_BYTES)
        val ciphertext = ByteArray(payload.size - GCM_IV_BYTES)
        ByteBuffer.wrap(payload).get(iv).get(ciphertext)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateKey(),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        cipher.updateAAD(tabId.toString().toByteArray(StandardCharsets.UTF_8))
        String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }.getOrNull()

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun sessionKey(tabId: Long) = SESSION_PREFIX + tabId

    private companion object {
        const val PREFERENCES_NAME = "aether_browser_state"
        const val KEY_TAB_IDS = "tab_ids"
        const val KEY_ACTIVE_TAB_ID = "active_tab_id"
        const val SESSION_PREFIX = "session_state_"
        const val KEY_ALIAS = "org.aether.browser.session-state.v1"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val VERSION_PREFIX = "v1:"
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
        const val MAX_STATE_CHARS = 1_000_000
    }
}
