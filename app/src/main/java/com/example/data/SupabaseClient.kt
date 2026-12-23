package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class SupabaseClient(
    private val context: Context,
    private val sessionStore: SessionStore
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var currentSession: UserSession? = null

    fun getCurrentSession(): UserSession? = currentSession

    suspend fun restoreSession(): UserSession? = withContext(Dispatchers.IO) {
        val saved = sessionStore.load() ?: return@withContext null
        val nowSec = System.currentTimeMillis() / 1000L
        if (saved.expiresAtEpochSec in 1..(nowSec + 60) && saved.refreshToken.isNotBlank()) {
            when (val refreshed = refreshToken(saved.refreshToken)) {
                is AppResult.Success -> {
                    currentSession = refreshed.data
                    sessionStore.save(refreshed.data)
                    refreshed.data
                }
                is AppResult.Error -> {
                    if (refreshed.code == 400 || refreshed.code == 401) {
                        sessionStore.clear()
                        currentSession = null
                        null
                    } else {
                        currentSession = saved
                        saved
                    }
                }
            }
        } else {
            currentSession = saved
            saved
        }
    }

    private suspend fun ensureFreshToken(): String? {
        val s = currentSession ?: return null
        val nowSec = System.currentTimeMillis() / 1000L
        if (s.expiresAtEpochSec in 1..(nowSec + 60) && s.refreshToken.isNotBlank()) {
            val refreshed = refreshToken(s.refreshToken)
            if (refreshed is AppResult.Success) {
                currentSession = refreshed.data
                sessionStore.save(refreshed.data)
                return refreshed.data.accessToken
            }
        }
        return s.accessToken
    }

    private fun baseRequest(path: String, bearerToken: String? = null): Request.Builder {
        val builder = Request.Builder()
            .url("${SupabaseConfig.BASE_URL}$path")
            .header("apikey", SupabaseConfig.ANON_KEY)
            .header("Accept", "application/json")
        val token = bearerToken ?: SupabaseConfig.ANON_KEY
        builder.header("Authorization", "Bearer $token")
        return builder
    }

    private fun executeJson(request: Request): Pair<Int, String> {
        http.newCall(request).execute().use { resp ->
            return resp.code to (resp.body?.string().orEmpty())
        }
    }

    private fun parseError(code: Int, body: String, fallback: String): AppResult.Error {
        if (body.isNotBlank()) {
            try {
                val obj = JSONObject(body)
                val msg = listOf(
                    obj.optString("message"),
                    obj.optString("error_description"),
                    obj.optString("msg"),
                    obj.optString("error"),
                    obj.optString("hint")
                ).firstOrNull { it.isNotBlank() && it != "null" }
                if (!msg.isNullOrBlank()) {
                    val lower = msg.lowercase()
                    if (lower.contains("relation") && lower.contains("profiles") && lower.contains("does not exist")) {
                        return AppResult.Error(
                            "Database fix needed: 'public.profiles' is missing or search_path is unset in Supabase. Run the provided SQL script in Supabase SQL Editor and retry.",
                            code
                        )
                    }
                    val details = obj.optString("details")
                    val full = if (details.isNotBlank() && details != "null" && !msg.contains(details)) {
                        "$msg ($details)"
                    } else {
                        msg
                    }
                    return AppResult.Error(full, code)
                }
            } catch (_: Exception) {
                // Non-JSON body
            }
        }
        val friendly = when (code) {
            401 -> "Your session expired. Please log in again."
            403 -> "Permission denied. Check your account access or database rules."
            404 -> "Requested resource or function was not found on the server."
            409 -> "A duplicate record already exists."
            413 -> "Uploaded image is too large (max 5 MB)."
            in 500..599 -> "Server error ($code). Please try again shortly."
            else -> fallback
        }
        return AppResult.Error(friendly, code)
    }

    private fun parseAuthSession(obj: JSONObject): UserSession? {
        val access = obj.optString("access_token")
        val refresh = obj.optString("refresh_token")
        val user = obj.optJSONObject("user") ?: return null
        val userId = user.optString("id")
        if (access.isBlank() || userId.isBlank()) return null
        val email = user.optString("email")
        val expiresIn = obj.optLong("expires_in", 3600L)
        val expiresAt = obj.optLong("expires_at", (System.currentTimeMillis() / 1000L) + expiresIn)
        val meta = user.optJSONObject("user_metadata")
        return UserSession(
            accessToken = access,
            refreshToken = refresh,
            userId = userId,
            email = email,
            expiresAtEpochSec = expiresAt,
            metadataFullName = meta?.optString("full_name")?.takeIf { it.isNotBlank() && it != "null" },
            metadataReferralCode = meta?.optString("referral_code")?.takeIf { it.isNotBlank() && it != "null" }
        )
    }

    suspend fun signIn(email: String, password: String): AppResult<UserSession> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .toString()
            val req = baseRequest("/auth/v1/token?grant_type=password")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Login failed. Check your email and password.")
            }
            val session = parseAuthSession(JSONObject(body))
                ?: return@withContext AppResult.Error("Invalid login response from server.")
            currentSession = session
            sessionStore.save(session)
            AppResult.Success(session)
        } catch (e: IOException) {
            AppResult.Error("Network error. Please check your internet connection.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Unexpected login error.")
        }
    }

    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        referralCode: String?
    ): AppResult<SignUpOutcome> = withContext(Dispatchers.IO) {
        try {
            val meta = JSONObject().apply {
                put("full_name", fullName.trim())
                if (!referralCode.isNullOrBlank()) {
                    put("referral_code", referralCode.trim().uppercase())
                }
            }
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("data", meta)
                .toString()
            val req = baseRequest("/auth/v1/signup")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not create account.")
            }
            val obj = JSONObject(body)
            val session = parseAuthSession(obj)
            if (session != null) {
                currentSession = session
                sessionStore.save(session)
                AppResult.Success(SignUpOutcome(session, needsEmailConfirmation = false))
            } else {
                AppResult.Success(SignUpOutcome(null, needsEmailConfirmation = true))
            }
        } catch (e: IOException) {
            AppResult.Error("Network error. Please check your internet connection.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Unexpected signup error.")
        }
    }

    private fun refreshToken(refreshToken: String): AppResult<UserSession> {
        return try {
            val payload = JSONObject()
                .put("refresh_token", refreshToken)
                .toString()
            val req = baseRequest("/auth/v1/token?grant_type=refresh_token")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return parseError(code, body, "Session refresh failed.")
            }
            val session = parseAuthSession(JSONObject(body))
                ?: return AppResult.Error("Invalid session response.")
            // Save synchronously isn't available here; caller updates store when needed
            AppResult.Success(session)
        } catch (e: IOException) {
            AppResult.Error("Network error while refreshing session.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Session refresh error.")
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        try {
            val token = currentSession?.accessToken
            if (!token.isNullOrBlank()) {
                val req = baseRequest("/auth/v1/logout", token)
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
                executeJson(req)
            }
        } catch (_: Exception) {
            // Always clear local session regardless of network failure
        } finally {
            currentSession = null
            sessionStore.clear()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun parseProfile(obj: JSONObject): Profile {
        val vipRaw = when {
            !obj.isNull("vip_level") -> obj.opt("vip_level")?.toString().orEmpty()
            !obj.isNull("vip_plan") -> obj.opt("vip_plan")?.toString().orEmpty()
            else -> ""
        }
        return Profile(
            id = obj.optString("id"),
            fullName = obj.optString("full_name").takeUnless { it == "null" }.orEmpty(),
            balance = obj.optDouble("balance", 0.0).takeIf { it.isFinite() } ?: 0.0,
            vipLevelRaw = vipRaw.takeUnless { it == "null" }.orEmpty(),
            referralBonus = obj.optDouble("referral_bonus", 0.0).takeIf { it.isFinite() } ?: 0.0,
            referralEarnings = obj.optDouble("referral_earnings", 0.0).takeIf { it.isFinite() } ?: 0.0,
            referralCode = obj.optString("referral_code").takeUnless { it == "null" }.orEmpty(),
            referredBy = obj.optString("referred_by").takeIf { it.isNotBlank() && it != "null" },
            phone = obj.optString("phone").takeUnless { it == "null" }.orEmpty(),
            accountName = obj.optString("account_name").takeUnless { it == "null" }.orEmpty(),
            accountNumber = obj.optString("account_number").takeUnless { it == "null" }.orEmpty()
        )
    }

    suspend fun loadOrCreateProfile(): AppResult<Profile> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        try {
            val req = baseRequest("/rest/v1/profiles?select=*&id=eq.${encode(session.userId)}&limit=1", token)
                .get()
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not load your profile.")
            }
            val arr = JSONArray(body)
            if (arr.length() > 0) {
                return@withContext AppResult.Success(parseProfile(arr.getJSONObject(0)))
            }

            // Create missing profile record explicitly
            val refCode = makeRefCode(session.userId)
            val newPayload = JSONObject().apply {
                put("id", session.userId)
                put("full_name", session.metadataFullName.orEmpty())
                put("balance", 0)
                put("referral_code", refCode)
                if (!session.metadataReferralCode.isNullOrBlank()) {
                    put("referred_by", session.metadataReferralCode)
                }
            }.toString()

            val insReq = baseRequest("/rest/v1/profiles", token)
                .header("Prefer", "return=representation")
                .post(newPayload.toRequestBody(jsonMediaType))
                .build()
            val (insCode, insBody) = executeJson(insReq)
            if (insCode in 200..299) {
                val created = JSONArray(insBody)
                if (created.length() > 0) {
                    return@withContext AppResult.Success(parseProfile(created.getJSONObject(0)))
                }
            }
            // Fallback safe local representation if insert policy is handled via DB trigger
            AppResult.Success(
                Profile(
                    id = session.userId,
                    fullName = session.metadataFullName.orEmpty(),
                    balance = 0.0,
                    vipLevelRaw = "0",
                    referralCode = refCode,
                    referredBy = session.metadataReferralCode
                )
            )
        } catch (e: IOException) {
            AppResult.Error("Network error while loading profile.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to load profile.")
        }
    }

    suspend fun updateProfile(
        fullName: String,
        phone: String,
        accountName: String,
        accountNumber: String
    ): AppResult<Profile> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        try {
            val payload = JSONObject()
                .put("full_name", fullName.trim())
                .put("phone", phone.trim())
                .put("account_name", accountName.trim())
                .put("account_number", accountNumber.trim())
                .toString()
            val req = baseRequest("/rest/v1/profiles?id=eq.${encode(session.userId)}", token)
                .header("Prefer", "return=representation")
                .patch(payload.toRequestBody(jsonMediaType))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not save profile.")
            }
            val arr = JSONArray(body)
            if (arr.length() > 0) {
                AppResult.Success(parseProfile(arr.getJSONObject(0)))
            } else {
                loadOrCreateProfile()
            }
        } catch (e: IOException) {
            AppResult.Error("Network error while saving profile.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to save profile.")
        }
    }

    suspend fun uploadPaymentProof(uri: Uri): AppResult<String> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)

        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase().orEmpty()
            val allowedMimes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
            if (mimeType !in allowedMimes) {
                return@withContext AppResult.Error("Only JPG, PNG, or WebP receipt images are allowed.")
            }
            val normalizedMime = if (mimeType == "image/jpg") "image/jpeg" else mimeType

            val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } ?: "receipt.${normalizedMime.substringAfter('/')}"

            val bytes = resolver.openInputStream(uri)?.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > SupabaseConfig.MAX_PROOF_BYTES) {
                        return@withContext AppResult.Error("Receipt image must be smaller than 5 MB.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext AppResult.Error("Could not read selected image file.")

            if (bytes.isEmpty()) {
                return@withContext AppResult.Error("Selected image file is empty.")
            }

            val objectPath = "${session.userId}/${System.currentTimeMillis()}-${sanitizeFilename(displayName)}"
            val encodedPath = objectPath.split('/').joinToString("/") { encode(it) }

            val req = baseRequest("/storage/v1/object/${SupabaseConfig.PROOF_BUCKET}/$encodedPath", token)
                .header("x-upsert", "false")
                .post(bytes.toRequestBody(normalizedMime.toMediaType()))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not upload payment receipt.")
            }
            AppResult.Success(objectPath)
        } catch (e: IOException) {
            AppResult.Error("Network error while uploading receipt.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to upload receipt image.")
        }
    }

    suspend fun submitDeposit(
        amount: Double,
        paymentMethod: String,
        tid: String,
        proofUri: Uri
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)

        val uploadedPath = when (val up = uploadPaymentProof(proofUri)) {
            is AppResult.Success -> up.data
            is AppResult.Error -> return@withContext up
        }

        try {
            val payload = JSONObject()
                .put("user_id", session.userId)
                .put("amount", amount)
                .put("payment_method", paymentMethod.trim())
                .put("tid", tid.trim())
                .put("screenshot_url", uploadedPath)
                .put("status", "pending")
                .toString()

            val req = baseRequest("/rest/v1/deposits", token)
                .header("Prefer", "return=minimal")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Deposit request was not submitted.")
            }
            AppResult.Success(Unit)
        } catch (e: IOException) {
            AppResult.Error("Network error while submitting deposit.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to submit deposit request.")
        }
    }

    suspend fun submitWithdrawal(
        amount: Double,
        paymentMethod: String,
        accountName: String,
        accountNumber: String
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)

        try {
            val payload = JSONObject()
                .put("user_id", session.userId)
                .put("amount", amount)
                .put("payment_method", paymentMethod.trim())
                .put("account_name", accountName.trim())
                .put("account_number", accountNumber.trim())
                .put("status", "pending")
                .toString()

            val req = baseRequest("/rest/v1/withdrawals", token)
                .header("Prefer", "return=minimal")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Withdrawal request was not submitted.")
            }
            AppResult.Success(Unit)
        } catch (e: IOException) {
            AppResult.Error("Network error while submitting withdrawal.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to submit withdrawal request.")
        }
    }

    suspend fun submitVipPurchase(plan: VipPlan): AppResult<String> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)

        // First try atomic server-side purchase RPC (checks balance, deducts price, activates VIP, credits 10% referral bonus)
        try {
            val rpcPayload = JSONObject()
                .put("p_vip_level", plan.level)
                .toString()
            val rpcReq = baseRequest("/rest/v1/rpc/purchase_vip_plan", token)
                .post(rpcPayload.toRequestBody(jsonMediaType))
                .build()
            val (rpcCode, rpcBody) = executeJson(rpcReq)
            if (rpcCode in 200..299) {
                val bonusMsg = if (plan.purchaseBonus > 0.0) {
                    " +${formatPkr(plan.purchaseBonus, 2)} instant bonus credited!"
                } else ""
                return@withContext AppResult.Success("${plan.name} purchased and activated!$bonusMsg")
            }
            // If RPC exists and returned an error (e.g. insufficient balance), surface it directly
            if (!(rpcCode == 404 && rpcBody.contains("PGRST202"))) {
                return@withContext parseError(rpcCode, rpcBody, "Could not buy ${plan.name}.")
            }
        } catch (e: IOException) {
            return@withContext AppResult.Error("Network error while purchasing VIP plan.")
        }

        // Fallback when purchase_vip_plan RPC is not installed yet: strictly verify live balance first
        val liveProfile = loadOrCreateProfile()
        if (liveProfile is AppResult.Success && liveProfile.data.balance + 0.001 < plan.price) {
            val shortfall = plan.price - liveProfile.data.balance
            return@withContext AppResult.Error(
                "Insufficient balance. You need ${formatPkrCompact(shortfall)} more to buy ${plan.name}."
            )
        }

        try {
            val payload = JSONObject()
                .put("user_id", session.userId)
                .put("vip_level", plan.level)
                .put("amount", plan.price)
                .put("status", "pending")
                .toString()

            val req = baseRequest("/rest/v1/vip_purchases", token)
                .header("Prefer", "return=minimal")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "VIP plan request failed.")
            }
            AppResult.Success("${plan.name} request submitted! Waiting for approval.")
        } catch (e: IOException) {
            AppResult.Error("Network error while requesting VIP plan.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to submit VIP plan request.")
        }
    }

    suspend fun claimDailyProfit(): AppResult<DailyClaimOutcome> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)

        try {
            val payloadWithUser = JSONObject().put("p_user_id", session.userId).toString()
            var req = baseRequest("/rest/v1/rpc/claim_daily_profit", token)
                .post(payloadWithUser.toRequestBody(jsonMediaType))
                .build()
            var (code, body) = executeJson(req)

            // Fix: Fallback if server RPC uses auth.uid() without p_user_id parameter
            if (code == 404 && body.contains("PGRST202")) {
                req = baseRequest("/rest/v1/rpc/claim_daily_profit", token)
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
                val retry = executeJson(req)
                code = retry.first
                body = retry.second
            }

            if (code !in 200..299) {
                return@withContext parseError(code, body, "Daily claim could not be completed.")
            }

            val trimmed = body.trim()
            val amount = parseClaimAmount(trimmed)
            if (amount <= 0.0) {
                AppResult.Success(
                    DailyClaimOutcome(
                        amount = 0.0,
                        message = "No claim is available right now. Check that you have an active approved VIP plan and that the 24-hour cooldown has passed."
                    )
                )
            } else {
                AppResult.Success(
                    DailyClaimOutcome(
                        amount = amount,
                        message = "Success! Added ${formatPkr(amount)} to your balance."
                    )
                )
            }
        } catch (e: IOException) {
            AppResult.Error("Network error while claiming daily profit.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Claim failed. Please try again.")
        }
    }

    private fun parseClaimAmount(raw: String): Double {
        if (raw.isBlank() || raw == "null") return 0.0
        raw.toDoubleOrNull()?.let { return if (it.isFinite()) it else 0.0 }
        try {
            val cleaned = raw.trim('"')
            cleaned.toDoubleOrNull()?.let { return if (it.isFinite()) it else 0.0 }
            val obj = JSONObject(raw)
            listOf("amount", "claimed_amount", "profit", "total").forEach { key ->
                if (obj.has(key) && !obj.isNull(key)) {
                    val v = obj.optDouble(key, 0.0)
                    if (v.isFinite()) return v
                }
            }
        } catch (_: Exception) {
            // Leave at 0
        }
        return 0.0
    }

    suspend fun fetchDeposits(): AppResult<List<DepositRecord>> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        try {
            val req = baseRequest(
                "/rest/v1/deposits?select=*&user_id=eq.${encode(session.userId)}&order=created_at.desc&limit=50",
                token
            ).get().build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not load deposit history.")
            }
            val arr = JSONArray(body)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        DepositRecord(
                            id = o.optString("id"),
                            userId = o.optString("user_id"),
                            amount = o.optDouble("amount", 0.0).takeIf { it.isFinite() } ?: 0.0,
                            paymentMethod = o.optString("payment_method").takeUnless { it == "null" }.orEmpty(),
                            tid = o.optString("tid").takeUnless { it == "null" }.orEmpty(),
                            screenshotUrl = o.optString("screenshot_url").takeUnless { it == "null" }.orEmpty(),
                            status = o.optString("status", "pending").ifBlank { "pending" },
                            createdAt = o.optString("created_at").takeUnless { it == "null" }.orEmpty()
                        )
                    )
                }
            }
            AppResult.Success(list)
        } catch (e: IOException) {
            AppResult.Error("Network error loading deposits.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to load deposits.")
        }
    }

    suspend fun fetchWithdrawals(): AppResult<List<WithdrawalRecord>> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        try {
            val req = baseRequest(
                "/rest/v1/withdrawals?select=*&user_id=eq.${encode(session.userId)}&order=created_at.desc&limit=50",
                token
            ).get().build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not load withdrawal history.")
            }
            val arr = JSONArray(body)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        WithdrawalRecord(
                            id = o.optString("id"),
                            userId = o.optString("user_id"),
                            amount = o.optDouble("amount", 0.0).takeIf { it.isFinite() } ?: 0.0,
                            paymentMethod = o.optString("payment_method").takeUnless { it == "null" }.orEmpty(),
                            accountName = o.optString("account_name").takeUnless { it == "null" }.orEmpty(),
                            accountNumber = o.optString("account_number").takeUnless { it == "null" }.orEmpty(),
                            status = o.optString("status", "pending").ifBlank { "pending" },
                            createdAt = o.optString("created_at").takeUnless { it == "null" }.orEmpty()
                        )
                    )
                }
            }
            AppResult.Success(list)
        } catch (e: IOException) {
            AppResult.Error("Network error loading withdrawals.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to load withdrawals.")
        }
    }

    suspend fun fetchVipPurchases(): AppResult<List<VipPurchaseRecord>> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        try {
            val req = baseRequest(
                "/rest/v1/vip_purchases?select=*&user_id=eq.${encode(session.userId)}&order=created_at.desc&limit=50",
                token
            ).get().build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not load VIP purchase history.")
            }
            val arr = JSONArray(body)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val level = o.optInt("vip_level", 0)
                    val rawPlan = o.optString("plan_name").takeUnless { it.isBlank() || it == "null" }
                    val amt = when {
                        !o.isNull("amount") -> o.optDouble("amount", 0.0)
                        !o.isNull("price") -> o.optDouble("price", 0.0)
                        else -> 0.0
                    }
                    add(
                        VipPurchaseRecord(
                            id = o.optString("id"),
                            userId = o.optString("user_id"),
                            vipLevel = level,
                            planName = rawPlan ?: "VIP $level",
                            amount = if (amt.isFinite()) amt else 0.0,
                            status = o.optString("status", "pending").ifBlank { "pending" },
                            createdAt = o.optString("created_at").takeUnless { it == "null" }.orEmpty()
                        )
                    )
                }
            }
            AppResult.Success(list)
        } catch (e: IOException) {
            AppResult.Error("Network error loading VIP purchases.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to load VIP purchases.")
        }
    }

    suspend fun fetchReferrals(refCode: String): AppResult<List<ReferralMember>> = withContext(Dispatchers.IO) {
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        try {
            val req = baseRequest(
                "/rest/v1/profiles?select=id,full_name,created_at&referred_by=eq.${encode(refCode)}&limit=100",
                token
            ).get().build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not load referrals.")
            }
            val arr = JSONArray(body)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ReferralMember(
                            id = o.optString("id"),
                            fullName = o.optString("full_name").takeUnless { it.isBlank() || it == "null" } ?: "Member",
                            createdAt = o.optString("created_at").takeUnless { it == "null" }.orEmpty()
                        )
                    )
                }
            }
            AppResult.Success(list)
        } catch (e: IOException) {
            AppResult.Error("Network error loading referrals.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to load referrals.")
        }
    }

    suspend fun checkIsAdmin(): AppResult<Boolean> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        if (!SupabaseConfig.isAdminEmail(session.email)) {
            return@withContext AppResult.Success(false)
        }
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        try {
            val req = baseRequest(
                "/rest/v1/admin_users?select=user_id&user_id=eq.${encode(session.userId)}&limit=1",
                token
            ).get().build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext AppResult.Success(false)
            }
            AppResult.Success(JSONArray(body).length() > 0)
        } catch (_: Exception) {
            AppResult.Success(false)
        }
    }

    private fun fetchProfilesByIds(ids: Set<String>, token: String): Map<String, Profile> {
        if (ids.isEmpty()) return emptyMap()
        return try {
            val joined = ids.joinToString(",") { encode(it) }
            val req = baseRequest(
                "/rest/v1/profiles?select=id,full_name,phone,account_number,account_name&id=in.($joined)",
                token
            ).get().build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) return emptyMap()
            val arr = JSONArray(body)
            buildMap {
                for (i in 0 until arr.length()) {
                    val p = parseProfile(arr.getJSONObject(i))
                    put(p.id, p)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun fetchPendingAdminQueue(table: String): AppResult<List<AdminRequestItem>> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        if (!SupabaseConfig.isAdminEmail(session.email)) {
            return@withContext AppResult.Error("Admin access is restricted.", 403)
        }
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        try {
            val req = baseRequest(
                "/rest/v1/$table?select=*&status=eq.pending&order=created_at.asc&limit=50",
                token
            ).get().build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not load pending $table.")
            }
            val arr = JSONArray(body)
            val ids = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val uid = arr.getJSONObject(i).optString("user_id")
                if (uid.isNotBlank() && uid != "null") ids.add(uid)
            }
            val profiles = fetchProfilesByIds(ids, token)

            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val uid = o.optString("user_id")
                    val m = profiles[uid]
                    val amt = when {
                        !o.isNull("amount") -> o.optDouble("amount", 0.0)
                        !o.isNull("price") -> o.optDouble("price", 0.0)
                        else -> 0.0
                    }
                    val level = o.optInt("vip_level", 0)
                    val planName = o.optString("plan_name").takeUnless { it.isBlank() || it == "null" } ?: "VIP $level"
                    val title = if (table == "vip_purchases") "$planName · ${formatPkrCompact(amt)}" else formatPkrCompact(amt)
                    add(
                        AdminRequestItem(
                            id = o.optString("id"),
                            table = table,
                            userId = uid,
                            amount = if (amt.isFinite()) amt else 0.0,
                            title = title,
                            subtitle = if (table == "vip_purchases") "VIP Purchase Request" else o.optString("payment_method").takeUnless { it == "null" }.orEmpty(),
                            paymentMethod = o.optString("payment_method").takeUnless { it == "null" }.orEmpty(),
                            tid = o.optString("tid").takeUnless { it == "null" }.orEmpty(),
                            accountName = o.optString("account_name").takeUnless { it.isBlank() || it == "null" } ?: m?.accountName.orEmpty(),
                            accountNumber = o.optString("account_number").takeUnless { it.isBlank() || it == "null" } ?: m?.accountNumber.orEmpty(),
                            memberName = m?.fullName.orEmpty().ifBlank { "Not provided" },
                            memberPhone = m?.phone.orEmpty().ifBlank { "Not provided" },
                            screenshotPath = o.optString("screenshot_url").takeUnless { it == "null" }.orEmpty(),
                            createdAt = o.optString("created_at").takeUnless { it == "null" }.orEmpty()
                        )
                    )
                }
            }
            AppResult.Success(list)
        } catch (e: IOException) {
            AppResult.Error("Network error loading admin requests.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to load admin queue.")
        }
    }

    suspend fun reviewAdminRequest(table: String, id: String, decision: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        val session = currentSession ?: return@withContext AppResult.Error("Not logged in.", 401)
        if (!SupabaseConfig.isAdminEmail(session.email)) {
            return@withContext AppResult.Error("Admin access is restricted.", 403)
        }
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        val (rpc, argKey) = when (table) {
            "deposits" -> "admin_review_deposit" to "p_deposit_id"
            "withdrawals" -> "admin_review_withdrawal" to "p_withdrawal_id"
            else -> "admin_review_vip_purchase" to "p_vip_purchase_id"
        }
        try {
            val payload = JSONObject()
                .put(argKey, id)
                .put("p_decision", decision)
                .toString()
            val req = baseRequest("/rest/v1/rpc/$rpc", token)
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Review action failed.")
            }
            AppResult.Success(Unit)
        } catch (e: IOException) {
            AppResult.Error("Network error reviewing request.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Could not update request.")
        }
    }

    suspend fun createSignedProofUrl(path: String): AppResult<String> = withContext(Dispatchers.IO) {
        val token = ensureFreshToken() ?: return@withContext AppResult.Error("Not logged in.", 401)
        try {
            val encodedPath = path.split('/').joinToString("/") { encode(it) }
            val payload = JSONObject().put("expiresIn", 120).toString()
            val req = baseRequest("/storage/v1/object/sign/${SupabaseConfig.PROOF_BUCKET}/$encodedPath", token)
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            val (code, body) = executeJson(req)
            if (code !in 200..299) {
                return@withContext parseError(code, body, "Could not open receipt image.")
            }
            val signed = JSONObject(body).optString("signedURL").ifBlank {
                JSONObject(body).optString("signedUrl")
            }
            if (signed.isBlank()) {
                return@withContext AppResult.Error("Invalid signed receipt URL returned.")
            }
            val fullUrl = when {
                signed.startsWith("http") -> signed
                signed.startsWith("/storage/v1") -> "${SupabaseConfig.BASE_URL}$signed"
                signed.startsWith("/") -> "${SupabaseConfig.BASE_URL}/storage/v1$signed"
                else -> "${SupabaseConfig.BASE_URL}/storage/v1/$signed"
            }
            AppResult.Success(fullUrl)
        } catch (e: IOException) {
            AppResult.Error("Network error loading receipt image.")
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to create receipt preview link.")
        }
    }
}
