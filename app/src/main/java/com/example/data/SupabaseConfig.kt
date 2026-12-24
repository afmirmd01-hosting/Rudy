package com.example.data

object SupabaseConfig {
    const val BASE_URL = "https://mmvvjxbqblrxtbexbsio.supabase.co"
    // Client-side publishable (anon) key scoped by Supabase Row Level Security.
    // Never place a service_role or secret key in client code.
    const val ANON_KEY = "sb_publishable_4mT6lLzGO2zlBW4a7FM0BA_y1zvGGFy"

    const val ADMIN_EMAIL = "afmir01@gmail.com"

    fun isAdminEmail(email: String?): Boolean {
        return email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true
    }

    const val PROOF_BUCKET = "payment-proofs"
    const val MAX_PROOF_BYTES = 5 * 1024 * 1024 // 5 MB

    const val SUPPORT_WHATSAPP_URL = "https://wa.me/923131833440"
    const val WHATSAPP_CHANNEL_URL = "https://whatsapp.com/channel/0029Vb8xz1sFSAszRH69iu1R"
    const val INVITE_BASE_URL = "https://atuodrop-star.github.io/?ref="

    const val JAZZCASH_NUMBER = "03701849710"
    const val ACCOUNT_HOLDER_NAME = "Ateeq Rahman"
    const val JAZZCASH_PACKAGE = "com.techlogix.mobilinkcustomer"
    const val EASYPAISA_PACKAGE = "pk.com.telenor.phoenix"

    val PAYMENT_METHODS_DEPOSIT = listOf("JazzCash", "EasyPaisa", "Bank Transfer", "Other")
    val PAYMENT_METHODS_WITHDRAW = listOf("JazzCash", "EasyPaisa", "Bank Transfer")

    val QUICK_DEPOSIT_AMOUNTS = listOf(204L, 404L, 904L, 1604L, 2804L, 4604L, 8604L, 16004L, 26004L, 46004L)

    val VIP_PLANS = listOf(
        VipPlan(1, "VIP 1", 204.0, 34.0, 1530.0, 45, purchaseBonus = 1.99),
        VipPlan(2, "VIP 2", 404.0, 68.0, 3060.0, 45, purchaseBonus = 3.99),
        VipPlan(3, "VIP 3", 904.0, 151.0, 6795.0, 45, purchaseBonus = 8.99),
        VipPlan(4, "VIP 4", 1604.0, 268.0, 12060.0, 45, purchaseBonus = 15.99),
        VipPlan(5, "VIP 5", 2804.0, 468.0, 21060.0, 45, purchaseBonus = 27.99),
        VipPlan(6, "VIP 6", 4604.0, 768.0, 34560.0, 45, purchaseBonus = 45.99),
        VipPlan(7, "VIP 7", 8604.0, 1434.0, 64530.0, 45, purchaseBonus = 85.99),
        VipPlan(8, "VIP 8", 16004.0, 2668.0, 120060.0, 45, purchaseBonus = 159.99),
        VipPlan(9, "VIP 9", 26004.0, 4334.0, 195030.0, 45, purchaseBonus = 259.99),
        VipPlan(10, "VIP 10", 46004.0, 7668.0, 345060.0, 45, purchaseBonus = 459.99)
    )
}
