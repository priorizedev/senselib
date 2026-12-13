package com.example.data.supabase

data class UserPlanInfo(
    val userId: String = "",
    val email: String = "",
    val isPremium: Boolean = false,
    val isActive: Boolean = false,
    val manualOverride: Boolean = false,
    val planType: String = "mensal", // "mensal" or "anual"
    val paidAmount: String = "",     // e.g. "R$ 249,00", "R$ 29,90", "R$ 0,00 (Cortesia ADM)"
    val stripeCustomerId: String = "",
    val stripeSubscriptionId: String = "",
    val billingDate: String = "",
    val cardLast4: String = ""
) {
    val isEffectivePremium: Boolean
        get() = manualOverride || (isPremium && isActive)
}
