package com.example.data.supabase

import android.util.Log
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SyncLog(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val trigger: String,
    val status: String,
    val details: String
)

sealed class SyncStatus {
    object Idle : SyncStatus()
    object Syncing : SyncStatus()
    data class Success(val message: String) : SyncStatus()
    data class Error(val message: String) : SyncStatus()
}

class SupabaseSyncManager(
    private val sstDao: SstDao,
    private val authPreferences: AuthPreferences
) {
    private val authManager = SupabaseAuthManager(authPreferences)

    private val _syncLogs = MutableStateFlow<List<SyncLog>>(emptyList())
    val syncLogs: StateFlow<List<SyncLog>> = _syncLogs.asStateFlow()

    fun addLog(trigger: String, status: String, details: String) {
        val dateStr = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        val log = SyncLog(timestamp = dateStr, trigger = trigger, status = status, details = details)
        _syncLogs.value = listOf(log) + _syncLogs.value.take(99)
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun formatThrowableMessage(e: Throwable): String {
        val msg = e.localizedMessage ?: e.message ?: ""
        return when {
            e is java.net.UnknownHostException || msg.contains("Unable to resolve host", ignoreCase = true) || msg.contains("No address associated with hostname", ignoreCase = true) ->
                "Sem conexão com a internet ou servidor Supabase indisponível"
            e is java.net.SocketTimeoutException || msg.contains("timeout", ignoreCase = true) ->
                "Tempo limite de conexão esgotado"
            e is java.net.ConnectException || msg.contains("Failed to connect", ignoreCase = true) ->
                "Falha ao conectar ao servidor Supabase"
            msg.isNotBlank() -> msg
            else -> "Erro de conexão de rede"
        }
    }

    private fun sanitizeUrl(rawUrl: String): String {
        val cleaned = rawUrl.trim().removeSurrounding("\"").removeSurrounding("'").removeSuffix("/")
        if (cleaned.isBlank()) return ""
        // Enforce HTTPS strictly — reject cleartext HTTP URLs
        if (cleaned.startsWith("http://", ignoreCase = true)) return ""
        return if (cleaned.startsWith("https://", ignoreCase = true)) cleaned else "https://$cleaned"
    }

    /**
     * Resolves a valid authenticated Bearer header using the user's JWT.
     * Refreshes the token if empty; NEVER falls back to the public anon key.
     */
    private fun resolveAuthenticatedHeader(): String? {
        var session = authPreferences.sessionFlow.value
        if (session.isOfflineMode) return null
        if (session.accessToken.isBlank()) {
            if (authManager.refreshTokenBlocking()) {
                session = authPreferences.sessionFlow.value
            }
        }
        val token = session.accessToken.trim()
        return if (token.isNotBlank()) "Bearer $token" else null
    }

    /**
     * Refreshes the user JWT after an HTTP 401 response and returns the new Bearer header,
     * or null if refresh fails (never downgrading to anon key).
     */
    private fun refreshHeaderAfterUnauthorized(): String? {
        if (!authManager.refreshTokenBlocking()) return null
        val freshToken = authPreferences.sessionFlow.value.accessToken.trim()
        return if (freshToken.isNotBlank()) "Bearer $freshToken" else null
    }

    private fun ensureValidUuid(idStr: String): String {
        val trimmed = idStr.trim()
        if (trimmed.isBlank() || trimmed == "null") return UUID.randomUUID().toString()
        return try {
            UUID.fromString(trimmed).toString()
        } catch (e: Exception) {
            UUID.nameUUIDFromBytes(trimmed.toByteArray(Charsets.UTF_8)).toString()
        }
    }

    private fun getTodayDate(): String {
        return try {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        } catch (e: Exception) {
            "2026-01-01"
        }
    }

    private fun toSupabaseDate(raw: String, defaultToToday: Boolean = false): Any {
        var trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed == "null") {
            return if (defaultToToday) getTodayDate() else JSONObject.NULL
        }
        if (trimmed.contains("T")) trimmed = trimmed.substringBefore("T").trim()
        if (trimmed.contains(" ")) trimmed = trimmed.substringBefore(" ").trim()
        if (trimmed.contains("/")) {
            val parts = trimmed.split("/")
            if (parts.size == 3) {
                val d = parts[0].padStart(2, '0')
                val m = parts[1].padStart(2, '0')
                val y = parts[2]
                if (y.length == 4) return "$y-$m-$d"
            }
        }
        if (trimmed.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
            return trimmed
        }
        return if (defaultToToday) getTodayDate() else JSONObject.NULL
    }

    private fun fromSupabaseDate(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed == "null") return ""
        val cleanDate = if (trimmed.contains("T")) trimmed.substringBefore("T") else trimmed
        if (cleanDate.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
            val parts = cleanDate.split("-")
            return "${parts[2]}/${parts[1]}/${parts[0]}"
        }
        return cleanDate
    }

    private fun tryPostBatch(
        url: String,
        bodyStr: String,
        anonKey: String,
        authHeader: String,
        useMergeDuplicates: Boolean,
        lastError: StringBuilder? = null
    ): Boolean {
        var currentHeader = authHeader
        for (attempt in 0..1) {
            try {
                val builder = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", currentHeader)
                    .header("Content-Type", "application/json")
                if (useMergeDuplicates) {
                    builder.header("Prefer", "resolution=merge-duplicates,return=representation")
                } else {
                    builder.header("Prefer", "return=representation")
                }
                val req = builder.post(bodyStr.toRequestBody(jsonMediaType)).build()
                client.newCall(req).execute().use { resp ->
                    val err = resp.body?.string() ?: ""
                    if (resp.isSuccessful) {
                        return true
                    } else if (resp.code == 401 && attempt == 0) {
                        val refreshedHeader = refreshHeaderAfterUnauthorized()
                        if (refreshedHeader != null) {
                            currentHeader = refreshedHeader
                        } else {
                            lastError?.let {
                                if (it.isNotEmpty()) it.append("\n")
                                it.append("Sessão expirada (HTTP 401). Faça login novamente.")
                            }
                            return false
                        }
                    } else {
                        lastError?.let {
                            if (it.isNotEmpty()) it.append("\n")
                            it.append("[HTTP ${resp.code}]: $err")
                        }
                        return false
                    }
                }
            } catch (e: Exception) {
                lastError?.let {
                    if (it.isNotEmpty()) it.append("\n")
                    it.append("Exceção: ${formatThrowableMessage(e)}")
                }
                return false
            }
        }
        return false
    }

    private fun executePatch(
        url: String,
        bodyStr: String,
        anonKey: String,
        authHeader: String,
        lastError: StringBuilder? = null
    ): Boolean {
        var currentHeader = authHeader
        for (attempt in 0..1) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", currentHeader)
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .patch(bodyStr.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string() ?: ""
                    if (resp.isSuccessful) {
                        if (resp.code == 204 || (body.isNotBlank() && body != "[]")) {
                            return true
                        } else {
                            return false
                        }
                    } else if (resp.code == 401 && attempt == 0) {
                        val refreshedHeader = refreshHeaderAfterUnauthorized()
                        if (refreshedHeader != null) {
                            currentHeader = refreshedHeader
                        } else {
                            lastError?.let {
                                if (it.isNotEmpty()) it.append("\n")
                                it.append("Sessão expirada no PATCH (HTTP 401). Faça login novamente.")
                            }
                            return false
                        }
                    } else {
                        lastError?.let {
                            if (it.isNotEmpty()) it.append("\n")
                            it.append("[PATCH HTTP ${resp.code}]: $body")
                        }
                        return false
                    }
                }
            } catch (e: Exception) {
                lastError?.let {
                    if (it.isNotEmpty()) it.append("\n")
                    it.append("Exceção PATCH: ${formatThrowableMessage(e)}")
                }
                return false
            }
        }
        return false
    }

    private fun tryPostOrPatchItem(
        baseUrl: String,
        endpoint: String,
        item: JSONObject,
        anonKey: String,
        authHeader: String,
        lastError: StringBuilder? = null
    ): Boolean {
        if (endpoint == "collaborators") {
            item.remove("collaborator_id")
        }

        val id = item.optString("id", "")
        val itemStr = item.toString()

        val patchPayloadObj = JSONObject(item.toString()).apply {
            remove("id")
            remove("collaborator_id")
            remove("user_id")
        }
        val patchPayloadStr = patchPayloadObj.toString()

        // 1. Try PATCH by primary key ID if present FIRST (to avoid duplicate inserts on update)
        if (id.isNotBlank()) {
            if (executePatch("$baseUrl/rest/v1/$endpoint?id=eq.$id", patchPayloadStr, anonKey, authHeader, lastError)) return true
        }

        // 2. For collaborators: try PATCH by user_id & cpf OR user_id & name if available
        if (endpoint == "collaborators") {
            val userIdVal = item.optString("user_id", "")
            val cpfVal = item.optString("cpf", "").trim()
            val nameVal = item.optString("name", item.optString("nome", "")).trim()

            if (userIdVal.isNotBlank() && cpfVal.isNotBlank() && cpfVal != "000.000.000-00") {
                if (executePatch("$baseUrl/rest/v1/collaborators?user_id=eq.$userIdVal&cpf=eq.$cpfVal", patchPayloadStr, anonKey, authHeader, lastError)) return true
            }
            if (userIdVal.isNotBlank() && nameVal.isNotBlank() && nameVal.lowercase() != "colaborador") {
                try {
                    val encodedName = java.net.URLEncoder.encode(nameVal, "UTF-8")
                    if (executePatch("$baseUrl/rest/v1/collaborators?user_id=eq.$userIdVal&name=eq.$encodedName", patchPayloadStr, anonKey, authHeader, lastError)) return true
                } catch (e: Exception) {}
            }
        }

        // 3. Try POST with on_conflict=id
        if (id.isNotBlank()) {
            if (tryPostBatch("$baseUrl/rest/v1/$endpoint?on_conflict=id", itemStr, anonKey, authHeader, true, lastError)) return true
        }

        // 4. Try POST with resolution=merge-duplicates if id is present to prevent creating duplicate records
        if (id.isNotBlank()) {
            if (tryPostBatch("$baseUrl/rest/v1/$endpoint", itemStr, anonKey, authHeader, true, lastError)) return true
        } else {
            if (tryPostBatch("$baseUrl/rest/v1/$endpoint", itemStr, anonKey, authHeader, false, lastError)) return true
        }

        return false
    }

    private fun postSingleItemWithFallback(
        baseUrl: String,
        endpoint: String,
        item: JSONObject,
        anonKey: String,
        authHeader: String,
        lastError: StringBuilder? = null
    ): Boolean {
        // Attempt 1: Full item
        if (tryPostOrPatchItem(baseUrl, endpoint, item, anonKey, authHeader, lastError)) return true

        // For collaborators (or items with primary key IDs), NEVER strip IDs to avoid creating duplicates!
        if (endpoint == "collaborators" || item.has("collaborator_id")) {
            val copyCleaned = JSONObject(item.toString())
            copyCleaned.remove("gender")
            copyCleaned.remove("sexo")
            copyCleaned.remove("birth_date")
            copyCleaned.remove("data_nascimento")
            copyCleaned.remove("registration")
            copyCleaned.remove("matricula")
            copyCleaned.remove("sector")
            copyCleaned.remove("setor")
            if (tryPostOrPatchItem(baseUrl, endpoint, copyCleaned, anonKey, authHeader, lastError)) return true
            return false
        }

        // Attempt 2: Without primary key IDs
        val copyNoId = JSONObject(item.toString())
        copyNoId.remove("collaborator_id")
        copyNoId.remove("id")
        if (tryPostOrPatchItem(baseUrl, endpoint, copyNoId, anonKey, authHeader, lastError)) return true

        // Attempt 3: Without optional fields
        val copyNoOptional = JSONObject(copyNoId.toString())
        copyNoOptional.remove("gender")
        copyNoOptional.remove("sexo")
        copyNoOptional.remove("birth_date")
        copyNoOptional.remove("data_nascimento")
        copyNoOptional.remove("registration")
        copyNoOptional.remove("matricula")
        copyNoOptional.remove("sector")
        copyNoOptional.remove("setor")
        if (tryPostOrPatchItem(baseUrl, endpoint, copyNoOptional, anonKey, authHeader, lastError)) return true

        // Attempt 4: Minimal fields
        val minimal = JSONObject().apply {
            val userId = item.optString("user_id", "")
            if (userId.isNotBlank()) put("user_id", userId)

            val compIdObj = if (item.has("company_id") && !item.isNull("company_id")) item.get("company_id") else item.opt("empresa_id")
            if (compIdObj != null && compIdObj != JSONObject.NULL) put("company_id", compIdObj)

            val name = if (item.has("name")) item.optString("name", "") else item.optString("nome", "")
            if (name.isNotBlank()) put("name", name)

            val role = if (item.has("role")) item.optString("role", "") else item.optString("cargo", "")
            if (role.isNotBlank()) put("role", role)

            val cpf = item.optString("cpf", "")
            if (cpf.isNotBlank()) put("cpf", cpf)

            val phone = if (item.has("phone")) item.optString("phone", "") else item.optString("telefone", "")
            if (phone.isNotBlank()) put("phone", phone)

            val admDate = item.opt("admission_date") ?: item.opt("data_admissao")
            if (admDate != null && admDate != JSONObject.NULL) put("admission_date", admDate)

            put("status", item.optString("status", "Ativo"))
        }
        if (tryPostOrPatchItem(baseUrl, endpoint, minimal, anonKey, authHeader, lastError)) return true

        return false
    }

    private fun postArrayWithFallback(
        baseUrl: String,
        endpoint: String,
        array: JSONArray,
        anonKey: String,
        authHeader: String,
        syncErrors: MutableList<String>,
        tag: String
    ) {
        if (array.length() == 0) return

        if (endpoint == "collaborators") {
            for (i in 0 until array.length()) {
                array.getJSONObject(i).remove("collaborator_id")
            }
        }

        val pkParam = "id"
        val batchError = StringBuilder()

        // 1. Batch POST with on_conflict
        if (tryPostBatch("$baseUrl/rest/v1/$endpoint?on_conflict=$pkParam", array.toString(), anonKey, authHeader, true, batchError)) return

        // 2. Batch POST without query param
        if (tryPostBatch("$baseUrl/rest/v1/$endpoint", array.toString(), anonKey, authHeader, false, batchError)) return

        // 3. Item-by-item fallback
        var itemSuccesses = 0
        val singleLastError = StringBuilder()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            if (postSingleItemWithFallback(baseUrl, endpoint, item, anonKey, authHeader, singleLastError)) {
                itemSuccesses++
            }
        }
        if (itemSuccesses < array.length()) {
            val errDetail = if (singleLastError.isNotEmpty()) singleLastError.toString() else batchError.toString()
            syncErrors.add("Tabela '$tag': $itemSuccesses/${array.length()} enviados. Resposta do Supabase:\n$errDetail")
        }
    }

    private fun getArrayWithFallback(
        baseUrl: String,
        endpoint: String,
        userId: String,
        anonKey: String,
        authHeader: String
    ): JSONArray {
        fun executeGet(url: String, header: String): Pair<Int, String> {
            val req = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", header)
                .get()
                .build()
            return try {
                client.newCall(req).execute().use { resp ->
                    Pair(resp.code, resp.body?.string() ?: "")
                }
            } catch (e: Exception) {
                Pair(500, "")
            }
        }

        var header = authHeader
        val encodedUserId = java.net.URLEncoder.encode(userId, "UTF-8")
        val url = "$baseUrl/rest/v1/$endpoint?user_id=eq.$encodedUserId&select=*"
        var (code, body) = executeGet(url, header)

        if (code == 401) {
            val refreshed = refreshHeaderAfterUnauthorized()
            if (refreshed != null) {
                header = refreshed
                val retry = executeGet(url, header)
                code = retry.first
                body = retry.second
            }
        }

        fun filterByUserId(rawJson: String): JSONArray {
            return runCatching {
                val rawArr = JSONArray(rawJson)
                val filtered = JSONArray()
                for (i in 0 until rawArr.length()) {
                    val obj = rawArr.getJSONObject(i)
                    val itemUserId = obj.optString("user_id", "").trim()
                    // Strict tenant isolation: only accept rows explicitly owned by userId
                    if (itemUserId == userId) {
                        filtered.put(obj)
                    }
                }
                filtered
            }.getOrDefault(JSONArray())
        }

        if (code in 200..299 && body.isNotBlank()) {
            return filterByUserId(body)
        }

        return JSONArray()
    }

    private suspend fun getValidCompanyId(rawCompId: String): String {
        val trimmed = rawCompId.trim()
        if (trimmed.isBlank() || trimmed == "0" || trimmed == "null") {
            return sstDao.getAllCompaniesList().firstOrNull()?.companyId ?: ""
        }
        val uuidCompId = ensureValidUuid(trimmed)
        val existingComp = sstDao.getCompanyById(uuidCompId)
        if (existingComp != null) return uuidCompId
        val allComps = sstDao.getAllCompaniesList()
        return allComps.firstOrNull()?.companyId ?: uuidCompId
    }

    suspend fun cleanupDuplicateCollaborators() {
        runCatching {
            val all = sstDao.getAllCollaboratorsList()
            if (all.isEmpty()) return

            // 1. Delete dummy "Colaborador" placeholders if at least one real named collaborator exists
            val realCols = all.filter { it.name.trim().lowercase() != "colaborador" && it.name.isNotBlank() }
            if (realCols.isNotEmpty()) {
                val dummies = all.filter { it.name.trim().lowercase() == "colaborador" || it.name.isBlank() }
                dummies.forEach { dummy ->
                    sstDao.deleteCollaboratorById(dummy.collaboratorId)
                }
            }

            var currentCols = sstDao.getAllCollaboratorsList()

            // 2. Group by valid CPF
            val groupedByCpf = currentCols.filter { it.cpf.isNotBlank() && it.cpf != "000.000.000-00" }
                .groupBy { it.cpf.trim() }

            groupedByCpf.values.filter { it.size > 1 }.forEach { group ->
                val best = group.maxByOrNull { col ->
                    var score = 0
                    if (col.name.trim().lowercase() != "colaborador") score += 10
                    if (col.phone.isNotBlank()) score += 2
                    if (col.sector.isNotBlank()) score += 2
                    if (col.role.isNotBlank() && col.role != "Geral") score += 2
                    score
                } ?: group.first()

                group.filter { it.collaboratorId != best.collaboratorId }.forEach { dup ->
                    sstDao.updateOccurrencesCollaboratorId(dup.collaboratorId, best.collaboratorId)
                    sstDao.updateCollaboratorTrainingsCollaboratorId(dup.collaboratorId, best.collaboratorId)
                    sstDao.updateEpiDeliveriesCollaboratorId(dup.collaboratorId, best.collaboratorId)
                    sstDao.updateAsosCollaboratorId(dup.collaboratorId, best.collaboratorId)
                    sstDao.deleteCollaboratorById(dup.collaboratorId)
                }
            }

            currentCols = sstDao.getAllCollaboratorsList()

            // 3. Group by normalized Name
            val groupedByName = currentCols.filter { it.name.isNotBlank() && it.name.trim().lowercase() != "colaborador" }
                .groupBy { it.name.trim().lowercase() }

            groupedByName.values.filter { it.size > 1 }.forEach { group ->
                val best = group.maxByOrNull { col ->
                    var score = 0
                    if (col.cpf.isNotBlank() && col.cpf != "000.000.000-00") score += 10
                    if (col.phone.isNotBlank()) score += 2
                    if (col.sector.isNotBlank()) score += 2
                    if (col.role.isNotBlank() && col.role != "Geral") score += 2
                    score
                } ?: group.first()

                group.filter { it.collaboratorId != best.collaboratorId }.forEach { dup ->
                    sstDao.updateOccurrencesCollaboratorId(dup.collaboratorId, best.collaboratorId)
                    sstDao.updateCollaboratorTrainingsCollaboratorId(dup.collaboratorId, best.collaboratorId)
                    sstDao.updateEpiDeliveriesCollaboratorId(dup.collaboratorId, best.collaboratorId)
                    sstDao.updateAsosCollaboratorId(dup.collaboratorId, best.collaboratorId)
                    sstDao.deleteCollaboratorById(dup.collaboratorId)
                }
            }
        }
    }

    private suspend fun ensureCollaboratorExists(rawCollabId: String, companyId: String): String {
        val trimmed = rawCollabId.trim()
        if (trimmed.isBlank() || trimmed == "0" || trimmed == "null") return ""
        val uuidCollabId = ensureValidUuid(trimmed)
        val existing = sstDao.getCollaboratorById(uuidCollabId)
        if (existing != null) return uuidCollabId

        val allLocalCols = sstDao.getAllCollaboratorsList()
        val validCompId = getValidCompanyId(companyId)

        val matchById = allLocalCols.find { it.collaboratorId == trimmed || it.collaboratorId == uuidCollabId }
        if (matchById != null) return matchById.collaboratorId

        return uuidCollabId
    }

    private suspend fun ensureTrainingExists(rawTrainingId: String, companyId: String): String {
        val uuidTrId = ensureValidUuid(rawTrainingId)
        val existing = sstDao.getTrainingById(uuidTrId)
        if (existing != null) return uuidTrId

        val allLocal = sstDao.getAllTrainingsList()
        val validCompId = getValidCompanyId(companyId)

        val match = allLocal.find { it.companyId == validCompId } ?: allLocal.firstOrNull()
        return match?.trainingId ?: uuidTrId
    }

    private suspend fun ensureEpiExists(rawEpiId: String, companyId: String): String {
        val uuidEpiId = ensureValidUuid(rawEpiId)
        val existing = sstDao.getEpiById(uuidEpiId)
        if (existing != null) return uuidEpiId

        val allLocal = sstDao.getAllEpisList()
        val validCompId = getValidCompanyId(companyId)

        val match = allLocal.find { it.companyId == validCompId } ?: allLocal.firstOrNull()
        return match?.epiId ?: uuidEpiId
    }

    suspend fun pushCompanies(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        cleanupDuplicateCompanies()
        val localCompanies = sstDao.getAllCompaniesList()
        runCatching {
            if (localCompanies.isNotEmpty()) {
                val compArray = JSONArray()
                localCompanies.forEach { c ->
                    compArray.put(JSONObject().apply {
                        put("id", ensureValidUuid(c.companyId))
                        put("user_id", userId)
                        put("name", c.name)
                        put("cnpj", c.cnpj)
                        put("address", c.address)
                        put("sector", c.sector)
                        put("contact", c.contact)
                        put("corporate_reason", c.corporateReason)
                        put("cnae_primary", c.cnaePrimary)
                        put("cnae_secondary", c.cnaeSecondary)
                        put("risk_level", c.riskLevel)
                        put("contract_status", c.contractStatus)
                        put("creation_time", c.creationTime)
                        put("is_favorite", c.isFavorite)
                    })
                }
                postArrayWithFallback(baseUrl, "companies", compArray, anonKey, authHeader, syncErrors, "companies")
            }
        }.onFailure { syncErrors.add("push companies: ${formatThrowableMessage(it)}") }
    }

    suspend fun pullCompanies(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "companies", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Company>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val itemUserId = item.optString("user_id", "").trim()
                if (itemUserId.isNotBlank() && itemUserId != userId) {
                    continue
                }
                val compId = ensureValidUuid(item.optString("id", ""))
                val name = item.optString("name", item.optString("razao_social", "")).ifBlank { "Empresa" }.trim()
                val cnpj = item.optString("cnpj", "").trim()

                if (name.isBlank() || compId.isBlank()) continue

                listToInsert.add(
                    Company(
                        companyId = compId,
                        name = name,
                        cnpj = cnpj,
                        address = item.optString("address", item.optString("endereco", "")),
                        sector = item.optString("sector", item.optString("setor", "")),
                        contact = item.optString("contact", item.optString("telefone", "")),
                        corporateReason = item.optString("corporate_reason", ""),
                        cnaePrimary = item.optString("cnae_primary", ""),
                        cnaeSecondary = item.optString("cnae_secondary", ""),
                        riskLevel = item.optString("risk_level", ""),
                        contractStatus = item.optString("contract_status", "Ativo"),
                        creationTime = item.optLong("creation_time", System.currentTimeMillis()),
                        isFavorite = item.optBoolean("is_favorite", false)
                    )
                )
            }
            listToInsert.forEach { sstDao.insertCompany(it) }
            cleanupDuplicateCompanies()
        }.onFailure { syncErrors.add("pull companies: ${formatThrowableMessage(it)}") }
    }

    suspend fun pushCollaborators(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        val localCollaborators = sstDao.getAllCollaboratorsList()
        runCatching {
            if (localCollaborators.isNotEmpty()) {
                val array = JSONArray()
                localCollaborators.forEach { col ->
                    val validCollabId = ensureValidUuid(col.collaboratorId)
                    val validCompanyId = ensureValidUuid(col.companyId)
                    val validUserId = ensureValidUuid(userId)

                    array.put(JSONObject().apply {
                        put("id", validCollabId)
                        put("user_id", validUserId)
                        put("company_id", if (validCompanyId.isNotBlank()) validCompanyId else JSONObject.NULL)
                        put("name", col.name.ifBlank { "Colaborador" })
                        put("role", col.role.ifBlank { "Geral" })
                        put("cpf", col.cpf.replace("000.000.000-00", ""))
                        put("phone", col.phone.ifBlank { "-" })
                        put("admission_date", toSupabaseDate(col.admissionDate, defaultToToday = true))
                        put("status", col.status.ifBlank { "Ativo" })
                        put("gender", col.gender)
                        put("birth_date", toSupabaseDate(col.birthDate, defaultToToday = false))
                        put("registration", col.registration)
                        put("sector", col.sector)
                    })
                }
                postArrayWithFallback(baseUrl, "collaborators", array, anonKey, authHeader, syncErrors, "collaborators")
            }
        }.onFailure { syncErrors.add("push collaborators: ${formatThrowableMessage(it)}") }
    }

    suspend fun pullCollaborators(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "collaborators", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Collaborator>()

            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val itemUserId = item.optString("user_id", "").trim()
                if (itemUserId.isNotBlank() && itemUserId != userId) {
                    continue
                }
                val idStr = if (item.has("collaborator_id") && !item.isNull("collaborator_id")) {
                    item.optString("collaborator_id")
                } else {
                    item.optString("id", "")
                }
                val companyIdStr = if (item.has("company_id") && !item.isNull("company_id")) {
                    item.optString("company_id")
                } else {
                    item.optString("empresa_id", "")
                }
                val colIdUuid = ensureValidUuid(idStr)
                if (colIdUuid.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyIdStr)
                    val cpfVal = item.optString("cpf", "").trim()
                    val nameVal = (if (item.has("name")) item.optString("name", "") else item.optString("nome", "")).trim()

                    val col = Collaborator(
                        collaboratorId = colIdUuid,
                        companyId = finalCompId,
                        name = if (nameVal.isNotBlank()) nameVal else "Colaborador",
                        role = if (item.has("role")) item.optString("role", "") else item.optString("cargo", ""),
                        cpf = if (cpfVal == "000.000.000-00") "" else cpfVal,
                        phone = if (item.has("phone")) item.optString("phone", "") else item.optString("telefone", ""),
                        admissionDate = fromSupabaseDate(if (item.has("admission_date")) item.optString("admission_date", "") else item.optString("data_admissao", "")),
                        status = item.optString("status", "Ativo"),
                        gender = if (item.has("gender")) item.optString("gender", "") else item.optString("sexo", ""),
                        birthDate = fromSupabaseDate(if (item.has("birth_date")) item.optString("birth_date", "") else item.optString("data_nascimento", "")),
                        registration = if (item.has("registration")) item.optString("registration", "") else item.optString("matricula", ""),
                        sector = if (item.has("sector")) item.optString("sector", "") else item.optString("setor", "")
                    )
                    listToInsert.add(col)
                }
            }

            listToInsert.forEach { sstDao.insertCollaborator(it) }
            cleanupDuplicateCollaborators()
        }.onFailure { syncErrors.add("pull collaborators: ${formatThrowableMessage(it)}") }
    }

    suspend fun pushTrainings(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        val localTrainings = sstDao.getAllTrainingsList()
        val localCollabTrainings = sstDao.getAllCollaboratorTrainingsList()
        runCatching {
            if (localTrainings.isNotEmpty()) {
                val array = JSONArray()
                localTrainings.forEach { tr ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(tr.trainingId))
                        put("user_id", userId)
                        if (tr.companyId.isNotBlank()) {
                            put("company_id", ensureValidUuid(tr.companyId))
                        } else put("company_id", JSONObject.NULL)
                        put("name", tr.name)
                        put("nr", tr.nr)
                        put("validity_months", tr.validityMonths)
                        put("workload_hours", tr.workloadHours)
                        put("is_active", tr.isActive)
                    })
                }
                postArrayWithFallback(baseUrl, "trainings", array, anonKey, authHeader, syncErrors, "trainings")
            }
            if (localCollabTrainings.isNotEmpty()) {
                val array = JSONArray()
                localCollabTrainings.forEach { ct ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(ct.id))
                        put("user_id", userId)
                        if (ct.companyId.isNotBlank()) {
                            put("company_id", ensureValidUuid(ct.companyId))
                        } else put("company_id", JSONObject.NULL)
                        if (ct.collaboratorId.isNotBlank() && ct.collaboratorId != "0") {
                            put("collaborator_id", ensureValidUuid(ct.collaboratorId))
                        } else put("collaborator_id", JSONObject.NULL)
                        put("training_id", ensureValidUuid(ct.trainingId))
                        put("completion_date", toSupabaseDate(ct.completionDate))
                        put("expiration_date", toSupabaseDate(ct.expirationDate))
                    })
                }
                postArrayWithFallback(baseUrl, "collaborator_trainings", array, anonKey, authHeader, syncErrors, "collaborator_trainings")
            }
        }.onFailure { syncErrors.add("push trainings: ${formatThrowableMessage(it)}") }
    }

    suspend fun pullTrainings(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "trainings", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Training>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val tr = Training(
                        trainingId = id,
                        companyId = finalCompId,
                        name = item.optString("name", ""),
                        nr = item.optString("nr", ""),
                        validityMonths = item.optInt("validity_months", 12),
                        workloadHours = item.optInt("workload_hours", 8),
                        isActive = item.optBoolean("is_active", true)
                    )
                    listToInsert.add(tr)
                }
            }
            listToInsert.forEach { sstDao.insertTraining(it) }
        }.onFailure { syncErrors.add("pull trainings: ${formatThrowableMessage(it)}") }

        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "collaborator_trainings", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<CollaboratorTraining>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                val rawCollabId = item.optString("collaborator_id", "")
                val rawTrainingId = item.optString("training_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val finalCollabId = ensureCollaboratorExists(rawCollabId, finalCompId)
                    val finalTrainingId = ensureTrainingExists(rawTrainingId, finalCompId)
                    val ct = CollaboratorTraining(
                        id = id,
                        companyId = finalCompId,
                        collaboratorId = finalCollabId,
                        trainingId = finalTrainingId,
                        completionDate = fromSupabaseDate(item.optString("completion_date", "")),
                        expirationDate = fromSupabaseDate(item.optString("expiration_date", ""))
                    )
                    listToInsert.add(ct)
                }
            }
            listToInsert.forEach { sstDao.insertCollaboratorTraining(it) }
        }.onFailure { syncErrors.add("pull collaborator_trainings: ${formatThrowableMessage(it)}") }
    }

    suspend fun pushInstructors(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        cleanupDuplicateInstructors()
        val localInstructors = sstDao.getAllInstructorsList()
        runCatching {
            if (localInstructors.isNotEmpty()) {
                val array = JSONArray()
                localInstructors.forEach { inst ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(inst.instructorId))
                        put("user_id", userId)
                        put("company_id", JSONObject.NULL)
                        put("name", inst.name)
                        put("document", inst.document)
                        put("registration", inst.registration)
                        put("qualification", inst.qualification)
                        put("phone", inst.phone)
                        put("email", inst.email)
                        put("signature_url", inst.signatureUrl)
                        put("is_active", inst.isActive)
                    })
                }
                postArrayWithFallback(baseUrl, "instructors", array, anonKey, authHeader, syncErrors, "instructors")
            }
        }.onFailure { syncErrors.add("push instructors: ${formatThrowableMessage(it)}") }
    }

    suspend fun pullInstructors(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "instructors", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Instructor>()

            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val name = item.optString("name", "").trim()
                val reg = item.optString("registration", "").trim()
                val doc = item.optString("document", "").trim()

                if (name.isBlank() || id.isBlank()) continue

                val inst = Instructor(
                    instructorId = id,
                    name = name,
                    document = doc,
                    registration = reg,
                    qualification = item.optString("qualification", ""),
                    phone = item.optString("phone", ""),
                    email = item.optString("email", ""),
                    signatureUrl = item.optString("signature_url", ""),
                    isActive = item.optBoolean("is_active", true),
                    companyId = ""
                )
                listToInsert.add(inst)
            }

            listToInsert.forEach { sstDao.insertInstructor(it) }
            cleanupDuplicateInstructors()
        }.onFailure { syncErrors.add("pull instructors: ${formatThrowableMessage(it)}") }
    }

    suspend fun pushEpis(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        val localEpis = sstDao.getAllEpisList()
        val localEpiDeliveries = sstDao.getAllDeliveriesList()
        runCatching {
            if (localEpis.isNotEmpty()) {
                val array = JSONArray()
                localEpis.forEach { ep ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(ep.epiId))
                        put("user_id", userId)
                        if (ep.companyId.isNotBlank()) {
                            put("company_id", ensureValidUuid(ep.companyId))
                        } else put("company_id", JSONObject.NULL)
                        put("name", ep.name)
                        put("ca", ep.ca)
                        put("manufacturer", ep.manufacturer)
                        put("description", ep.description)
                        put("category", ep.category)
                        put("validity_months", ep.validityMonths)
                        put("stock_quantity", ep.stockQuantity)
                    })
                }
                postArrayWithFallback(baseUrl, "epis", array, anonKey, authHeader, syncErrors, "epis")
            }
            if (localEpiDeliveries.isNotEmpty()) {
                val array = JSONArray()
                localEpiDeliveries.forEach { d ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(d.deliveryId))
                        put("user_id", userId)
                        if (d.companyId.isNotBlank()) {
                            put("company_id", ensureValidUuid(d.companyId))
                        } else put("company_id", JSONObject.NULL)
                        if (d.collaboratorId.isNotBlank() && d.collaboratorId != "0") {
                            put("collaborator_id", ensureValidUuid(d.collaboratorId))
                        } else put("collaborator_id", JSONObject.NULL)
                        put("epi_id", ensureValidUuid(d.epiId))
                        put("delivery_date", toSupabaseDate(d.deliveryDate))
                        put("expiration_date", toSupabaseDate(d.expirationDate))
                        put("quantity", d.quantity)
                        put("status", d.status)
                    })
                }
                postArrayWithFallback(baseUrl, "epi_deliveries", array, anonKey, authHeader, syncErrors, "epi_deliveries")
            }
        }.onFailure { syncErrors.add("push epis: ${it.localizedMessage}") }
    }

    suspend fun pullEpis(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "epis", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Epi>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val ep = Epi(
                        epiId = id,
                        companyId = finalCompId,
                        name = item.optString("name", ""),
                        ca = item.optString("ca", ""),
                        manufacturer = item.optString("manufacturer", ""),
                        description = item.optString("description", ""),
                        category = item.optString("category", ""),
                        validityMonths = item.optInt("validity_months", 12),
                        stockQuantity = item.optInt("stock_quantity", 0)
                    )
                    listToInsert.add(ep)
                }
            }
            listToInsert.forEach { sstDao.insertEpi(it) }
        }.onFailure { syncErrors.add("pull epis: ${it.localizedMessage}") }

        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "epi_deliveries", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<EpiDelivery>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                val rawCollabId = item.optString("collaborator_id", "")
                val rawEpiId = item.optString("epi_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val finalCollabId = ensureCollaboratorExists(rawCollabId, finalCompId)
                    val finalEpiId = ensureEpiExists(rawEpiId, finalCompId)
                    val d = EpiDelivery(
                        deliveryId = id,
                        companyId = finalCompId,
                        collaboratorId = finalCollabId,
                        epiId = finalEpiId,
                        deliveryDate = fromSupabaseDate(item.optString("delivery_date", "")),
                        expirationDate = fromSupabaseDate(item.optString("expiration_date", "")),
                        quantity = item.optInt("quantity", 1),
                        status = item.optString("status", "Entregue")
                    )
                    listToInsert.add(d)
                }
            }
            listToInsert.forEach { sstDao.insertDelivery(it) }
        }.onFailure { syncErrors.add("pull epi_deliveries: ${it.localizedMessage}") }
    }

    suspend fun pushSectorsRolesNorms(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        val localSectors = sstDao.getAllSectorsList()
        val localRoles = sstDao.getAllRolesList()
        val localNorms = sstDao.getAllNormsList()
        runCatching {
            if (localSectors.isNotEmpty()) {
                val array = JSONArray()
                localSectors.forEach { s ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(s.sectorId))
                        put("user_id", userId)
                        if (s.companyId.isNotBlank()) put("company_id", ensureValidUuid(s.companyId)) else put("company_id", JSONObject.NULL)
                        put("name", s.name)
                    })
                }
                postArrayWithFallback(baseUrl, "sectors", array, anonKey, authHeader, syncErrors, "sectors")
            }
            if (localRoles.isNotEmpty()) {
                val array = JSONArray()
                localRoles.forEach { r ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(r.roleId))
                        put("user_id", userId)
                        if (r.companyId.isNotBlank()) put("company_id", ensureValidUuid(r.companyId)) else put("company_id", JSONObject.NULL)
                        put("name", r.name)
                    })
                }
                postArrayWithFallback(baseUrl, "roles", array, anonKey, authHeader, syncErrors, "roles")
            }
            if (localNorms.isNotEmpty()) {
                val array = JSONArray()
                localNorms.forEach { n ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(n.normId))
                        put("user_id", userId)
                        if (n.companyId.isNotBlank()) put("company_id", ensureValidUuid(n.companyId)) else put("company_id", JSONObject.NULL)
                        put("code", n.code)
                        put("description", n.description)
                    })
                }
                postArrayWithFallback(baseUrl, "norms", array, anonKey, authHeader, syncErrors, "norms")
            }
        }.onFailure { syncErrors.add("push sectors/roles/norms: ${it.localizedMessage}") }
    }

    suspend fun pullSectorsRolesNorms(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "sectors", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Sector>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    listToInsert.add(Sector(sectorId = id, companyId = finalCompId, name = item.optString("name", "")))
                }
            }
            listToInsert.forEach { sstDao.insertSector(it) }
        }.onFailure { syncErrors.add("pull sectors: ${it.localizedMessage}") }

        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "roles", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Role>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val r = Role(
                        roleId = id,
                        companyId = finalCompId,
                        name = item.optString("name", item.optString("title", ""))
                    )
                    listToInsert.add(r)
                }
            }
            listToInsert.forEach { sstDao.insertRole(it) }
        }.onFailure { syncErrors.add("pull roles: ${it.localizedMessage}") }

        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "norms", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<SstNorm>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val n = SstNorm(
                        normId = id,
                        companyId = finalCompId,
                        code = item.optString("code", ""),
                        description = item.optString("description", "")
                    )
                    listToInsert.add(n)
                }
            }
            listToInsert.forEach { sstDao.insertNorm(it) }
        }.onFailure { syncErrors.add("pull norms: ${it.localizedMessage}") }
    }

    suspend fun pushOccurrences(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        val localOccurrences = sstDao.getAllOccurrencesList()
        runCatching {
            if (localOccurrences.isNotEmpty()) {
                val array = JSONArray()
                localOccurrences.forEach { occ ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(occ.occurrenceId))
                        put("user_id", userId)
                        if (occ.companyId.isNotBlank()) {
                            put("company_id", ensureValidUuid(occ.companyId))
                        } else {
                            put("company_id", JSONObject.NULL)
                        }
                        if (occ.collaboratorId.isNotBlank() && occ.collaboratorId != "0") {
                            put("collaborator_id", ensureValidUuid(occ.collaboratorId))
                        } else {
                            put("collaborator_id", JSONObject.NULL)
                        }
                        put("type", occ.type)
                        put("severity", occ.severity)
                        put("description", occ.description)
                        put("date", toSupabaseDate(occ.date))
                        put("time", occ.time)
                        put("local", occ.local)
                        put("status", occ.status)
                    })
                }
                postArrayWithFallback(baseUrl, "occurrences", array, anonKey, authHeader, syncErrors, "occurrences")
            }
        }.onFailure { syncErrors.add("push occurrences: ${it.localizedMessage}") }
    }

    suspend fun pullOccurrences(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "occurrences", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Occurrence>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                val rawCollabId = item.optString("collaborator_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val finalCollabId = ensureCollaboratorExists(rawCollabId, finalCompId)
                    val occ = Occurrence(
                        occurrenceId = id,
                        companyId = finalCompId,
                        collaboratorId = finalCollabId,
                        type = item.optString("type", ""),
                        description = item.optString("description", ""),
                        date = fromSupabaseDate(item.optString("date", "")),
                        time = item.optString("time", ""),
                        local = item.optString("local", item.optString("location", "")),
                        severity = item.optString("severity", ""),
                        status = item.optString("status", "Em análise")
                    )
                    listToInsert.add(occ)
                }
            }
            listToInsert.forEach { sstDao.insertOccurrence(it) }
        }.onFailure { syncErrors.add("pull occurrences: ${it.localizedMessage}") }
    }

    suspend fun pushAsos(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        val localAsos = sstDao.getAllAsosList()
        runCatching {
            if (localAsos.isNotEmpty()) {
                val array = JSONArray()
                localAsos.forEach { a ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(a.asoId))
                        put("user_id", userId)
                        if (a.companyId.isNotBlank()) {
                            put("company_id", ensureValidUuid(a.companyId))
                        } else put("company_id", JSONObject.NULL)
                        if (a.collaboratorId.isNotBlank() && a.collaboratorId != "0") {
                            put("collaborator_id", ensureValidUuid(a.collaboratorId))
                        } else put("collaborator_id", JSONObject.NULL)
                        put("aso_type", a.asoType)
                        put("result", a.result)
                        put("exam_date", toSupabaseDate(a.examDate))
                        put("expiration_date", toSupabaseDate(a.expirationDate))
                        put("doctor_name", a.doctorName)
                        put("crm", a.crm)
                        put("clinic_name", a.clinicName)
                        put("pdf_path", a.pdfPath)
                    })
                }
                postArrayWithFallback(baseUrl, "asos", array, anonKey, authHeader, syncErrors, "asos")
            }
        }.onFailure { syncErrors.add("push asos: ${it.localizedMessage}") }
    }

    suspend fun pullAsos(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "asos", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Aso>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                val rawCollabId = item.optString("collaborator_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val finalCollabId = ensureCollaboratorExists(rawCollabId, finalCompId)
                    val aso = Aso(
                        asoId = id,
                        companyId = finalCompId,
                        collaboratorId = finalCollabId,
                        asoType = item.optString("aso_type", item.optString("type", "")),
                        examDate = fromSupabaseDate(item.optString("exam_date", "")),
                        expirationDate = fromSupabaseDate(item.optString("expiration_date", "")),
                        doctorName = item.optString("doctor_name", ""),
                        crm = item.optString("crm", item.optString("doctor_crm", "")),
                        clinicName = item.optString("clinic_name", ""),
                        result = item.optString("result", "Apto"),
                        pdfPath = item.optString("pdf_path", "")
                    )
                    listToInsert.add(aso)
                }
            }
            listToInsert.forEach { sstDao.insertAso(it) }
        }.onFailure { syncErrors.add("pull asos: ${it.localizedMessage}") }
    }

    suspend fun pushInspections(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        val localInspections = sstDao.getAllInspectionsList()
        runCatching {
            if (localInspections.isNotEmpty()) {
                val array = JSONArray()
                localInspections.forEach { insp ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(insp.inspectionId))
                        put("user_id", userId)
                        if (insp.companyId.isNotBlank()) {
                            put("company_id", ensureValidUuid(insp.companyId))
                        } else put("company_id", JSONObject.NULL)
                        put("title", insp.title)
                        put("inspector_name", insp.inspectorName)
                        put("sector", insp.sector)
                        put("date", toSupabaseDate(insp.date))
                        put("type", insp.type)
                        put("status", insp.status)
                        put("result", insp.result)
                        put("findings", insp.findings)
                        put("action_plan", insp.actionPlan)
                        put("photo_path", insp.photoPath)
                    })
                }
                postArrayWithFallback(baseUrl, "inspections", array, anonKey, authHeader, syncErrors, "inspections")
            }
        }.onFailure { syncErrors.add("push inspections: ${it.localizedMessage}") }
    }

    suspend fun pullInspections(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "inspections", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<Inspection>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val insp = Inspection(
                        inspectionId = id,
                        companyId = finalCompId,
                        title = item.optString("title", ""),
                        inspectorName = item.optString("inspector_name", ""),
                        sector = item.optString("sector", ""),
                        date = fromSupabaseDate(item.optString("date", "")),
                        type = item.optString("type", ""),
                        status = item.optString("status", "Concluída"),
                        result = item.optString("result", "Conforme"),
                        findings = item.optString("findings", ""),
                        actionPlan = item.optString("action_plan", ""),
                        photoPath = item.optString("photo_path", "")
                    )
                    listToInsert.add(insp)
                }
            }
            listToInsert.forEach { sstDao.insertInspection(it) }
        }.onFailure { syncErrors.add("pull inspections: ${it.localizedMessage}") }
    }

    suspend fun pushActionPlans(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        val localActionPlans = sstDao.getAllActionPlansList()
        runCatching {
            if (localActionPlans.isNotEmpty()) {
                val array = JSONArray()
                localActionPlans.forEach { ap ->
                    array.put(JSONObject().apply {
                        put("id", ensureValidUuid(ap.planId))
                        put("user_id", userId)
                        if (ap.companyId.isNotBlank()) {
                            put("company_id", ensureValidUuid(ap.companyId))
                        } else put("company_id", JSONObject.NULL)
                        put("title", ap.title)
                        put("description", ap.description)
                        put("responsible_name", ap.responsibleName)
                        put("priority", ap.priority)
                        put("deadline", toSupabaseDate(ap.deadline))
                        put("notes", ap.notes)
                        put("origin", ap.origin)
                        put("action_type", ap.actionType)
                        put("status", ap.status)
                        put("sector", ap.sector)
                        put("creation_date", toSupabaseDate(ap.creationDate))
                        put("tasks_json", ap.tasksJson)
                        put("evidence_json", ap.evidenceJson)
                        put("timeline_json", ap.timelineJson)
                    })
                }
                postArrayWithFallback(baseUrl, "action_plans", array, anonKey, authHeader, syncErrors, "action_plans")
            }
        }.onFailure { syncErrors.add("push action_plans: ${it.localizedMessage}") }
    }

    suspend fun pullActionPlans(baseUrl: String, userId: String, anonKey: String, authHeader: String, syncErrors: MutableList<String>) {
        runCatching {
            val jsonArray = getArrayWithFallback(baseUrl, "action_plans", userId, anonKey, authHeader)
            val listToInsert = mutableListOf<ActionPlan>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = ensureValidUuid(item.optString("id", ""))
                val companyId = item.optString("company_id", "")
                if (id.isNotBlank()) {
                    val finalCompId = getValidCompanyId(companyId)
                    val ap = ActionPlan(
                        planId = id,
                        companyId = finalCompId,
                        title = item.optString("title", ""),
                        description = item.optString("description", ""),
                        responsibleName = item.optString("responsible_name", ""),
                        priority = item.optString("priority", ""),
                        deadline = fromSupabaseDate(item.optString("deadline", "")),
                        notes = item.optString("notes", ""),
                        origin = item.optString("origin", ""),
                        actionType = item.optString("action_type", ""),
                        status = item.optString("status", "Identificado"),
                        sector = item.optString("sector", ""),
                        creationDate = fromSupabaseDate(item.optString("creation_date", "")),
                        tasksJson = item.optString("tasks_json", "[]"),
                        evidenceJson = item.optString("evidence_json", "[]"),
                        timelineJson = item.optString("timeline_json", "[]")
                    )
                    listToInsert.add(ap)
                }
            }
            listToInsert.forEach { sstDao.insertActionPlan(it) }
        }.onFailure { syncErrors.add("pull action_plans: ${it.localizedMessage}") }
    }

    private suspend fun pushLocalData(
        baseUrl: String,
        userId: String,
        anonKey: String,
        authHeader: String,
        syncErrors: MutableList<String>
    ) {
        pushCompanies(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushCollaborators(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushTrainings(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushEpis(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushSectorsRolesNorms(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushOccurrences(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushAsos(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushInspections(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushActionPlans(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushInstructors(baseUrl, userId, anonKey, authHeader, syncErrors)
    }

    private suspend fun pullRemoteData(
        baseUrl: String,
        userId: String,
        anonKey: String,
        authHeader: String,
        syncErrors: MutableList<String>
    ) {
        pullCompanies(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullCollaborators(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullTrainings(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullEpis(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullSectorsRolesNorms(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullOccurrences(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullAsos(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullInspections(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullActionPlans(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullInstructors(baseUrl, userId, anonKey, authHeader, syncErrors)
    }

    suspend fun syncCollaboratorsOnly(triggerSource: String = "Ação em Colaborador"): SyncStatus = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)
        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || userId.isBlank()) {
            return@withContext SyncStatus.Success("Modo Offline / Sem credenciais.")
        }
        val authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")
        val syncErrors = mutableListOf<String>()

        pushCollaborators(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullCollaborators(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "Colaboradores sincronizados com sucesso."
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val errStr = syncErrors.joinToString("\n")
            addLog(triggerSource, "Erro", errStr)
            SyncStatus.Error(errStr)
        }
    }

    suspend fun syncCompaniesOnly(triggerSource: String = "Ação em Empresa"): SyncStatus = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)
        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || userId.isBlank()) {
            return@withContext SyncStatus.Success("Modo Offline / Sem credenciais.")
        }
        val authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")
        val syncErrors = mutableListOf<String>()

        pushCompanies(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullCompanies(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "Empresas sincronizadas com sucesso."
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val errStr = syncErrors.joinToString("\n")
            addLog(triggerSource, "Erro", errStr)
            SyncStatus.Error(errStr)
        }
    }

    suspend fun syncOccurrencesOnly(triggerSource: String = "Ação em Ocorrência"): SyncStatus = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)
        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || userId.isBlank()) {
            return@withContext SyncStatus.Success("Modo Offline / Sem credenciais.")
        }
        val authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")
        val syncErrors = mutableListOf<String>()

        pushOccurrences(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullOccurrences(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "Ocorrências sincronizadas com sucesso."
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val errStr = syncErrors.joinToString("\n")
            addLog(triggerSource, "Erro", errStr)
            SyncStatus.Error(errStr)
        }
    }

    suspend fun syncTrainingsOnly(triggerSource: String = "Ação em Treinamentos"): SyncStatus = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)
        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || userId.isBlank()) {
            return@withContext SyncStatus.Success("Modo Offline / Sem credenciais.")
        }
        val authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")
        val syncErrors = mutableListOf<String>()

        pushTrainings(baseUrl, userId, anonKey, authHeader, syncErrors)
        pushInstructors(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullTrainings(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullInstructors(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "Treinamentos sincronizados com sucesso."
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val errStr = syncErrors.joinToString("\n")
            addLog(triggerSource, "Erro", errStr)
            SyncStatus.Error(errStr)
        }
    }

    suspend fun syncEpisOnly(triggerSource: String = "Ação em EPIs"): SyncStatus = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)
        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || userId.isBlank()) {
            return@withContext SyncStatus.Success("Modo Offline / Sem credenciais.")
        }
        val authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")
        val syncErrors = mutableListOf<String>()

        pushEpis(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullEpis(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "EPIs e Entregas sincronizados com sucesso."
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val errStr = syncErrors.joinToString("\n")
            addLog(triggerSource, "Erro", errStr)
            SyncStatus.Error(errStr)
        }
    }

    suspend fun syncAsosOnly(triggerSource: String = "Ação em ASO"): SyncStatus = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)
        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || userId.isBlank()) {
            return@withContext SyncStatus.Success("Modo Offline / Sem credenciais.")
        }
        val authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")
        val syncErrors = mutableListOf<String>()

        pushAsos(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullAsos(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "ASOs sincronizados com sucesso."
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val errStr = syncErrors.joinToString("\n")
            addLog(triggerSource, "Erro", errStr)
            SyncStatus.Error(errStr)
        }
    }

    suspend fun syncInspectionsOnly(triggerSource: String = "Ação em Inspeção"): SyncStatus = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)
        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || userId.isBlank()) {
            return@withContext SyncStatus.Success("Modo Offline / Sem credenciais.")
        }
        val authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")
        val syncErrors = mutableListOf<String>()

        pushInspections(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullInspections(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "Inspeções sincronizadas com sucesso."
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val errStr = syncErrors.joinToString("\n")
            addLog(triggerSource, "Erro", errStr)
            SyncStatus.Error(errStr)
        }
    }

    suspend fun syncActionPlansOnly(triggerSource: String = "Ação em Plano de Ação"): SyncStatus = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)
        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || userId.isBlank()) {
            return@withContext SyncStatus.Success("Modo Offline / Sem credenciais.")
        }
        val authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")
        val syncErrors = mutableListOf<String>()

        pushActionPlans(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullActionPlans(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "Planos de Ação sincronizados com sucesso."
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val errStr = syncErrors.joinToString("\n")
            addLog(triggerSource, "Erro", errStr)
            SyncStatus.Error(errStr)
        }
    }

    suspend fun syncSectorsAndRolesOnly(triggerSource: String = "Ação em Setor/Cargo"): SyncStatus = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)
        if (session.isOfflineMode || baseUrl.isBlank() || anonKey.isBlank() || userId.isBlank()) {
            return@withContext SyncStatus.Success("Modo Offline / Sem credenciais.")
        }
        val authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")
        val syncErrors = mutableListOf<String>()

        pushSectorsRolesNorms(baseUrl, userId, anonKey, authHeader, syncErrors)
        pullSectorsRolesNorms(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "Setores, Cargos e Normas sincronizados com sucesso."
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val errStr = syncErrors.joinToString("\n")
            addLog(triggerSource, "Erro", errStr)
            SyncStatus.Error(errStr)
        }
    }

    suspend fun syncAllData(triggerSource: String = "Manual"): SyncStatus = withContext(Dispatchers.IO) {
        var session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        val userId = ensureValidUuid(session.userId)

        if (session.isOfflineMode) {
            return@withContext SyncStatus.Success("Modo Offline Ativo. Dados salvos localmente no dispositivo.")
        }

        if (baseUrl.isBlank() || anonKey.isBlank() || session.userId.isBlank()) {
            return@withContext SyncStatus.Error("Credenciais do Supabase ou sessão não ativas.")
        }

        // 1. Refresh access token when refresh token is present
        if (session.refreshToken.isNotBlank()) {
            val refreshed = authManager.refreshToken()
            if (refreshed) {
                session = authPreferences.sessionFlow.value
            }
        }

        var authHeader = resolveAuthenticatedHeader()
            ?: return@withContext SyncStatus.Error("Sessão expirada. Faça login novamente.")

        // 2. Verify session validity; if 401, retry refresh once and fail securely (never downgrade to anon)
        val testReq = Request.Builder()
            .url("$baseUrl/rest/v1/usuarios?select=id&limit=1")
            .header("apikey", anonKey)
            .header("Authorization", authHeader)
            .get()
            .build()

        var sessionValid = true
        runCatching {
            client.newCall(testReq).execute().use { resp ->
                if (resp.code == 401) {
                    val refreshedHeader = refreshHeaderAfterUnauthorized()
                    if (refreshedHeader != null) {
                        session = authPreferences.sessionFlow.value
                        authHeader = refreshedHeader
                    } else {
                        sessionValid = false
                    }
                }
            }
        }

        if (!sessionValid) {
            val msg = "Sessão expirada. Faça login novamente para sincronizar."
            addLog(triggerSource, "Erro", msg)
            return@withContext SyncStatus.Error(msg)
        }

        val syncErrors = mutableListOf<String>()

        // 0. Upsert User profile in public.usuarios (non-billing fields only; protected by DB trigger)
        runCatching {
            val userObj = JSONObject().apply {
                put("id", userId)
                put("nome", if (session.userName.isNotBlank()) session.userName else "Usuário")
                put("email", if (session.userEmail.isNotBlank()) session.userEmail else "usuario@priorizesst.com")
            }
            var userReq = Request.Builder()
                .url("$baseUrl/rest/v1/usuarios?on_conflict=id")
                .header("apikey", anonKey)
                .header("Authorization", authHeader)
                .header("Prefer", "resolution=merge-duplicates,return=representation")
                .header("Content-Type", "application/json")
                .post(userObj.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(userReq).execute().use { resp ->
                val err = resp.body?.string() ?: ""
                if (!resp.isSuccessful) {
                    if (resp.code == 401) {
                        val refreshedHeader = refreshHeaderAfterUnauthorized()
                        if (refreshedHeader != null) {
                            authHeader = refreshedHeader
                            userReq = Request.Builder()
                                .url("$baseUrl/rest/v1/usuarios?on_conflict=id")
                                .header("apikey", anonKey)
                                .header("Authorization", authHeader)
                                .header("Prefer", "resolution=merge-duplicates,return=representation")
                                .header("Content-Type", "application/json")
                                .post(userObj.toString().toRequestBody(jsonMediaType))
                                .build()
                            client.newCall(userReq).execute().use { retryResp ->
                                if (!retryResp.isSuccessful) {
                                    syncErrors.add("usuarios (${retryResp.code}): ${retryResp.body?.string() ?: ""}")
                                }
                            }
                        } else {
                            syncErrors.add("Sessão expirada ao atualizar perfil.")
                        }
                    } else {
                        syncErrors.add("usuarios (${resp.code}): $err")
                    }
                }
            }
        }.onFailure { syncErrors.add("usuarios: ${formatThrowableMessage(it)}") }

        // PHASE 0: Pull companies first so user sees their company list immediately on login/sync
        pullCompanies(baseUrl, userId, anonKey, authHeader, syncErrors)

        // PHASE 1: Push local changes/new data to Supabase
        pushLocalData(baseUrl, userId, anonKey, authHeader, syncErrors)

        // PHASE 2: Pull clean, authoritative dataset from Supabase (Upserts into Room safely without wiping local DB first)
        pullRemoteData(baseUrl, userId, anonKey, authHeader, syncErrors)

        if (syncErrors.isEmpty()) {
            val msg = "Sincronização completa efetuada com sucesso!"
            addLog(triggerSource, "Sucesso", msg)
            SyncStatus.Success(msg)
        } else {
            val hasNetworkError = syncErrors.any { err ->
                err.contains("Sem conexão com a internet", ignoreCase = true) ||
                err.contains("Unable to resolve host", ignoreCase = true) ||
                err.contains("SocketTimeoutException", ignoreCase = true) ||
                err.contains("ConnectException", ignoreCase = true)
            }
            val displayErrors = if (hasNetworkError) {
                listOf("Sem conexão com a internet ou servidor indisponível. Os dados foram salvos no dispositivo e serão sincronizados quando a conexão for reestabelecida.")
            } else {
                syncErrors.distinct()
            }
            val msg = if (hasNetworkError) {
                "Sem conexão com a internet ou servidor indisponível.\nOs dados permanecem salvos com segurança no dispositivo."
            } else {
                "Sincronização concluída com avisos:\n" + displayErrors.joinToString("\n\n")
            }
            addLog(triggerSource, "Erro", displayErrors.joinToString("\n"))
            SyncStatus.Error(msg)
        }
    }

    private fun executeAuthenticatedDelete(url: String, anonKey: String) {
        var authHeader = resolveAuthenticatedHeader() ?: return
        for (attempt in 0..1) {
            val req = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", authHeader)
                .header("Content-Type", "application/json")
                .delete()
                .build()
            val retryNeeded = runCatching {
                client.newCall(req).execute().use { resp ->
                    resp.code == 401 && attempt == 0
                }
            }.getOrDefault(false)
            if (retryNeeded) {
                authHeader = refreshHeaderAfterUnauthorized() ?: return
            } else {
                return
            }
        }
    }

    suspend fun deleteCollaboratorFromRemote(collaboratorId: String) = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        if (baseUrl.isBlank() || anonKey.isBlank() || session.isOfflineMode || collaboratorId.isBlank()) return@withContext

        val encodedId = java.net.URLEncoder.encode(collaboratorId.trim(), "UTF-8")
        executeAuthenticatedDelete("$baseUrl/rest/v1/collaborators?id=eq.$encodedId", anonKey)
    }

    suspend fun deleteInstructorFromRemote(instructorId: String) = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        if (baseUrl.isBlank() || anonKey.isBlank() || session.isOfflineMode || instructorId.isBlank()) return@withContext

        val encodedId = java.net.URLEncoder.encode(instructorId.trim(), "UTF-8")
        executeAuthenticatedDelete("$baseUrl/rest/v1/instructors?id=eq.$encodedId", anonKey)
    }

    suspend fun cleanupDuplicateInstructors() {
        runCatching {
            val all = sstDao.getAllInstructorsList()
            if (all.size <= 1) return

            val processedIds = mutableSetOf<String>()

            // 1. Group by registration if non-blank
            val groupedByReg = all.filter { it.registration.isNotBlank() }
                .groupBy { it.registration.trim().lowercase() }

            groupedByReg.values.filter { it.size > 1 }.forEach { group ->
                val best = group.maxByOrNull { inst ->
                    var score = 0
                    if (inst.name.isNotBlank()) score += 10
                    if (inst.qualification.isNotBlank()) score += 5
                    if (inst.signatureUrl.isNotBlank()) score += 5
                    if (inst.phone.isNotBlank()) score += 2
                    if (inst.email.isNotBlank()) score += 2
                    score
                } ?: group.first()

                group.filter { it.instructorId != best.instructorId }.forEach { dup ->
                    sstDao.deleteInstructorById(dup.instructorId)
                    deleteInstructorFromRemote(dup.instructorId)
                    processedIds.add(dup.instructorId)
                }
            }

            // 2. Group by normalized name
            val remaining = sstDao.getAllInstructorsList().filter { !processedIds.contains(it.instructorId) }
            val groupedByName = remaining.filter { it.name.isNotBlank() }
                .groupBy { it.name.trim().lowercase() }

            groupedByName.values.filter { it.size > 1 }.forEach { group ->
                val best = group.maxByOrNull { inst ->
                    var score = 0
                    if (inst.registration.isNotBlank()) score += 10
                    if (inst.document.isNotBlank()) score += 5
                    if (inst.qualification.isNotBlank()) score += 5
                    if (inst.signatureUrl.isNotBlank()) score += 5
                    if (inst.phone.isNotBlank()) score += 2
                    if (inst.email.isNotBlank()) score += 2
                    score
                } ?: group.first()

                group.filter { it.instructorId != best.instructorId }.forEach { dup ->
                    sstDao.deleteInstructorById(dup.instructorId)
                    deleteInstructorFromRemote(dup.instructorId)
                    processedIds.add(dup.instructorId)
                }
            }
        }.onFailure { Log.e("SupabaseSyncManager", "Error cleaning duplicate instructors: ${it.message}") }
    }

    suspend fun deleteCompanyFromRemote(companyId: String) = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        if (baseUrl.isBlank() || anonKey.isBlank() || session.isOfflineMode || companyId.isBlank()) return@withContext

        val encodedId = java.net.URLEncoder.encode(companyId.trim(), "UTF-8")
        executeAuthenticatedDelete("$baseUrl/rest/v1/companies?id=eq.$encodedId", anonKey)
    }

    suspend fun cleanupDuplicateCompanies() {
        runCatching {
            val all = sstDao.getAllCompaniesList()
            if (all.size <= 1) return

            val processedIds = mutableSetOf<String>()

            // 1. Group by CNPJ if non-blank
            val groupedByCnpj = all.filter { it.cnpj.isNotBlank() }
                .groupBy { it.cnpj.trim() }

            groupedByCnpj.values.filter { it.size > 1 }.forEach { group ->
                val best = group.maxByOrNull { comp ->
                    var score = 0
                    if (comp.name.isNotBlank()) score += 10
                    if (comp.corporateReason.isNotBlank()) score += 5
                    if (comp.cnaePrimary.isNotBlank()) score += 5
                    if (comp.address.isNotBlank()) score += 2
                    if (comp.contact.isNotBlank()) score += 2
                    score
                } ?: group.first()

                group.filter { it.companyId != best.companyId }.forEach { dup ->
                    sstDao.deleteCompanyById(dup.companyId)
                    deleteCompanyFromRemote(dup.companyId)
                    processedIds.add(dup.companyId)
                }
            }

            // 2. Group by normalized name
            val remaining = sstDao.getAllCompaniesList().filter { !processedIds.contains(it.companyId) }
            val groupedByName = remaining.filter { it.name.isNotBlank() }
                .groupBy { it.name.trim().lowercase() }

            groupedByName.values.filter { it.size > 1 }.forEach { group ->
                val best = group.maxByOrNull { comp ->
                    var score = 0
                    if (comp.cnpj.isNotBlank()) score += 10
                    if (comp.corporateReason.isNotBlank()) score += 5
                    if (comp.cnaePrimary.isNotBlank()) score += 5
                    if (comp.address.isNotBlank()) score += 2
                    if (comp.contact.isNotBlank()) score += 2
                    score
                } ?: group.first()

                group.filter { it.companyId != best.companyId }.forEach { dup ->
                    sstDao.deleteCompanyById(dup.companyId)
                    deleteCompanyFromRemote(dup.companyId)
                    processedIds.add(dup.companyId)
                }
            }
        }.onFailure { Log.e("SupabaseSyncManager", "Error cleaning duplicate companies: ${it.message}") }
    }

    private val allowedDeleteTables = setOf(
        "companies", "collaborators", "occurrences", "trainings", "collaborator_trainings",
        "sectors", "roles", "norms", "epis", "epi_deliveries", "asos", "inspections",
        "action_plans", "instructors"
    )
    private val allowedDeleteIdFields = setOf("id", "company_id", "collaborator_id")

    suspend fun deleteEntityFromRemote(tableName: String, idFieldName: String = "id", idValue: String) = withContext(Dispatchers.IO) {
        val session = authPreferences.sessionFlow.value
        val baseUrl = sanitizeUrl(session.supabaseUrl)
        val anonKey = session.supabaseAnonKey.trim()
        if (baseUrl.isBlank() || anonKey.isBlank() || session.isOfflineMode || idValue.isBlank()) return@withContext
        if (tableName !in allowedDeleteTables || idFieldName !in allowedDeleteIdFields) return@withContext

        val encodedId = java.net.URLEncoder.encode(idValue.trim(), "UTF-8")
        executeAuthenticatedDelete("$baseUrl/rest/v1/$tableName?$idFieldName=eq.$encodedId", anonKey)
    }
}
