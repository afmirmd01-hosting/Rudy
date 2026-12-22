package com.example.data

object SupabaseConfig {
    const val BASE_URL = "https://mmvvjxbqblrxtbexbsio.supabase.co"
    // Client-side publishable (anon) key scoped by Supabase Row Level Security.
    // Never place a service_role or secret key in client code.
    const val ANON_KEY = "sb_publishable_4mT6lLzGO2zlBW4a7FM0BA_y1zvGGFy"

    const val PROOF_BUCKET = "payment-proofs"
    const val MAX_PROOF_BYTES = 5 * 1024 * 1024 // 5 MB

    const val SUPPORT_WHATSAPP_URL = "https://wa.me/923131833440"
    const val WHATSAPP_CHANNEL_URL = "https://whatsapp.com/channel/0029Vb8xz1sFSAszRH69iu1R"
    const val INVITE_BASE_URL = "https://rubyrest2.app/?ref="

    const val JAZZCASH_NUMBER = "03701849710"
    const val ACCOUNT_HOLDER_NAME = "Ateeq Rahman"

    val PAYMENT_METHODS_DEPOSIT = listOf("JazzCash", "EasyPaisa", "Bank Transfer", "Other")
    val PAYMENT_METHODS_WITHDRAW = listOf("JazzCash", "EasyPaisa", "Bank Transfer")

    val QUICK_DEPOSIT_AMOUNTS = listOf(204L, 404L, 904L, 1604L, 2804L, 4604L)

    val VIP_PLANS = listOf(
        VipPlan(1, "VIP 1", 204.0, 51.0, 2295.0, 45),
        VipPlan(2, "VIP 2", 404.0, 101.0, 4545.0, 45),
        VipPlan(3, "VIP 3", 904.0, 226.0, 10170.0, 45),
        VipPlan(4, "VIP 4", 1604.0, 401.0, 18045.0, 45),
        VipPlan(5, "VIP 5", 2804.0, 701.0, 31545.0, 45),
        VipPlan(6, "VIP 6", 4604.0, 1151.0, 51795.0, 45),
        VipPlan(7, "VIP 7", 8604.0, 2151.0, 96795.0, 45),
        VipPlan(8, "VIP 8", 16004.0, 4001.0, 180045.0, 45),
        VipPlan(9, "VIP 9", 26004.0, 6501.0, 292545.0, 45),
        VipPlan(10, "VIP 10", 46004.0, 11501.0, 517545.0, 45)
    )
}
