package com.example.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

sealed class AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>()
    data class Error(val message: String, val code: Int = -1) : AppResult<Nothing>()
}

data class VipPlan(
    val level: Int,
    val name: String,
    val price: Double,
    val dailyProfit: Double,
    val totalReturn: Double,
    val durationDays: Int,
    val purchaseBonus: Double = 0.0
)

data class ReferralRankInfo(
    val name: String,
    val currentInvites: Int,
    val nextMilestone: Int?,
    val progressFraction: Float
)

fun computeReferralRank(inviteCount: Int): ReferralRankInfo {
    return when {
        inviteCount >= 50 -> ReferralRankInfo("Ruby Master", inviteCount, null, 1f)
        inviteCount >= 25 -> ReferralRankInfo("Platinum", inviteCount, 50, (inviteCount - 25) / 25f)
        inviteCount >= 10 -> ReferralRankInfo("Gold", inviteCount, 25, (inviteCount - 10) / 15f)
        inviteCount >= 3 -> ReferralRankInfo("Silver", inviteCount, 10, (inviteCount - 3) / 7f)
        else -> ReferralRankInfo("Bronze", inviteCount, 3, inviteCount / 3f)
    }
}

data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAtEpochSec: Long,
    val metadataFullName: String? = null,
    val metadataReferralCode: String? = null
)

data class SignUpOutcome(
    val session: UserSession?,
    val needsEmailConfirmation: Boolean
)

data class Profile(
    val id: String,
    val fullName: String = "",
    val balance: Double = 0.0,
    val vipLevelRaw: String = "",
    val referralBonus: Double = 0.0,
    val referralEarnings: Double = 0.0,
    val referralCode: String = "",
    val referredBy: String? = null,
    val phone: String = "",
    val accountName: String = "",
    val accountNumber: String = ""
) {
    val displayVipLevel: String
        get() = formatVipLevel(vipLevelRaw)

    val effectiveReferralEarnings: Double
        get() = if (referralEarnings > 0.0) referralEarnings else referralBonus

    val effectiveRefCode: String
        get() = referralCode.ifBlank { makeRefCode(id) }
}

data class DepositRecord(
    val id: String,
    val userId: String,
    val amount: Double,
    val paymentMethod: String,
    val tid: String,
    val screenshotUrl: String,
    val status: String,
    val createdAt: String
)

data class WithdrawalRecord(
    val id: String,
    val userId: String,
    val amount: Double,
    val paymentMethod: String,
    val accountName: String,
    val accountNumber: String,
    val status: String,
    val createdAt: String
)

data class VipPurchaseRecord(
    val id: String,
    val userId: String,
    val vipLevel: Int,
    val planName: String,
    val amount: Double,
    val status: String,
    val createdAt: String
)

data class ReferralMember(
    val id: String,
    val fullName: String,
    val createdAt: String
)

data class AdminRequestItem(
    val id: String,
    val table: String,
    val userId: String,
    val amount: Double,
    val title: String,
    val subtitle: String,
    val paymentMethod: String,
    val tid: String,
    val accountName: String,
    val accountNumber: String,
    val memberName: String,
    val memberPhone: String,
    val screenshotPath: String,
    val createdAt: String
)

data class DailyClaimOutcome(
    val amount: Double,
    val message: String
)

fun makeRefCode(userId: String): String {
    val cleaned = userId.replace("-", "").uppercase(Locale.US)
    val prefix = if (cleaned.length >= 7) cleaned.substring(0, 7) else cleaned.padEnd(7, 'X')
    return "RUBY-$prefix"
}

fun formatPkr(amount: Double, decimals: Int = 2): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
    }
    return "Rs ${nf.format(if (amount.isFinite()) amount else 0.0)}"
}

fun formatPkrCompact(amount: Double): String {
    val hasFraction = kotlin.math.abs(amount - kotlin.math.floor(amount)) > 0.001
    return formatPkr(amount, if (hasFraction) 2 else 0)
}

fun formatVipLevel(raw: String?): String {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed == "0") return "VIP 0"
    return if (trimmed.uppercase(Locale.US).startsWith("VIP")) {
        trimmed.uppercase(Locale.US)
    } else {
        "VIP $trimmed"
    }
}

fun formatIsoDate(raw: String?, dateOnly: Boolean = false): String {
    if (raw.isNullOrBlank()) return ""
    val normalized = raw.trim()
        .replace(Regex("(\\.\\d{3})\\d+"), "$1")
        .replace(Regex("\\+00(:00)?$"), "Z")
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss"
    )
    for (pattern in patterns) {
        try {
            val parser = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = parser.parse(normalized) ?: continue
            val outPattern = if (dateOnly) "dd MMM yyyy" else "dd MMM yyyy, hh:mm a"
            val formatter = SimpleDateFormat(outPattern, Locale.US)
            return formatter.format(parsed)
        } catch (_: Exception) {
            // Try next format
        }
    }
    return raw.take(if (dateOnly) 10 else 16).replace('T', ' ')
}

fun sanitizeFilename(name: String): String {
    return name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(64).ifBlank { "receipt.jpg" }
}
