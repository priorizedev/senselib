package com.example.data.supabase

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class AuthResult {
    data class Success(
        val userId: String,
        val userName: String,
        val userEmail: String,
        val accessToken: String,
        val refreshToken: String
    ) : AuthResult()

    data class Error(val message: String) : AuthResult()
}

class SupabaseAuthManager(
    private val authPreferences: AuthPreferences
) {
    companion object {
        private val refreshLock = Any()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun sanitizeHttpsUrl(rawUrl: String): String {
        val cleaned = rawUrl.trim().removeSurrounding("\"").removeSurrounding("'").removeSuffix("/")
        if (cleaned.isBlank()) return ""
        // Enforce HTTPS strictly; reject insecure HTTP endpoints
        if (cleaned.startsWith("http://", ignoreCase = true)) return ""
        return if (cleaned.startsWith("https://", ignoreCase = true)) cleaned else "https://$cleaned"
    }

    suspend fun signUp(email: String, password: String, nome: String): AuthResult = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeHttpsUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()

        if (baseUrl.isBlank() || anonKey.isBlank()) {
            return@withContext AuthResult.Error("URL HTTPS ou Anon Key do Supabase não configurados.")
        }

        try {
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
                put("data", JSONObject().apply {
                    put("nome", nome.trim())
                })
            }

            val request = Request.Builder()
                .url("$baseUrl/auth/v1/signup")
                .header("apikey", anonKey)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string() ?: ""

                if (!response.isSuccessful) {
                    val jsonErr = runCatching { JSONObject(bodyString) }.getOrNull()
                    val errorMsg = jsonErr?.optString("msg").takeIf { !it.isNullOrBlank() }
                        ?: jsonErr?.optString("error_description").takeIf { !it.isNullOrBlank() }
                        ?: jsonErr?.optString("message").takeIf { !it.isNullOrBlank() }
                        ?: "Falha no cadastro (HTTP ${response.code})"
                    return@withContext AuthResult.Error(errorMsg)
                }

                val json = JSONObject(bodyString)
                val userObj = json.optJSONObject("user") ?: json
                val userId = userObj.optString("id", "")
                val userEmail = userObj.optString("email", email)
                val metaData = userObj.optJSONObject("user_metadata")
                val userName = metaData?.optString("nome").takeIf { !it.isNullOrBlank() } ?: nome

                val accessToken = json.optString("access_token", "")
                val refreshToken = json.optString("refresh_token", "")

                // If email confirmation is required on Supabase, access_token will be empty initially
                if (accessToken.isNotEmpty() && userId.isNotBlank()) {
                    authPreferences.saveSession(
                        userId = userId,
                        userName = userName,
                        userEmail = userEmail,
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        isOfflineMode = false
                    )
                }

                AuthResult.Success(
                    userId = userId,
                    userName = userName,
                    userEmail = userEmail,
                    accessToken = accessToken,
                    refreshToken = refreshToken
                )
            }
        } catch (e: Exception) {
            AuthResult.Error("Erro de conexão com o servidor. Verifique sua internet.")
        }
    }

    suspend fun signIn(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeHttpsUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()

        if (baseUrl.isBlank() || anonKey.isBlank()) {
            return@withContext AuthResult.Error("URL HTTPS ou Anon Key do Supabase não configurados.")
        }

        try {
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }

            val request = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=password")
                .header("apikey", anonKey)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string() ?: ""

                if (!response.isSuccessful) {
                    val jsonErr = runCatching { JSONObject(bodyString) }.getOrNull()
                    val errorMsg = jsonErr?.optString("error_description").takeIf { !it.isNullOrBlank() }
                        ?: jsonErr?.optString("msg").takeIf { !it.isNullOrBlank() }
                        ?: jsonErr?.optString("message").takeIf { !it.isNullOrBlank() }
                        ?: "E-mail ou senha incorretos."
                    return@withContext AuthResult.Error(errorMsg)
                }

                val json = JSONObject(bodyString)
                val accessToken = json.getString("access_token")
                val refreshToken = json.optString("refresh_token", "")
                val userObj = json.getJSONObject("user")
                val userId = userObj.getString("id")
                val userEmail = userObj.optString("email", email)
                val metaData = userObj.optJSONObject("user_metadata")
                val userName = metaData?.optString("nome").takeIf { !it.isNullOrBlank() }
                    ?: metaData?.optString("name").takeIf { !it.isNullOrBlank() }
                    ?: userEmail.substringBefore("@")

                authPreferences.saveSession(
                    userId = userId,
                    userName = userName,
                    userEmail = userEmail,
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    isOfflineMode = false
                )

                AuthResult.Success(
                    userId = userId,
                    userName = userName,
                    userEmail = userEmail,
                    accessToken = accessToken,
                    refreshToken = refreshToken
                )
            }
        } catch (e: Exception) {
            AuthResult.Error("Erro de conexão com o servidor. Verifique sua internet.")
        }
    }

    /**
     * Thread-safe blocking refresh intended to be called from IO threads (including inside sync retries).
     */
    fun refreshTokenBlocking(): Boolean = synchronized(refreshLock) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeHttpsUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val refreshToken = session.refreshToken.trim()

        if (baseUrl.isBlank() || anonKey.isBlank() || refreshToken.isBlank()) {
            return@synchronized false
        }

        try {
            val payload = JSONObject().apply {
                put("refresh_token", refreshToken)
            }

            val request = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=refresh_token")
                .header("apikey", anonKey)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string() ?: ""

                if (response.isSuccessful) {
                    val json = JSONObject(bodyString)
                    val newAccessToken = json.optString("access_token", "")
                    val newRefreshToken = json.optString("refresh_token", refreshToken)
                    val userObj = json.optJSONObject("user")
                    val userId = userObj?.optString("id", session.userId) ?: session.userId
                    val userEmail = userObj?.optString("email", session.userEmail) ?: session.userEmail
                    val metaData = userObj?.optJSONObject("user_metadata")
                    val userName = metaData?.optString("nome").takeIf { !it.isNullOrBlank() } ?: session.userName

                    if (newAccessToken.isNotBlank()) {
                        authPreferences.saveSession(
                            userId = userId,
                            userName = userName,
                            userEmail = userEmail,
                            accessToken = newAccessToken,
                            refreshToken = newRefreshToken,
                            isOfflineMode = false
                        )
                        return@synchronized true
                    }
                }
            }
        } catch (_: Exception) {
            // Return false on network/parsing error
        }
        return@synchronized false
    }

    suspend fun refreshToken(): Boolean = withContext(Dispatchers.IO) {
        refreshTokenBlocking()
    }

    suspend fun fetchUserPlanInfo(userEmail: String): UserPlanInfo = withContext(Dispatchers.IO) {
        var session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeHttpsUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()

        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || session.userId.isBlank()) {
            return@withContext UserPlanInfo(email = userEmail)
        }

        // Require an authenticated user JWT — never fall back to anonKey
        if (session.accessToken.isBlank()) {
            if (refreshTokenBlocking()) {
                session = authPreferences.sessionFlow.value
            } else {
                return@withContext UserPlanInfo(userId = session.userId, email = userEmail)
            }
        }

        val encodedId = URLEncoder.encode(session.userId.trim(), "UTF-8")
        val url = "$baseUrl/rest/v1/usuarios?id=eq.$encodedId&select=id,email,is_premium,is_active,manual_override,plan_type,paid_amount,stripe_customer_id,stripe_subscription_id,billing_date,card_last4"

        for (attempt in 0..1) {
            val currentSession = authPreferences.sessionFlow.value
            val token = currentSession.accessToken.trim()
            if (token.isBlank()) break

            try {
                val request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()

                client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val bodyStr = resp.body?.string() ?: ""
                        val jsonArr = JSONArray(bodyStr)
                        if (jsonArr.length() > 0) {
                            val obj = jsonArr.getJSONObject(0)
                            return@withContext UserPlanInfo(
                                userId = obj.optString("id", currentSession.userId),
                                email = obj.optString("email", userEmail),
                                isPremium = obj.optBoolean("is_premium", false),
                                isActive = obj.optBoolean("is_active", false),
                                manualOverride = obj.optBoolean("manual_override", false),
                                planType = obj.optString("plan_type", "mensal"),
                                paidAmount = obj.optString("paid_amount", ""),
                                stripeCustomerId = obj.optString("stripe_customer_id", ""),
                                stripeSubscriptionId = obj.optString("stripe_subscription_id", ""),
                                billingDate = obj.optString("billing_date", ""),
                                cardLast4 = obj.optString("card_last4", "")
                            )
                        }
                        return@withContext UserPlanInfo(userId = currentSession.userId, email = userEmail)
                    } else if (resp.code == 401 && attempt == 0) {
                        if (!refreshTokenBlocking()) break
                    } else {
                        break
                    }
                }
            } catch (_: Exception) {
                break
            }
        }
        return@withContext UserPlanInfo(userId = session.userId, email = userEmail)
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeHttpsUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val token = session.accessToken.trim()

        // Best-effort server-side session revocation on Supabase Auth
        if (!session.isOfflineMode && baseUrl.isNotBlank() && anonKey.isNotBlank() && token.isNotBlank()) {
            runCatching {
                val request = Request.Builder()
                    .url("$baseUrl/auth/v1/logout")
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().close()
            }
        }
        authPreferences.clearSession()
    }
}
