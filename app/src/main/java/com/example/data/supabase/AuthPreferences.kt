package com.example.data.supabase

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class UserSession(
    val isLoggedIn: Boolean = false,
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val accessToken: String = "",
    val refreshToken: String = "",
    val isOfflineMode: Boolean = false,
    val supabaseUrl: String = SupabaseConfig.DEFAULT_SUPABASE_URL,
    val supabaseAnonKey: String = SupabaseConfig.DEFAULT_SUPABASE_ANON_KEY
)

/**
 * Encrypts sensitive session tokens (JWT access & refresh tokens) using an
 * AES-256-GCM key stored inside the hardware-backed Android Keystore.
 */
private object KeystoreTokenCipher {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "sense_pro_auth_token_aes_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "enc_v1:"
    private const val IV_LENGTH_BYTES = 12
    private const val TAG_LENGTH_BITS = 128

    @Synchronized
    private fun getOrCreateKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.getOrNull()
    }

    fun encrypt(plainText: String): String {
        if (plainText.isBlank()) return ""
        val key = getOrCreateKey() ?: return ""
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault("")
    }

    fun decrypt(storedValue: String): String {
        if (storedValue.isBlank()) return ""
        if (!storedValue.startsWith(PREFIX)) {
            // Legacy unencrypted token stored before upgrade; caller will re-encrypt on save
            return storedValue
        }
        val key = getOrCreateKey() ?: return ""
        return runCatching {
            val combined = Base64.decode(storedValue.removePrefix(PREFIX), Base64.NO_WRAP)
            if (combined.size <= IV_LENGTH_BYTES) return@runCatching ""
            val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
            val cipherBytes = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun isEncrypted(storedValue: String): Boolean = storedValue.startsWith(PREFIX)
}

class AuthPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("sst_auth_prefs", Context.MODE_PRIVATE)

    private val _sessionFlow = MutableStateFlow(loadSession())
    val sessionFlow: StateFlow<UserSession> = _sessionFlow

    private fun readEncryptedToken(key: String): String {
        val raw = prefs.getString(key, "") ?: ""
        if (raw.isBlank()) return ""
        val decrypted = KeystoreTokenCipher.decrypt(raw)
        // Automatically migrate legacy plaintext tokens into encrypted format
        if (decrypted.isNotBlank() && !KeystoreTokenCipher.isEncrypted(raw)) {
            val encrypted = KeystoreTokenCipher.encrypt(decrypted)
            if (encrypted.isNotBlank()) {
                prefs.edit().putString(key, encrypted).apply()
            }
        }
        return decrypted
    }

    fun loadSession(): UserSession {
        val isLoggedIn = prefs.getBoolean("is_logged_in", false)
        val isOfflineMode = prefs.getBoolean("is_offline_mode", false)
        var userId = prefs.getString("user_id", "") ?: ""
        val userName = prefs.getString("user_name", "") ?: ""
        val userEmail = prefs.getString("user_email", "") ?: ""
        val accessToken = readEncryptedToken("access_token")
        val refreshToken = readEncryptedToken("refresh_token")

        // Always pin Supabase endpoint and public anon key to compile-time BuildConfig
        val supabaseUrl = SupabaseConfig.DEFAULT_SUPABASE_URL
        val supabaseAnonKey = SupabaseConfig.DEFAULT_SUPABASE_ANON_KEY

        if (userId.isEmpty() && isOfflineMode) {
            userId = UUID.randomUUID().toString()
            prefs.edit().putString("user_id", userId).apply()
        }

        // If online session lost both tokens (e.g., keystore reset), require fresh sign-in
        val effectiveLoggedIn = if (isLoggedIn && !isOfflineMode && accessToken.isBlank() && refreshToken.isBlank()) {
            false
        } else {
            isLoggedIn
        }

        return UserSession(
            isLoggedIn = effectiveLoggedIn,
            userId = userId,
            userName = userName,
            userEmail = userEmail,
            accessToken = accessToken,
            refreshToken = refreshToken,
            isOfflineMode = isOfflineMode,
            supabaseUrl = supabaseUrl,
            supabaseAnonKey = supabaseAnonKey
        )
    }

    fun saveSession(
        userId: String,
        userName: String,
        userEmail: String,
        accessToken: String,
        refreshToken: String,
        isOfflineMode: Boolean = false
    ) {
        val finalUserId = if (userId.isNotBlank()) userId else UUID.randomUUID().toString()
        val encryptedAccess = if (accessToken.isNotBlank()) KeystoreTokenCipher.encrypt(accessToken) else ""
        val encryptedRefresh = if (refreshToken.isNotBlank()) KeystoreTokenCipher.encrypt(refreshToken) else ""

        prefs.edit()
            .putBoolean("is_logged_in", true)
            .putBoolean("is_offline_mode", isOfflineMode)
            .putString("user_id", finalUserId)
            .putString("user_name", userName)
            .putString("user_email", userEmail)
            .putString("access_token", encryptedAccess)
            .putString("refresh_token", encryptedRefresh)
            .remove("supabase_url")
            .remove("supabase_anon_key")
            .apply()

        _sessionFlow.value = loadSession()
    }

    fun enableOfflineMode(guestName: String = "Usuário Local", guestEmail: String = "offline@priorizesst.com") {
        var localId = prefs.getString("user_id", "") ?: ""
        if (localId.isBlank()) {
            localId = UUID.randomUUID().toString()
        }

        prefs.edit()
            .putBoolean("is_logged_in", true)
            .putBoolean("is_offline_mode", true)
            .putString("user_id", localId)
            .putString("user_name", guestName)
            .putString("user_email", guestEmail)
            .remove("access_token")
            .remove("refresh_token")
            .apply()

        _sessionFlow.value = loadSession()
    }

    fun getLastDbOwnerId(): String {
        return prefs.getString("last_db_owner_id", "") ?: ""
    }

    fun setLastDbOwnerId(userId: String) {
        prefs.edit().putString("last_db_owner_id", userId).apply()
    }

    fun clearSession() {
        prefs.edit()
            .putBoolean("is_logged_in", false)
            .putBoolean("is_offline_mode", false)
            .remove("access_token")
            .remove("refresh_token")
            .remove("user_id")
            .remove("user_name")
            .remove("user_email")
            .remove("last_db_owner_id")
            .remove("supabase_url")
            .remove("supabase_anon_key")
            .apply()

        _sessionFlow.value = loadSession()
    }
}
